package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Enums.AssignmentStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class VehicleAssignment extends BaseEntity {
    private final String DepartureId;
    private final String VehicleId;
    private final LocalDate From;
    private final LocalDate To;
    private AssignmentStatus Status = AssignmentStatus.ACTIVE;
    private final LocalDateTime AssignedAt = LocalDateTime.now();
    private LocalDateTime EndedAt;

    public VehicleAssignment(String departureId, String vehicleId, LocalDate from, LocalDate to) {
        super();
        if (departureId == null || departureId.isBlank() || vehicleId == null || vehicleId.isBlank()) throw new IllegalArgumentException("DepartureId và VehicleId bắt buộc");
        if (from == null || to == null || to.isBefore(from)) throw new IllegalArgumentException("Khoảng bố trí xe không hợp lệ");
        DepartureId = departureId; VehicleId = vehicleId; From = from; To = to;
    }
    public String getDepartureId() { return DepartureId; }
    public String getVehicleId() { return VehicleId; }
    public LocalDate getFrom() { return From; }
    public LocalDate getTo() { return To; }
    public AssignmentStatus getStatus() { return Status; }
    public LocalDateTime getAssignedAt() { return AssignedAt; }
    public LocalDateTime getEndedAt() { return EndedAt; }
    public boolean isActive() { return Status == AssignmentStatus.ACTIVE; }
    public boolean overlapsWith(LocalDate from, LocalDate to) {
        return from != null && to != null && !to.isBefore(from) && !To.isBefore(from) && !From.isAfter(to);
    }
    public void cancel() {
        if (!isActive()) throw new IllegalStateException("Chỉ phân công ACTIVE mới được hủy");
        Status = AssignmentStatus.CANCELLED; EndedAt = LocalDateTime.now(); touch();
    }
}
