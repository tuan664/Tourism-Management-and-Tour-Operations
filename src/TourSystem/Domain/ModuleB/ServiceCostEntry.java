package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Enums.CostType;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class ServiceCostEntry extends BaseEntity {
    private final String ReservationId;
    private final CostType Type;
    private final BigDecimal Amount;
    private final String Note;
    private final LocalDateTime RecordedAt;

    public ServiceCostEntry(String reservationId, CostType type, BigDecimal amount, String note) {
        super();
        if (reservationId == null || reservationId.isBlank() || type == null || amount == null || amount.signum() < 0) throw new IllegalArgumentException("Dòng chi phí không hợp lệ");
        ReservationId = reservationId; Type = type; Amount = amount; Note = note == null ? "" : note.trim(); RecordedAt = LocalDateTime.now();
    }
    public String getReservationId() { return ReservationId; }
    public CostType getType() { return Type; }
    public BigDecimal getAmount() { return Amount; }
    public String getNote() { return Note; }
    public LocalDateTime getRecordedAt() { return RecordedAt; }
    public boolean isActualOrAdjustment() { return Type == CostType.ACTUAL || Type == CostType.ADJUSTMENT; }
}
