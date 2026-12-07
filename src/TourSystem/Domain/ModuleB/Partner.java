package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Enums.ActiveStatus;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Partner extends BaseEntity {
    private String Name;
    private String ContactPerson;
    private String Phone;
    private String Email;
    private ActiveStatus Status;
    private final List<String> ServiceIds = new ArrayList<>();

    public Partner(String name, String contactPerson, String phone, String email, ActiveStatus status) {
        super();
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Tên đối tác không được để trống");
        if (status == null) throw new IllegalArgumentException("Trạng thái đối tác không được null");
        Name = name.trim(); ContactPerson = clean(contactPerson); Phone = clean(phone); Email = clean(email); Status = status;
    }
    private static String clean(String value) { return value == null ? "" : value.trim(); }
    public String getName() { return Name; }
    public String getContactPerson() { return ContactPerson; }
    public String getPhone() { return Phone; }
    public String getEmail() { return Email; }
    public ActiveStatus getStatus() { return Status; }
    public List<String> getServiceIds() { return Collections.unmodifiableList(ServiceIds); }
    public void addService(TravelService service) {
        if (service == null || !getId().equals(service.getPartnerId())) throw new IllegalArgumentException("Dịch vụ không thuộc đối tác này");
        if (!ServiceIds.contains(service.getId())) { ServiceIds.add(service.getId()); touch(); }
    }
    public void updateContact(String name, String contactPerson, String phone, String email) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Tên đối tác không được để trống");
        Name = name.trim(); ContactPerson = clean(contactPerson); Phone = clean(phone); Email = clean(email); touch();
    }
    public void deactivate() { Status = ActiveStatus.INACTIVE; touch(); }
}
