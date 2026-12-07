package TourSystem.Domain.ModuleD;

import TourSystem.Domain.Enums.BookingStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class BookingStatisticsReport extends Report {
    private final List<StatusStat> Items;
    private final int TotalBookings;
    private final int TotalPassengers;
    public BookingStatisticsReport(ReportCriteria criteria, List<StatusStat> items, int totalBookings, int totalPassengers) {
        super("Thống kê trạng thái booking", criteria.getFromDate(), criteria.getToDate());
        Items = new ArrayList<>(items == null ? List.of() : items);
        if (totalBookings < 0 || totalPassengers < 0) throw new IllegalArgumentException("Tổng thống kê không hợp lệ");
        TotalBookings = totalBookings; TotalPassengers = totalPassengers;
    }
    public List<StatusStat> getItems() { return Collections.unmodifiableList(Items); }
    public int getTotalBookings() { return TotalBookings; }
    public int getTotalPassengers() { return TotalPassengers; }
    public BigDecimal getRatio(BookingStatus status) {
        if (TotalBookings == 0 || status == null) return BigDecimal.ZERO;
        return Items.stream().filter(i -> i.getStatus() == status).findFirst().map(StatusStat::getRatio).orElse(BigDecimal.ZERO);
    }
    @Override public String summary() { return "Tổng " + TotalBookings + " booking, " + TotalPassengers + " hành khách"; }
}
