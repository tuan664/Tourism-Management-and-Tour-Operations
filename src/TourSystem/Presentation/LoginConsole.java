package TourSystem.Presentation;

import TourSystem.Business.ModuleC.IAuthService;
import TourSystem.Business.ModuleC.IPasswordResetService;
import TourSystem.Business.ModuleC.RegisterDto;
import TourSystem.Domain.ModuleC.UserAccount;
import TourSystem.Exceptions.AuthorizationException;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.ValidationException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

public class LoginConsole {
    private final IAuthService authService;
    private final IPasswordResetService passwordResetService;
    private final ConsoleIO io;

    public LoginConsole(ConsoleIO io, IAuthService a, IPasswordResetService p){
        this.io = io;
        this.authService = a;
        this.passwordResetService = p;
    }

    public UserAccount showLogin(){
        while (true) { 
            System.out.println("=== HỆ THÔNG QUẢN LÝ TOUR ===");
            System.out.println("1. Đăng nhập\n2. Đăng ký\n3. Quên mật khẩu\n4. Thoát");
            switch (io.readInt("Chọn: ")) {
                case 1 -> {
                    String userName = io.readLine("Username: ");
                    String password = io.readLine("Mật khẩu");
                    try{
                        return authService.Login(userName, password);
                    } catch (AuthorizationException e){
                        System.out.println("Lỗi: " + (e.getMessage() != null ? e.getMessage() : "Lỗi không xác định"));
                    }
                }
                case 2 -> showRegister();
                case 3 -> showForgetPassword();
                case 4, 0 -> {return null;}
                default -> System.out.println("Lựa chọn không hợp lệ");
            }
        }

    }
    public void showRegister(){
        String username = io.readLine("Username: ");
        String password = io.readLine("Mật khẩu: ");
        String email = io.readLine("Email: ");
        String fullName = io.readLine("Họ và tên: ");
        String phone = io.readLine("Số điện thoại: ");
        String address = io.readLine("Địa chỉ: ");
        String identityNo = io.readLine("Số định danh: ");

        LocalDateTime dateOfBirth = null;
        String dateText = io.readLine("Ngày sinh (yyyy-MM-dd, có thể bỏ trống): ");
        if (!dateText.isBlank()) {
            try {
                dateOfBirth = LocalDate.parse(dateText).atStartOfDay();
            } catch (DateTimeParseException e) {
                System.out.println("Lỗi: Ngày sinh phải có định dạng yyyy-MM-dd");
                return;
            }
        }

        RegisterDto dto = new RegisterDto(
                username,
                password,
                email,
                fullName,
                phone,
                dateOfBirth,
                address,
                identityNo);

        try {
            UserAccount account = authService.Register(dto);
            System.out.println("Đăng ký thành công: " + account.getUsername());
        } catch (ValidationException | BusinessRuleException | AuthorizationException e) {
            System.out.println("Lỗi: " + e.getMessage());
        }
    }

    public void showForgetPassword(){
        String username = io.readLine("Username: ");
        try {
            passwordResetService.RequestPasswordReset(username);
            String code = io.readLine("Mã xác nhận: ");
            String newPassword = io.readLine("Mật khẩu mới: ");
            passwordResetService.ConfirmPasswordReset(username, code, newPassword);
            System.out.println("Đặt lại mật khẩu thành công.");
        } catch (ValidationException | BusinessRuleException e) {
            System.out.println("Lỗi: " + e.getMessage());
        }
    }
}
