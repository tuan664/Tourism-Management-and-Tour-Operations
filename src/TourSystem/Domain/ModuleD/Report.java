package TourSystem.Domain.ModuleD;

import java.time.LocalDate;
import java.time.LocalDateTime;

public abstract class Report {
    private final String Title;
    private final LocalDate FromDate;
    private final LocalDate ToDate;
    private final LocalDateTime GeneratedAt;
    protected Report(String title, LocalDate fromDate, LocalDate toDate) {
        if (title == null || title.isBlank()) throw new IllegalArgumentException("Tiêu đề báo cáo không được để trống");
        if (fromDate != null && toDate != null && toDate.isBefore(fromDate)) throw new IllegalArgumentException("Kỳ báo cáo không hợp lệ");
        Title = title.trim(); FromDate = fromDate; ToDate = toDate; GeneratedAt = LocalDateTime.now();
    }
    public String getTitle() { return Title; }
    public LocalDate getFromDate() { return FromDate; }
    public LocalDate getToDate() { return ToDate; }
    public LocalDateTime getGeneratedAt() { return GeneratedAt; }
    public abstract String summary();
}
