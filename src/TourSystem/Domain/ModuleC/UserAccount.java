package TourSystem.Domain.ModuleC;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Common.PasswordHasher;
import TourSystem.Domain.Enums.AccountStatus;
import TourSystem.Exceptions.AuthorizationException;
import TourSystem.Exceptions.ValidationException;
import java.time.LocalDateTime;

public class UserAccount extends BaseEntity{
    private String Username;
    private String PasswordHash;
    private String Email;
    private String PersonId;
    private String RoleId;
    private AccountStatus Status;
    private LocalDateTime LastLoginAt;

    /* rawPassword  đã được PasswordPolicy kiểm tra ở tầng dịch vụ trước khi tạo tài khoản */
    public UserAccount(String Username, String rawPassword, String Email, String PersonId, String RoleId){
        super();
        if (Username == null || Username.trim().isEmpty()) throw new ValidationException("Tên đăng nhập không được để trống");
        if (rawPassword == null || rawPassword.trim().isEmpty()) throw new ValidationException("Mật khẩu không được để trống");
        if (RoleId == null || RoleId.trim().isEmpty()) throw new ValidationException("Tài khoản phải có vai trò");
        this.Username = Username.trim();
        this.PasswordHash = PasswordHasher.hash(rawPassword);
        this.Email = Email;
        this.PersonId = PersonId;
        this.RoleId = RoleId;
        this.Status = AccountStatus.ACTIVE;
    }
    
    /*Getter & Setter */
    public String getUsername(){
        return Username;
    }

    public String getEmail(){
        return Email;
    }

    public String getPersonId(){
        return PersonId;
    }

    public String getRoleId(){
        return RoleId;
    }

    public AccountStatus getStatus(){
        return Status;
    }

    public LocalDateTime getLastLoginAt(){
        return LastLoginAt;
    }

    public void RecordLogin(){
        if (isLocked()) throw new AuthorizationException("Tài khoản đang bị khóa");
        LastLoginAt = LocalDateTime.now();
        touch();
    }

    public boolean isLocked(){
        return Status == AccountStatus.LOCKED;
    }

    /*Nghiệp vụ */

    /*Kiểm tra mật khẩu nhập vào có đúng không */
    public boolean  VerifyPassword(String raw){
        return raw != null && PasswordHasher.matches(raw, PasswordHash);
    }

    /*Đổi mật khẩu khi người dùng nhớ mật khẩu cũ */
    public void ChangePassword(String oldPassword, String newPassword){
        /*Kiểm tra tài khoản có bị khóa không */
        if (isLocked()) throw new AuthorizationException("Tài khoản đang bị khóa");
        
        /*Kiểm tra xem mật khẩu cũ input vào có đúng không */
        if (!VerifyPassword(oldPassword)) throw new AuthorizationException("Mật khẩu cũ không đúng");

        /*Mật khẩu mới không được để trống */
        if (isBlank(newPassword)) throw new ValidationException("Mật khẩu mới không được để trống");

        /*Mật khẩu mới và cũng không được trùng nhau */
        if(oldPassword.equals(newPassword)) throw new ValidationException("Mật khẩu mới không được trùng với mật khẩu cũ");

        this.PasswordHash = PasswordHasher.hash(newPassword);
        touch();
    }

    /*Đổi lại mật khẩu khi mà người dùng không nhớ mật khẩu cũ sẽ được thực thi bởi ResetPasswordService 
    ResetPassword không đòi mật khẩu cũ, chỉ PasswordResetService được gọi sau khi đã xác minh mã.
    */
    public void ResetPassword(String newPassword){
        if (isLocked()) throw new AuthorizationException("Tài khoản đang bị khóa"); 
        if (isBlank(newPassword)) throw new ValidationException("Mật khẩu mới không được để trống");
        this.PasswordHash = PasswordHasher.hash(newPassword);
        touch();
    }

    /*Khóa tài khoản */
    public void Lock(){
        this.Status = AccountStatus.LOCKED;
        touch();
    }

    /*Mở khóa tài khoản */
    public void Unlock(){
        this.Status = AccountStatus.ACTIVE;
        touch();
    }

    private static boolean isBlank(String s){
        return s == null || s.trim().isEmpty();
    }

    public void ChangeRole(String roleId){
        if (roleId == null || roleId.isBlank())
            throw new ValidationException("Role không được để trống");
        String normalizedRoleId = roleId.trim();
        if (normalizedRoleId.equals(this.RoleId))
            return;
        this.RoleId = normalizedRoleId;
        touch();
    }

    public void UpdateInfo(String email, String roleId, String personId) {
        this.Email = email;
        this.RoleId = roleId;
        this.PersonId = personId;
        touch();
    }
}
