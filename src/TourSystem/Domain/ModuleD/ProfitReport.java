package TourSystem.Domain.ModuleD;

import TourSystem.Domain.Enums.CostType;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public class ProfitReport extends Report {
    private final String DepartureId;
    private final Map<CostType, BigDecimal> CostByType;
    private final BigDecimal TotalServiceCost;
    private final BigDecimal NetRevenue;
    private final BigDecimal ProvisionalProfit;
    public ProfitReport(ReportCriteria criteria, String departureId, Map<CostType, BigDecimal> costByType, BigDecimal totalServiceCost, BigDecimal netRevenue) {
        super("Báo cáo chi phí và lợi nhuận tạm tính", criteria.getFromDate(), criteria.getToDate());
        if (departureId == null || departureId.isBlank()) throw new IllegalArgumentException("DepartureId bắt buộc");
        DepartureId = departureId;
        CostByType = new EnumMap<>(CostType.class);
        if (costByType != null) costByType.forEach((k,v) -> CostByType.put(k, v == null ? BigDecimal.ZERO : v));
        TotalServiceCost = totalServiceCost == null ? BigDecimal.ZERO : totalServiceCost;
        NetRevenue = netRevenue == null ? BigDecimal.ZERO : netRevenue;
        ProvisionalProfit = NetRevenue.subtract(TotalServiceCost);
    }
    public String getDepartureId() { return DepartureId; }
    public Map<CostType, BigDecimal> getCostByType() { return Collections.unmodifiableMap(CostByType); }
    public BigDecimal getTotalServiceCost() { return TotalServiceCost; }
    public BigDecimal getNetRevenue() { return NetRevenue; }
    public BigDecimal getProvisionalProfit() { return ProvisionalProfit; }
    public BigDecimal calculateProfit() { return NetRevenue.subtract(TotalServiceCost); }
    @Override public String summary() {
        return "Chuyến " + DepartureId + ": thực thu ròng " + NetRevenue + "; chi phí dịch vụ " + TotalServiceCost + "; lợi nhuận tạm tính " + ProvisionalProfit;
    }
}
