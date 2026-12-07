package TourSystem.Business.ModuleC;

public interface IPasswordResetService {
    void RequestPasswordReset(String username);
    void ConfirmPasswordReset(String username, String code, String newPassword);
}
