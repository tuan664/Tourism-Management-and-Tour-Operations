package TourSystem.Business.ModuleC;

import TourSystem.Domain.ModuleC.UserAccount;


public interface IAuthService {

    UserAccount Register(RegisterDto dto);

    UserAccount Login(String username, String password);

    void Logout();

    void ChangePassword(String oldPassword, String newPassword);
}
