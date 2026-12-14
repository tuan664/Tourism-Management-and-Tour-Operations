package TourSystem.Presentation;

import TourSystem.Business.ModuleD.BookingStatisticsService;
import TourSystem.Business.ModuleD.ProfitReportService;
import TourSystem.Business.ModuleD.RevenueReportService;
import TourSystem.Domain.ModuleD.BookingStatisticsReport;
import TourSystem.Domain.ModuleD.ProfitReport;
import TourSystem.Domain.ModuleD.ReportCriteria;
import TourSystem.Domain.ModuleD.RevenueReport;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class ReportConsole {
    private final ConsoleIO io;
    private final RevenueReportService revenueService;
    private final BookingStatisticsService statisticsService;
    private final ProfitReportService profitService;

    public ReportConsole(RevenueReportService revenueService, BookingStatisticsService statisticsService,
                         ProfitReportService profitService) {
        this(new ConsoleIO(), revenueService, statisticsService, profitService);
    }

    public ReportConsole(ConsoleIO io, RevenueReportService revenueService,
                         BookingStatisticsService statisticsService, ProfitReportService profitService) {
        this.io = io;
        this.revenueService = revenueService;
        this.statisticsService = statisticsService;
        this.profitService = profitService;
    }

    public void showMenu() {
        while (true) {
            printMenu();
            switch (io.readInt("Chọn: ")) {
                case 1 -> runRevenueReport();
                case 2 -> runBookingStatistics();
                case 3 -> runProfitReport();
                case 0 -> { return; }
                default -> System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }

    public RevenueReport showRevenueReport(ReportCriteria criteria) {
        RevenueReport report = revenueService.generateRevenueReport(criteria);
        System.out.println(report.summary());
        return report;
    }

    public BookingStatisticsReport showBookingStatistics(ReportCriteria criteria) {
        BookingStatisticsReport report = statisticsService.generateBookingStatistics(criteria);
        System.out.println(report.summary());
        return report;
    }

    public ProfitReport showProfitReport(ReportCriteria criteria) {
        ProfitReport report = profitService.generateDepartureProfitReport(criteria);
        System.out.println(report.summary());
        return report;
    }

    private void runRevenueReport() {
        try {
            showRevenueReport(readCriteria(false));
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    private void runBookingStatistics() {
        try {
            showBookingStatistics(readCriteria(false));
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    private void runProfitReport() {
        try {
            showProfitReport(readCriteria(true));
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    private ReportCriteria readCriteria(boolean requireDeparture) {
        System.out.println("Để trống bộ lọc nếu muốn lấy tất cả dữ liệu phù hợp.");
        LocalDate from = readOptionalDate("Từ ngày (yyyy-MM-dd): ");
        LocalDate to = readOptionalDate("Đến ngày (yyyy-MM-dd): ");
        String tourId = io.readLine("Mã tour: ");
        String departureId = io.readLine("Mã lịch khởi hành" + (requireDeparture ? " (bắt buộc)" : "") + ": ");
        if (requireDeparture && departureId.isBlank()) {
            throw new IllegalArgumentException("Báo cáo lợi nhuận cần mã lịch khởi hành.");
        }
        return new ReportCriteria(from, to, tourId, departureId);
    }

    private LocalDate readOptionalDate(String prompt) {
        while (true) {
            String value = io.readLine(prompt);
            if (value.isBlank()) return null;
            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException e) {
                System.out.println("Ngày phải có định dạng yyyy-MM-dd.");
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n=== BÁO CÁO VÀ THỐNG KÊ ===");
        System.out.println("1. Báo cáo doanh thu theo tour và kỳ");
        System.out.println("2. Thống kê trạng thái booking");
        System.out.println("3. Báo cáo chi phí và lợi nhuận theo chuyến");
        System.out.println("0. Quay lại");
    }

    private static void showError(RuntimeException e) {
        System.out.println("Không thể tạo báo cáo: "
                + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
    }
}
