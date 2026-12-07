package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Common.BaseEntity;
import java.math.BigDecimal;

public abstract class TravelService extends BaseEntity {
    private String Name;
    private final String PartnerId;
    private BigDecimal UnitPrice;
    private String Description;
    private boolean Available;

    protected TravelService(String name, String partnerId, BigDecimal unitPrice, String description, boolean available) {
        super();
        if (name == null || name.isBlank() || partnerId == null || partnerId.isBlank()) throw new IllegalArgumentException("Tên dịch vụ và PartnerId là bắt buộc");
        if (unitPrice == null || unitPrice.signum() < 0) throw new IllegalArgumentException("Đơn giá không hợp lệ");
        Name = name.trim(); PartnerId = partnerId; UnitPrice = unitPrice; Description = description == null ? "" : description.trim(); Available = available;
    }
    public String getName() { return Name; }
    public String getPartnerId() { return PartnerId; }
    public BigDecimal getUnitPrice() { return UnitPrice; }
    public String getDescription() { return Description; }
    public boolean isAvailable() { return Available; }
    public void updateInfo(String name, BigDecimal unitPrice, String description, boolean available) {
        if (name == null || name.isBlank() || unitPrice == null || unitPrice.signum() < 0) throw new IllegalArgumentException("Thông tin dịch vụ không hợp lệ");
        Name = name.trim(); UnitPrice = unitPrice; Description = description == null ? "" : description.trim(); Available = available; touch();
    }
    protected BigDecimal cost(int quantity, int units) {
        if (!validateRequest(quantity, units)) throw new IllegalArgumentException("Số lượng hoặc số đơn vị sử dụng không hợp lệ");
        return UnitPrice.multiply(BigDecimal.valueOf(quantity)).multiply(BigDecimal.valueOf(units));
    }
    public abstract BigDecimal calculateCost(int quantity, int units);
    public abstract boolean validateRequest(int quantity, int units);
}
