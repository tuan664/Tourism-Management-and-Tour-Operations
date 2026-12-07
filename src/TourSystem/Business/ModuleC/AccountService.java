package TourSystem.Business.ModuleC;

import java.util.List;
import java.util.Locale;

import TourSystem.Data.IRepository;
import TourSystem.Domain.Common.Validators;
import TourSystem.Domain.Enums.AccountStatus;
import TourSystem.Domain.ModuleC.UserAccount;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.ValidationException;

public class AccountService {
    private final IRepository<UserAccount> accountRepo;
    
    private static final int MIN_USERNAME_LENGTH = 3;

    public AccountService(IRepository<UserAccount> accountRepo){
        this.accountRepo = Validators.requireNotNull(accountRepo, "Account Repository");
    }

    public UserAccount CreateAccount(AccountDto dto){
        if (dto == null) throw new ValidationException("Dữ liệu để tạo tài khoản không được null");
        String username = Validators.requireText(dto.userName(), "Tên đăng nhập");

        if (username.length() < MIN_USERNAME_LENGTH)
            throw new ValidationException("Tên đăng nhập phải có ít nhất " + MIN_USERNAME_LENGTH + " ký tự");
        
        String email = Validators.requireEmail(dto.email());
        String roleId = Validators.requireText(dto.roleId(), "Vai trò");
        if (dto.password() == null || dto.password().isBlank()){
            throw new ValidationException("Mật khẩu không được để trống");
        }
        
        /*Kiểm tra sự tồn tài của username và email */

        if(usernameExist(username))
            throw new BusinessRuleException("Tên đăng nhập đã tồn tại");

        if (emailExist(email, null))
            throw new BusinessRuleException("Email đã được sử dụng cho tài khoản khác");

        UserAccount account = new UserAccount(username, dto.password(), email, dto.personId(), roleId);
        accountRepo.Add(account);
        return account;
    };

    private boolean usernameExist(String username){
        return !accountRepo.Find(a -> a.getUsername().equalsIgnoreCase(username)).isEmpty();
    }

    private boolean emailExist(String email, String excludeId){
        return !accountRepo.Find(a -> a.getEmail() != null 
        && a.getEmail().equalsIgnoreCase(email) 
        && !a.getId().equals(excludeId)).isEmpty();
    }

    /*Cập nhật email, vai trò */
    public UserAccount updateAccount(AccountDto dto){
        if (dto == null) throw new ValidationException("Dữ liệu cập nhật không được rỗng");

        UserAccount account = accountRepo.GetById(dto.id());
        String email = Validators.requireEmail(dto.email());
        String roleId = Validators.requireText(dto.roleId(), "Vai trò");

        if (emailExist(email, account.getId()))
            throw new BusinessRuleException("Email đã được dùng tài khoản khác");

        account.UpdateInfo(email, roleId, blankToNull(dto.personId()));
        accountRepo.Update(account);
        return account;
    }

    public void lockAccount(String accountId){
        if (accountId == null) throw new ValidationException("Mã tài khoản không được rỗng");
        UserAccount account = accountRepo.GetById(accountId);
        if (account.getStatus() == AccountStatus.LOCKED) throw new BusinessRuleException("Tài khoản đã bị khóa " + account.getUsername());
        account.Lock();
        accountRepo.Update(account);
    }

    public void unlockAccount(String accountId){
        if (accountId == null) throw new ValidationException("Mã tài khoản không được rỗng");
        UserAccount account = accountRepo.GetById(accountId);
        if (account.getStatus() == AccountStatus.ACTIVE) throw new BusinessRuleException("Tài khoản đang hoạt động " + account.getUsername());
        account.Unlock();
        accountRepo.Update(account);
    }

        /** Tìm theo tên đăng nhập hoặc email (không phân biệt hoa thường). Từ khóa rỗng: trả về tất cả. */
    public List<UserAccount> searchAccounts(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return accountRepo.GetAll();
        }
        String kw = keyword.trim().toLowerCase(Locale.ROOT);
        return accountRepo.Find(a ->
                contains(a.getUsername(), kw) || contains(a.getEmail(), kw));
    }

    private static boolean contains(String source, String lowerKeyword) {
        return source != null && source.toLowerCase(Locale.ROOT).contains(lowerKeyword);
    }

    private static String blankToNull(String value){
        return (value == null || value.isBlank()) ? null : value.trim();
    }



}
