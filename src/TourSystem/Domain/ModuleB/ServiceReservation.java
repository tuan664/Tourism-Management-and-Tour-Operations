package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Enums.ReservationStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.EnumMap;
import java.util.Map;
import TourSystem.Domain.Enums.CostType;

public class ServiceReservation extends BaseEntity {
    private final String DepartureId;
    private final String ServiceId;
    private final String RequirementId;
    private final int Quantity;
    private final LocalDate UsageFrom;
    private final LocalDate UsageTo;
    private BigDecimal UnitPriceSnapshot;
    private ReservationStatus Status = ReservationStatus.REQUESTED;
    private final List<ServiceCostEntry> CostEntries = new ArrayList<>();

    public ServiceReservation(String departureId, String serviceId, String requirementId, int quantity, LocalDate usageFrom, LocalDate usageTo) {
        super();
        if (departureId == null || departureId.isBlank() || serviceId == null || serviceId.isBlank()) throw new IllegalArgumentException("DepartureId và ServiceId bắt buộc");
        if (quantity <= 0 || usageFrom == null || usageTo == null || usageTo.isBefore(usageFrom)) throw new IllegalArgumentException("Thông tin đặt dịch vụ không hợp lệ");
        DepartureId = departureId; ServiceId = serviceId; RequirementId = requirementId == null ? "" : requirementId;
        Quantity = quantity; UsageFrom = usageFrom; UsageTo = usageTo;
    }
    public String getDepartureId() { return DepartureId; }
    public String getServiceId() { return ServiceId; }
    public String getRequirementId() { return RequirementId; }
    public int getQuantity() { return Quantity; }
    public LocalDate getUsageFrom() { return UsageFrom; }
    public LocalDate getUsageTo() { return UsageTo; }
    public BigDecimal getUnitPriceSnapshot() { return UnitPriceSnapshot; }
    public ReservationStatus getStatus() { return Status; }
    public List<ServiceCostEntry> getCostEntries() { return Collections.unmodifiableList(CostEntries); }
    public void confirm(TravelService service) {
        if (Status != ReservationStatus.REQUESTED) throw new IllegalStateException("Chỉ đơn REQUESTED mới được xác nhận");
        if (service == null || !ServiceId.equals(service.getId()) || !service.isAvailable()) throw new IllegalArgumentException("Dịch vụ không hợp lệ hoặc đã ngừng cung cấp");
        UnitPriceSnapshot = service.getUnitPrice(); Status = ReservationStatus.CONFIRMED; touch();
    }
    public void cancel() {
        if (Status != ReservationStatus.REQUESTED && Status != ReservationStatus.CONFIRMED) throw new IllegalStateException("Không thể hủy đơn dịch vụ ở trạng thái " + Status);
        Status = ReservationStatus.CANCELLED; touch();
    }
    public void complete() {
        if (Status != ReservationStatus.CONFIRMED) throw new IllegalStateException("Chỉ đơn CONFIRMED mới hoàn tất được");
        Status = ReservationStatus.COMPLETED; touch();
    }
    public void addCost(ServiceCostEntry entry) {
        if (entry == null || !getId().equals(entry.getReservationId())) throw new IllegalArgumentException("Dòng chi phí không thuộc đơn đặt dịch vụ này");
        CostEntries.add(entry);
        if (calculateTotalCost(CostEntries).signum() < 0) { CostEntries.remove(CostEntries.size() - 1); throw new IllegalArgumentException("Tổng hoàn/điều chỉnh không được làm chi phí ròng âm"); }
        touch();
    }
    public BigDecimal getTotalCost() { return calculateTotalCost(CostEntries); }
    public static BigDecimal calculateTotalCost(List<ServiceCostEntry> entries) {
        Map<CostType, BigDecimal> totals = new EnumMap<>(CostType.class);
        for (ServiceCostEntry entry : entries) totals.merge(entry.getType(), entry.getAmount(), BigDecimal::add);
        boolean hasActual = entries.stream().anyMatch(e -> e.getType() == CostType.ACTUAL);
        BigDecimal base = hasActual ? totals.getOrDefault(CostType.ACTUAL, BigDecimal.ZERO) : totals.getOrDefault(CostType.ESTIMATED, BigDecimal.ZERO);
        return base.add(totals.getOrDefault(CostType.ADJUSTMENT, BigDecimal.ZERO))
                .add(totals.getOrDefault(CostType.CANCEL_FEE, BigDecimal.ZERO))
                .subtract(totals.getOrDefault(CostType.REFUND, BigDecimal.ZERO));
    }
}
