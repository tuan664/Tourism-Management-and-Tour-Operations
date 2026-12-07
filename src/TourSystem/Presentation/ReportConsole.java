package TourSystem.Presentation;

import TourSystem.Business.ModuleD.BookingStatisticsService;
import TourSystem.Business.ModuleD.ProfitReportService;
import TourSystem.Business.ModuleD.RevenueReportService;
import TourSystem.Domain.ModuleD.*;

public class ReportConsole {
    private final RevenueReportService revenueService;
    private final BookingStatisticsService statisticsService;
    private final ProfitReportService profitService;
    public ReportConsole(RevenueReportService revenueService, BookingStatisticsService statisticsService, ProfitReportService profitService) {
        this.revenueService = revenueService; this.statisticsService = statisticsService; this.profitService = profitService;
    }
    public void showMenu() {
        System.out.println("=== BÁO CÁO VÀ THỐNG KÊ ===");
        System.out.println("1. Báo cáo doanh thu theo tour và kỳ");
        System.out.println("2. Thống kê trạng thái booking");
        System.out.println("3. Báo cáo chi phí và lợi nhuận theo chuyến");
    }
    public RevenueReport showRevenueReport(ReportCriteria criteria) {
        RevenueReport report = revenueService.generateRevenueReport(criteria); System.out.println(report.summary()); return report;
    }
    public BookingStatisticsReport showBookingStatistics(ReportCriteria criteria) {
        BookingStatisticsReport report = statisticsService.generateBookingStatistics(criteria); System.out.println(report.summary()); return report;
    }
    public ProfitReport showProfitReport(ReportCriteria criteria) {
        ProfitReport report = profitService.generateDepartureProfitReport(criteria); System.out.println(report.summary()); return report;
    }
}
