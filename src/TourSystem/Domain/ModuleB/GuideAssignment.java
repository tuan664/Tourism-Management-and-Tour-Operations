package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Enums.AssignmentStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class GuideAssignment extends BaseEntity {
    private final String DepartureId;
    private final String GuideId;
    private AssignmentStatus Status;
    private final LocalDate StartDate;
    private final LocalDate EndDate;
    private final LocalDateTime AssignedAt;
    private LocalDateTime EndedAt;
    private String ChangeReason;
    private String ReplacesId;

    public GuideAssignment(String departureId, String guideId, LocalDate startDate, LocalDate endDate) {
        super();
        if (departureId == null || departureId.isBlank() || guideId == null || guideId.isBlank()) throw new IllegalArgumentException("DepartureId và GuideId bắt buộc");
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) throw new IllegalArgumentException("Khoảng phân công không hợp lệ");
        DepartureId = departureId; GuideId = guideId; StartDate = startDate; EndDate = endDate;
        Status = AssignmentStatus.ACTIVE; AssignedAt = LocalDateTime.now();
    }
    public String getDepartureId() { return DepartureId; }
    public String getGuideId() { return GuideId; }
    public AssignmentStatus getStatus() { return Status; }
    public LocalDate getStartDate() { return StartDate; }
    public LocalDate getEndDate() { return EndDate; }
    public LocalDateTime getAssignedAt() { return AssignedAt; }
    public LocalDateTime getEndedAt() { return EndedAt; }
    public String getChangeReason() { return ChangeReason; }
    public String getReplacesId() { return ReplacesId; }
    public boolean isActive() { return Status == AssignmentStatus.ACTIVE; }
    public boolean overlapsWith(LocalDate from, LocalDate to) {
        return from != null && to != null && !to.isBefore(from) && !EndDate.isBefore(from) && !StartDate.isAfter(to);
    }
    public void cancel(String reason) { finish(AssignmentStatus.CANCELLED, reason, null); }
    public void markReplaced(String newAssignmentId) { markReplaced(newAssignmentId, "Thay thế bởi " + newAssignmentId); }
    public void markReplaced(String newAssignmentId, String reason) {
        if (newAssignmentId == null || newAssignmentId.isBlank()) throw new IllegalArgumentException("Mã phân công thay thế không được để trống");
        finish(AssignmentStatus.REPLACED, reason == null || reason.isBlank() ? "Thay thế bởi " + newAssignmentId : reason, newAssignmentId);
    }
    private void finish(AssignmentStatus status, String reason, String replacementId) {
        if (!isActive()) throw new IllegalStateException("Chỉ phân công ACTIVE mới được kết thúc");
        Status = status; EndedAt = LocalDateTime.now(); ChangeReason = reason == null ? "" : reason.trim(); ReplacesId = replacementId; touch();
    }
}
