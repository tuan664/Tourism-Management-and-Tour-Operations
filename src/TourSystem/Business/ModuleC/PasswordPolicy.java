package TourSystem.Business.ModuleC;

import TourSystem.Exceptions.ValidationException;

public final class PasswordPolicy {
    private final int minLength;
    private final boolean requireLetterAndDigit;

    public PasswordPolicy(int minLength, boolean requireLetterAndDigit) {
        if (minLength < 1) throw new IllegalArgumentException("minLength must be positive");
        this.minLength = minLength;
        this.requireLetterAndDigit = requireLetterAndDigit;
    }

    public void Validate(String newPassword) {
        if (newPassword == null || newPassword.isBlank()) {
            throw new ValidationException("Mật khẩu không được để trống");
        }
        if (newPassword.length() < minLength) {
            throw new ValidationException("Mật khẩu phải có ít nhất " + minLength + " ký tự");
        }
        if (requireLetterAndDigit) {
            boolean hasLetter = newPassword.chars().anyMatch(Character::isLetter);
            boolean hasDigit = newPassword.chars().anyMatch(Character::isDigit);
            if (!hasLetter || !hasDigit) {
                throw new ValidationException("Mật khẩu phải có ít nhất một chữ cái và một chữ số");
            }
        }
    }
}
