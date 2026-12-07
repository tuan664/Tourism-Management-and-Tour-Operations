package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Enums.RequirementType;
import java.math.BigDecimal;

public class ResourceRequirement extends BaseEntity {
    private final RequirementType Type;
    private final int Quantity;
    private final String Description;
    private final BigDecimal EstimatedCost;
    private final boolean Mandatory;

    public ResourceRequirement(RequirementType type, int quantity, String description, BigDecimal estimatedCost, boolean mandatory) {
        super();
        if (type == null) throw new IllegalArgumentException("Loại nhu cầu không được null");
        if (quantity <= 0) throw new IllegalArgumentException("Số lượng nhu cầu phải lớn hơn 0");
        if (estimatedCost == null || estimatedCost.signum() < 0) throw new IllegalArgumentException("Chi phí dự kiến không hợp lệ");
        Type = type; Quantity = quantity; Description = description == null ? "" : description.trim();
        EstimatedCost = estimatedCost; Mandatory = mandatory;
    }
    public RequirementType getType() { return Type; }
    public int getQuantity() { return Quantity; }
    public String getDescription() { return Description; }
    public BigDecimal getEstimatedCost() { return EstimatedCost; }
    public boolean isMandatory() { return Mandatory; }
    public boolean validate() { return Type != null && Quantity > 0 && EstimatedCost.signum() >= 0; }
}
