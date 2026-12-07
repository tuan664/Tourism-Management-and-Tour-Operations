package TourSystem.Business.ModuleC;

import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Data.IRepository;
import TourSystem.Domain.Common.Validators;
import TourSystem.Domain.ModuleC.Role;
import TourSystem.Domain.ModuleC.UserAccount;
import TourSystem.Exceptions.AuthorizationException;


/*Kiểm tra quyền thực hiện */
public class AuthorizationService implements IAuthorizationService{
    private final IRepository<UserAccount> accountRepo;
    private final IRepository<Role> roleRepo;
    private final SessionContext session;

    public AuthorizationService(IRepository<UserAccount> userRepo,IRepository<Role> roleRepo, SessionContext session){
        this.accountRepo = Validators.requireNotNull(userRepo, "Account repository");
        this.roleRepo = Validators.requireNotNull(roleRepo, "Role repository");
        this.session = Validators.requireNotNull(session, "Thông tin đăng nhập");
    }

    public void AssignRole(String accountId, String roleId) throws AuthorizationException{
        EnsurePermission("ACCOUNT_ASSIGN_ROLE");
        String normalizedAccountId = Validators.requireText(accountId, "Mã tài khoản");
        String normalizedRoleId = Validators.requireText(roleId, "Mã role");
        UserAccount account = accountRepo.GetById(normalizedAccountId);
        Role role = roleRepo.GetById(normalizedRoleId);

        account.ChangeRole(role.getId());
        accountRepo.Update(account);

        UserAccount currentAccount = session.getCurrentAccount();
        if (currentAccount != null && currentAccount.getId().equals(account.getId())) {
            session.signIn(account, role);
        }
    }

    public boolean HasPermission(String code){
        if (code == null || code.isBlank()) return false;
        Role role = session.getCurrentRole();
        return role != null && role.HasPermission(code);
    }

    public void EnsurePermission(String code) throws AuthorizationException{
        if (!HasPermission(code))
            throw new AuthorizationException("Không có quyền thực hiện thao tác " + code);
        
    }

    @Override
    public void ensurePermission(String permissionCode) {
        EnsurePermission(permissionCode);
    }

    @Override
    public boolean isCurrentPerson(String personId) {
        UserAccount account = session.getCurrentAccount();
        return account != null
                && personId != null
                && personId.equals(account.getPersonId());
    }
}

