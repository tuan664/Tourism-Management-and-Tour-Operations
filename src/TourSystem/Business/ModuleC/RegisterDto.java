package TourSystem.Business.ModuleC;

import java.time.LocalDateTime;

/** Registration input. The role is assigned by AuthService, not supplied by the caller. */
public final class RegisterDto {
    private final String username;
    private final String password;
    private final String email;
    private final String fullName;
    private final String phone;
    private final LocalDateTime dateOfBirth;
    private final String address;
    private final String identityNo;

    public RegisterDto(String username, String password, String email, String fullName,
                       String phone, LocalDateTime dateOfBirth, String address, String identityNo) {
        this.username = username;
        this.password = password;
        this.email = email;
        this.fullName = fullName;
        this.phone = phone;
        this.dateOfBirth = dateOfBirth;
        this.address = address;
        this.identityNo = identityNo;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getEmail() { return email; }
    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
    public LocalDateTime getDateOfBirth() { return dateOfBirth; }
    public String getAddress() { return address; }
    public String getIdentityNo() { return identityNo; }
}
