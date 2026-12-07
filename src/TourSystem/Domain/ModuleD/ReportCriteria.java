package TourSystem.Domain.ModuleD;

import java.time.LocalDate;

public class ReportCriteria {
    private final LocalDate FromDate;
    private final LocalDate ToDate;
    private final String TourId;
    private final String DepartureId;

    public ReportCriteria(LocalDate fromDate, LocalDate toDate, String tourId, String departureId) {
        FromDate = fromDate; ToDate = toDate; TourId = blankToNull(tourId); DepartureId = blankToNull(departureId);
    }
    private static String blankToNull(String s) { return s == null || s.isBlank() ? null : s.trim(); }
    public LocalDate getFromDate() { return FromDate; }
    public LocalDate getToDate() { return ToDate; }
    public String getTourId() { return TourId; }
    public String getDepartureId() { return DepartureId; }
    public boolean isValid() { return (FromDate == null || ToDate == null || !ToDate.isBefore(FromDate)); }
    public void validate() { if (!isValid()) throw new IllegalArgumentException("Từ ngày không được sau đến ngày"); }
}
