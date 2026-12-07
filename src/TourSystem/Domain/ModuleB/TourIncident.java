package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Enums.IncidentSeverity;
import TourSystem.Domain.Enums.IncidentStatus;
import java.time.LocalDateTime;

public class TourIncident extends BaseEntity {
    private final String DepartureId;
    private final String ReportedByGuideId;
    private final String Description;
    private final IncidentSeverity Severity;
    private IncidentStatus Status = IncidentStatus.OPEN;
    private final LocalDateTime ReportedAt = LocalDateTime.now();
    private LocalDateTime ResolvedAt;

    public TourIncident(String departureId, String guideId, String description, IncidentSeverity severity) {
        super();
        if (departureId == null || departureId.isBlank() || guideId == null || guideId.isBlank()) throw new IllegalArgumentException("Chuyến đi và hướng dẫn viên báo cáo là bắt buộc");
        if (description == null || description.isBlank() || severity == null) throw new IllegalArgumentException("Nội dung và mức độ sự cố là bắt buộc");
        DepartureId = departureId; ReportedByGuideId = guideId; Description = description.trim(); Severity = severity;
    }
    public String getDepartureId() { return DepartureId; }
    public String getReportedByGuideId() { return ReportedByGuideId; }
    public String getDescription() { return Description; }
    public IncidentSeverity getSeverity() { return Severity; }
    public IncidentStatus getStatus() { return Status; }
    public LocalDateTime getReportedAt() { return ReportedAt; }
    public LocalDateTime getResolvedAt() { return ResolvedAt; }
    public boolean isCritical() { return Severity == IncidentSeverity.CRITICAL; }
    public boolean isResolvedOrHandedOver() { return Status == IncidentStatus.RESOLVED || Status == IncidentStatus.HANDED_OVER; }
    public void updateStatus(IncidentStatus status) {
        if (status == null) throw new IllegalArgumentException("Trạng thái sự cố không được null");
        if (isResolvedOrHandedOver()) throw new IllegalStateException("Sự cố đã xử lý không được chuyển trạng thái tiếp");
        if (status == IncidentStatus.OPEN) throw new IllegalStateException("Không thể chuyển ngược về OPEN");
        Status = status;
        if (isResolvedOrHandedOver()) ResolvedAt = LocalDateTime.now();
        touch();
    }
}
