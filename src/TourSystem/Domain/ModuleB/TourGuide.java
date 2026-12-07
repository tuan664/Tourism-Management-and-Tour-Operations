package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Common.Person;
import TourSystem.Domain.Enums.GuideStatus;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TourGuide extends Person {
    private final String LicenseNo;
    private final List<String> Languages;
    private final List<String> Specialties;
    private GuideStatus Status;

    public TourGuide(String fullName, String phone, String email, LocalDateTime dateOfBirth,
                     String licenseNo, List<String> languages, List<String> specialties,
                     GuideStatus status) {
        super(fullName, phone, email, dateOfBirth);
        if (licenseNo == null || licenseNo.isBlank()) throw new IllegalArgumentException("Mã/chứng chỉ hướng dẫn viên không được để trống");
        if (status == null) throw new IllegalArgumentException("Trạng thái hướng dẫn viên không được null");
        this.LicenseNo = licenseNo.trim();
        this.Languages = cleanList(languages);
        this.Specialties = cleanList(specialties);
        this.Status = status;
    }

    private static List<String> cleanList(List<String> values) {
        if (values == null) return new ArrayList<>();
        List<String> result = new ArrayList<>();
        for (String value : values) if (value != null && !value.isBlank()) result.add(value.trim());
        return result;
    }

    @Override public String GetRoleLabel() { return "Hướng dẫn viên"; }
    public String getLicenseNo() { return LicenseNo; }
    public List<String> getLanguages() { return Collections.unmodifiableList(Languages); }
    public List<String> getSpecialties() { return Collections.unmodifiableList(Specialties); }
    public GuideStatus getStatus() { return Status; }
    public boolean hasSpecialty(String specialty) {
        return specialty != null && Specialties.stream().anyMatch(s -> s.equalsIgnoreCase(specialty.trim()));
    }
    public boolean isAvailableForAssignment() { return Status == GuideStatus.ACTIVE; }
    public void setStatus(GuideStatus status) {
        if (status == null) throw new IllegalArgumentException("Trạng thái không được null");
        Status = status;
        touch();
    }
    public void updateQualifications(List<String> languages, List<String> specialties) {
        Languages.clear(); Languages.addAll(cleanList(languages));
        Specialties.clear(); Specialties.addAll(cleanList(specialties));
        touch();
    }
}
