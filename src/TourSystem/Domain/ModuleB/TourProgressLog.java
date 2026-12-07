package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Enums.DepartureStatus;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class TourProgressLog extends BaseEntity {
    private final String DepartureId;
    private final String GuideId;
    private final LocalDateTime RecordedAt;
    private final String Description;
    private final DepartureStatus StatusSnapshot;

    public TourProgressLog(String departureId, String guideId, String description, DepartureStatus statusSnapshot) {
        super();
        if (departureId == null || departureId.isBlank() || guideId == null || guideId.isBlank()) throw new IllegalArgumentException("DepartureId và GuideId bắt buộc");
        if (description == null || description.isBlank() || statusSnapshot == null) throw new IllegalArgumentException("Nội dung và trạng thái ghi nhận bắt buộc");
        DepartureId = departureId; GuideId = guideId; Description = description.trim(); StatusSnapshot = statusSnapshot; RecordedAt = LocalDateTime.now();
    }
    public String getDepartureId() { return DepartureId; }
    public String getGuideId() { return GuideId; }
    public LocalDateTime getRecordedAt() { return RecordedAt; }
    public String getDescription() { return Description; }
    public DepartureStatus getStatusSnapshot() { return StatusSnapshot; }
    public String toLogLine() {
        return "[" + RecordedAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")) + "] " + StatusSnapshot + " - " + Description;
    }
}
