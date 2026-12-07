package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Enums.PlanStatus;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class OperationPlan extends BaseEntity {
    private final String DepartureId;
    private int TotalTravelers;
    private final List<ResourceRequirement> Requirements = new ArrayList<>();
    private BigDecimal EstimatedCost = BigDecimal.ZERO;
    private PlanStatus Status = PlanStatus.DRAFT;

    public OperationPlan(String departureId, int totalTravelers) {
        super();
        if (departureId == null || departureId.isBlank()) throw new IllegalArgumentException("DepartureId không được để trống");
        if (totalTravelers < 0) throw new IllegalArgumentException("Số hành khách không được âm");
        DepartureId = departureId; TotalTravelers = totalTravelers;
    }
    public String getDepartureId() { return DepartureId; }
    public int getTotalTravelers() { return TotalTravelers; }
    public List<ResourceRequirement> getRequirements() { return Collections.unmodifiableList(Requirements); }
    public BigDecimal getEstimatedCost() { return EstimatedCost; }
    public PlanStatus getStatus() { return Status; }
    public void addRequirement(ResourceRequirement requirement) {
        ensureDraft();
        if (requirement == null || !requirement.validate()) throw new IllegalArgumentException("Nhu cầu tài nguyên không hợp lệ");
        Requirements.add(requirement); recalculateCost(); touch();
    }
    public void replaceRequirements(List<ResourceRequirement> requirements) {
        ensureDraft();
        if (requirements == null || requirements.stream().anyMatch(r -> r == null || !r.validate())) throw new IllegalArgumentException("Danh sách nhu cầu không hợp lệ");
        Requirements.clear(); Requirements.addAll(requirements); recalculateCost(); touch();
    }
    public void updateTravelerCount(int count) {
        ensureDraft(); if (count < 0) throw new IllegalArgumentException("Số khách không hợp lệ");
        TotalTravelers = count; touch();
    }
    public BigDecimal recalculateCost() {
        EstimatedCost = Requirements.stream().map(ResourceRequirement::getEstimatedCost).reduce(BigDecimal.ZERO, BigDecimal::add);
        return EstimatedCost;
    }
    public void finalizePlan() {
        ensureDraft();
        if (Requirements.isEmpty()) throw new IllegalStateException("Kế hoạch phải có ít nhất một nhu cầu tài nguyên");
        if (Requirements.stream().anyMatch(r -> !r.validate())) throw new IllegalStateException("Kế hoạch có nhu cầu tài nguyên không hợp lệ");
        recalculateCost(); Status = PlanStatus.FINAL; touch();
    }
    private void ensureDraft() { if (Status != PlanStatus.DRAFT) throw new IllegalStateException("Kế hoạch FINAL không được chỉnh sửa"); }
}
