package TourSystem.Domain.ModuleC;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Common.PasswordHasher;
import java.time.LocalDateTime;

public class PasswordResetToken extends BaseEntity{
    private final String AccountId;
    private final String CodeHash;
    private final LocalDateTime ExpiresAt;
    private boolean IsUsed;
    private int FailedAttempts;

    public PasswordResetToken(String AccountId, String RawCode, int ValidMinutes){
        super();
        if (AccountId == null || AccountId.isBlank()) throw new IllegalArgumentException("AccountId không được để trống");
        if (RawCode == null || RawCode.isBlank()) throw new IllegalArgumentException("Mã xác nhận không được để trống");
        if (ValidMinutes <= 0) throw new IllegalArgumentException("Thời hạn phải lớn hơn 0");

        this.AccountId = AccountId;
        this.CodeHash = PasswordHasher.hash(RawCode);
        this.ExpiresAt = LocalDateTime.now().plusMinutes(ValidMinutes);
        this.IsUsed = false;
        this.FailedAttempts = 0;
    }

    /*Getter & Setter */
    public String getAccountId(){
        return AccountId;
    }

    public LocalDateTime getExpiresAt(){
        return ExpiresAt;
    }

    public boolean IsUsed(){
        return IsUsed;
    }

    public int getFailedAttempts(){
        return FailedAttempts;
    }

    public boolean  IsExpired(){
        return LocalDateTime.now().isAfter(ExpiresAt);
    }

    public boolean VerifyCode(String raw){
        return raw != null && PasswordHasher.matches(raw, CodeHash);
    }

    public void ResigterFailedAttempt(){
        FailedAttempts++;
        touch();
    }

    public void MaskUsed(){
        this.IsUsed = true;
        touch();
    }

    public boolean IsUsable(int maxAttempts){
        return !IsUsed && !IsExpired() && FailedAttempts < maxAttempts;
    }
}
