package TourSystem.Business.ModuleC;

import TourSystem.Data.AppConfig;
import TourSystem.Data.IRepository;
import TourSystem.Domain.Common.Validators;
import TourSystem.Domain.Enums.AccountStatus;
import TourSystem.Domain.ModuleC.PasswordResetToken;
import TourSystem.Domain.ModuleC.UserAccount;
import TourSystem.Exceptions.BusinessRuleException;

import java.util.Comparator;
import java.util.Objects;

public class PasswordResetService implements IPasswordResetService{
    private final IRepository<UserAccount> accountRepo;
    private final IRepository<PasswordResetToken> tokenRepo;
    private final INotificationSender sender;
    private final OTPGenerator otp;
    private final PasswordPolicy policy;
    private final AccessLogService logService;
    private final AppConfig config;

    private static final String RESOURCE = "PasswordReset";
    private static final String ACTION_REQUEST = "PASSWORD_RESET_REQUEST";
    private static final String ACTION_CONFIRM = "PASSWORD_RESET_CONFIRM";
    private static final String INVALID_CODE_MESSAGE = "Mã xác nhận không hợp lệ hoặc đã hết hạn";

    public PasswordResetService(IRepository<UserAccount> accountRepo,
                                IRepository<PasswordResetToken> tokenRepo,
                                INotificationSender sender,
                                OTPGenerator otp,
                                PasswordPolicy policy,
                                AccessLogService logService,
                                AppConfig config) {
        this.accountRepo = Objects.requireNonNull(accountRepo, "accountRepo");
        this.tokenRepo = Objects.requireNonNull(tokenRepo, "tokenRepo");
        this.sender = Objects.requireNonNull(sender, "sender");
        this.otp = Objects.requireNonNull(otp, "otp");
        this.policy = Objects.requireNonNull(policy, "policy");
        this.logService = Objects.requireNonNull(logService, "logService");
        this.config = Objects.requireNonNull(config, "config");
    }

    @Override
    public void RequestPasswordReset(String username) {
        String name = Validators.requireText(username, "Tên đăng nhập");
        UserAccount account = findByUsername(name);
        if (account == null) {
            return; // BR17: Im lặng, không báo tài khoản không tồn tại
        }

        if (account.getStatus() == AccountStatus.LOCKED
                || account.getEmail() == null
                || account.getEmail().isBlank()) {
            logService.LogAccess(account.getId(), ACTION_REQUEST, RESOURCE, false);
            return;
        }

        invalidateOldTokens(account.getId()); // BR16: Vô hiệu hóa mã cũ

        String code = otp.generate();
        tokenRepo.Add(new PasswordResetToken(account.getId(), code, config.getResetCodeMinutes()));
        sender.Send(account.getEmail(),
                "Mã xác nhận đặt lại mật khẩu",
                String.format("Mã xác nhận của bạn là %s. Mã có hiệu lực trong %d phút. "
                        + "Nếu bạn không yêu cầu, hãy bỏ qua tin nhắn này.",
                        code, config.getResetCodeMinutes()));
        logService.LogAccess(account.getId(), ACTION_REQUEST, RESOURCE, true);
    }

    @Override
    public void ConfirmPasswordReset(String username, String code, String newPassword) {
        String name = Validators.requireText(username, "Tên đăng nhập");
        String rawCode = Validators.requireText(code, "Mã xác nhận");
        if (newPassword == null || newPassword.isBlank())
            throw new BusinessRuleException("Mật khẩu mới không được để trống");

        /*Kiểm tra tính hợp lệ của mật khẩu */
        policy.Validate(newPassword);

        UserAccount account = findByUsername(name);
        if (account == null || account.getStatus() == AccountStatus.LOCKED) {
            if (account != null) {
                logService.LogAccess(account.getId(), ACTION_CONFIRM, RESOURCE, false);
            }
            throw invalidCode();
        }

        PasswordResetToken token = findActiveToken(account.getId());
        if (token == null || !token.IsUsable(config.getMaxResetAttempts())){
            logService.LogAccess(account.getId(), ACTION_CONFIRM, RESOURCE, false);
            throw invalidCode();
        }

        if (!token.VerifyCode(rawCode)){
            token.ResigterFailedAttempt();
            tokenRepo.Update(token); // Lưu trước khi ném lỗi
            logService.LogAccess(account.getId(), ACTION_CONFIRM, RESOURCE, false);
            throw invalidCode();
        }

        account.ResetPassword(newPassword);
        accountRepo.Update(account);
        token.MaskUsed();
        tokenRepo.Update(token);

        logService.LogAccess(account.getId(), ACTION_CONFIRM, RESOURCE, true);
    }

    /** Vô hiệu hóa mọi mã còn hiệu lực của tài khoản (gọi khi có yêu cầu mới). */
    public void invalidateOldTokens(String accountId) {
        for (PasswordResetToken token : tokenRepo.Find(
                t -> t.getAccountId().equals(accountId) && !t.IsUsed())) {
            token.MaskUsed();
            tokenRepo.Update(token);
        }
    }

    private UserAccount findByUsername(String username){
        return accountRepo.Find(a -> a.getUsername().equalsIgnoreCase(username)).
        stream().findFirst().orElse(null);
    }

    private static BusinessRuleException invalidCode() {
        return new BusinessRuleException(INVALID_CODE_MESSAGE);
    }

    private PasswordResetToken findActiveToken(String accountId) {
        return tokenRepo.Find(t -> t.getAccountId().equals(accountId) && !t.IsUsed())
                .stream()
                .max(Comparator.comparing(PasswordResetToken::getCreatedAt))
                .orElse(null);
    }
}
