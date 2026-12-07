package TourSystem.Domain.ModuleD;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class RevenueReport extends Report {
    private final List<RevenueLine> Lines;
    private final BigDecimal TotalBookingValue;
    private final BigDecimal TotalCollected;
    private final BigDecimal TotalRefunded;
    private final BigDecimal NetCollected;
    public RevenueReport(ReportCriteria criteria, List<RevenueLine> lines) {
        super("Báo cáo doanh thu", criteria.getFromDate(), criteria.getToDate());
        Lines = new ArrayList<>(lines == null ? List.of() : lines);
        TotalBookingValue = Lines.stream().map(RevenueLine::getBookingValue).reduce(BigDecimal.ZERO, BigDecimal::add);
        TotalCollected = Lines.stream().map(RevenueLine::getCollectedAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        TotalRefunded = Lines.stream().map(RevenueLine::getRefundedAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        NetCollected = TotalCollected.subtract(TotalRefunded);
    }
    public List<RevenueLine> getLines() { return Collections.unmodifiableList(Lines); }
    public BigDecimal getTotalBookingValue() { return TotalBookingValue; }
    public BigDecimal getTotalCollected() { return TotalCollected; }
    public BigDecimal getTotalRefunded() { return TotalRefunded; }
    public BigDecimal getNetCollected() { return NetCollected; }
    public BigDecimal calculateNetCollected() { return TotalCollected.subtract(TotalRefunded); }
    @Override public String summary() {
        return String.format("%s: Giá trị booking %s; đã thu %s; đã hoàn %s; thực thu ròng %s", getTitle(), TotalBookingValue, TotalCollected, TotalRefunded, NetCollected);
    }
}
