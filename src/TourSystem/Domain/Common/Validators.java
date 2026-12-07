package TourSystem.Domain.Common;


import TourSystem.Exceptions.ValidationException;
import java.math.BigDecimal;
import java.util.regex.Pattern;

public final class Validators {
    private Validators() { }

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    public static String requireEmail(String value){
        String email = requireText(value, "Email");
        if (!EMAIL_PATTERN.matcher(email).matches()){
            throw new ValidationException("Email không hợp lệ " + email);
        }
        return email;
    }

    public static String requireText(String value, String field) throws ValidationException{
        if (value == null || value.isBlank()){
            throw new ValidationException(field + " không được để trống");
        }
        return value.trim();
    }

    public static <T> T requireNotNull(T value, String field) throws ValidationException{
        if (value == null) throw new ValidationException(field + "không được để null");
        return value;
    }

    public static <T extends Number> T requirePositive(T value, String field) throws ValidationException{
        if (value == null || new BigDecimal(value.toString()).signum() <= 0) {
            throw new ValidationException(field + " phải lớn hơn 0");
        }
        return value;
    }

    public static BigDecimal requireNonNegative(BigDecimal value, String field) throws ValidationException{
        if (value == null || value.signum() < 0) throw new ValidationException(field + " không được âm");
        return value;
    }
}
