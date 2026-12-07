package TourSystem.Business.ModuleC;


import TourSystem.Data.IRepository;
import TourSystem.Domain.Common.Validators;
import TourSystem.Domain.Enums.ActiveStatus;
import TourSystem.Domain.Enums.RoleType;
import TourSystem.Domain.ModuleC.Customer;
import TourSystem.Domain.ModuleC.Role;
import TourSystem.Domain.ModuleC.UserAccount;
import TourSystem.Exceptions.AuthorizationException;
import TourSystem.Exceptions.BusinessRuleException;

public class AuthService implements IAuthService {
    private final IRepository<UserAccount> accountRepo;
    private final IRepository<Customer> customerRepo;
    private final IRepository<Role> roleRepo;
    private final AccessLogService logService;
    private final PasswordPolicy policy;
    private final SessionContext session;

    public AuthService(IRepository<UserAccount> accountRepo,
                       IRepository<Customer> customerRepo,
                       IRepository<Role> roleRepo,
                       AccessLogService logService,
                       PasswordPolicy policy,
                       SessionContext session) {

        this.accountRepo = Validators.requireNotNull(accountRepo, "accountRepo");
        this.customerRepo = Validators.requireNotNull(customerRepo, "customerRepo");
        this.roleRepo = Validators.requireNotNull(roleRepo, "roleRepo");
        this.logService = Validators.requireNotNull(logService, "logService");
        this.policy = Validators.requireNotNull(policy, "policy");
        this.session = Validators.requireNotNull(session, "session");
    }

    @Override
    public UserAccount Register(RegisterDto dto) {
        Validators.requireNotNull(dto, "dto");
        String accountIdForLog = "UNKNOWN";
        try {
            String username = Validators.requireText(dto.getUsername(), "Tên đăng nhập");
            String email = Validators.requireEmail(dto.getEmail());
            String fullName = Validators.requireText(dto.getFullName(), "Họ tên");
            String phone = Validators.requireText(dto.getPhone(), "Số điện thoại");
            policy.Validate(dto.getPassword());


            if (usernameExist(username)) throw new BusinessRuleException("Tên đăng nhập đã được sử dụng");
            if (emailExist(email, null)) throw new BusinessRuleException("Email đã được sử dụng");

            Role customerRole = roleRepo.Find(role -> role.getName() == RoleType.CUSTOMER)
                    .stream().findFirst()
                    .orElseThrow(() -> new BusinessRuleException("Chưa cấu hình role CUSTOMER"));

            Customer customer = new Customer(fullName, phone, email, dto.getDateOfBirth(),
                    dto.getAddress(), dto.getIdentityNo(), ActiveStatus.ACTIVE);
            customerRepo.Add(customer);

            try {
                UserAccount account = new UserAccount(username, dto.getPassword(), email,
                        customer.getId(), customerRole.getId());
                accountRepo.Add(account);
                accountIdForLog = account.getId();
                logSafely(accountIdForLog, "REGISTER", "authentication", true);
                return account;
            } catch (RuntimeException ex) {
                try {
                    customerRepo.Delete(customer.getId());
                } catch (RuntimeException rollbackFailure) {
                    ex.addSuppressed(rollbackFailure);
                }
                throw ex;
            }
        } catch (RuntimeException ex) {
            logSafely(accountIdForLog, "REGISTER", "authentication", false);
            throw ex;
        }
    }

    @Override
    public UserAccount Login(String username, String password) {
        String normalizedUsername = Validators.requireText(username, "Tên đăng nhập");
        UserAccount account = accountRepo.Find(candidate ->
                candidate.getUsername().equalsIgnoreCase(normalizedUsername))
                .stream().findFirst().orElse(null);

        if (account == null || account.isLocked() || !account.VerifyPassword(password)) {
            logSafely(account == null ? "UNKNOWN" : account.getId(), "LOGIN", "authentication", false);
            throw new AuthorizationException("Tên đăng nhập hoặc mật khẩu không đúng");
        }

        Role role = roleRepo.GetById(account.getRoleId());
        account.RecordLogin();
        accountRepo.Update(account);
        session.signIn(account, role);
        logSafely(account.getId(), "LOGIN", "authentication", true);
        return account;
    }

    @Override
    public void Logout() {
        UserAccount account = session.getCurrentAccount();
        if (account == null) return;
        session.signOut();
        logSafely(account.getId(), "LOGOUT", "authentication", true);
    }

    @Override
    public void ChangePassword(String oldPassword, String newPassword) {
        UserAccount account = session.getCurrentAccount();
        if (account == null) throw new AuthorizationException("Bạn cần đăng nhập để đổi mật khẩu");

        try {
            policy.Validate(newPassword);
            account.ChangePassword(oldPassword, newPassword);
            accountRepo.Update(account);
            logSafely(account.getId(), "CHANGE_PASSWORD", "authentication", true);
        } catch (RuntimeException ex) {
            logSafely(account.getId(), "CHANGE_PASSWORD", "authentication", false);
            throw ex;
        }
    }

    private boolean usernameExist(String username){
        return !accountRepo.Find(a -> a.getUsername().equalsIgnoreCase(username)).isEmpty();
    }

    private boolean emailExist(String email, String excludeId){
        return !accountRepo.Find(a -> a.getEmail() != null 
        && a.getEmail().equalsIgnoreCase(email) 
        && !a.getId().equals(excludeId)).isEmpty();
    }

    private void logSafely(String accountId, String action, String resource, boolean success) {
        try {
            logService.LogAccess(accountId, action, resource, success);
        } catch (RuntimeException ignored) {
            // Logging failures must not turn a successful authentication into a failed one.
        }
    }
}
