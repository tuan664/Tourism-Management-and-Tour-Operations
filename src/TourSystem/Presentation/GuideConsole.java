package TourSystem.Presentation;

import TourSystem.Business.ModuleB.IncidentService;
import TourSystem.Business.ModuleB.TourProgressService;
import TourSystem.Domain.Enums.IncidentSeverity;
import TourSystem.Domain.ModuleB.TourIncident;
import TourSystem.Domain.ModuleB.TourProgressLog;
import TourSystem.Domain.ModuleC.UserAccount;

import java.util.List;
import java.util.Locale;

public class GuideConsole {
    private final ConsoleIO io;
    private final UserAccount userAccount;
    private final TourProgressService progressService;
    private final IncidentService incidentService;

    /** Kept for callers that only use the service facade methods. */
    public GuideConsole(TourProgressService progressService, IncidentService incidentService) {
        this(null, null, progressService, incidentService);
    }

    public GuideConsole(ConsoleIO io, UserAccount userAccount, TourProgressService progressService,
                        IncidentService incidentService) {
        this.io = io;
        this.userAccount = userAccount;
        this.progressService = progressService;
        this.incidentService = incidentService;
    }

    public void showMenu() {
        if (io == null) {
            printMenu();
            return;
        }

        while (true) {
            printMenu();
            switch (io.readInt("Chọn: ")) {
                case 1 -> updateProgressFromInput();
                case 2 -> reportIncidentFromInput();
                case 3 -> showProgressLogsFromInput();
                case 0 -> { return; }
                default -> System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }

    public TourProgressLog updateProgress(String departureId, String guideId, String note) {
        return progressService.updateTourProgress(departureId, guideId, note);
    }

    public TourIncident reportIncident(String departureId, String guideId, String description,
                                       IncidentSeverity severity) {
        return incidentService.reportIncident(departureId, guideId, description, severity);
    }

    public List<TourProgressLog> getProgressLogs(String departureId) {
        return progressService.getProgressLogs(departureId);
    }

    private void updateProgressFromInput() {
        try {
            TourProgressLog log = updateProgress(readDepartureId(), currentGuideId(),
                    io.readLine("Nội dung cập nhật: "));
            System.out.println("Đã ghi nhận: " + log.toLogLine());
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    private void reportIncidentFromInput() {
        try {
            String departureId = readDepartureId();
            String guideId = currentGuideId();
            String description = io.readLine("Mô tả sự cố: ");
            IncidentSeverity severity = readEnum(IncidentSeverity.class,
                    "Mức độ (LOW/MEDIUM/HIGH/CRITICAL): ");
            TourIncident incident = reportIncident(departureId, guideId, description, severity);
            System.out.printf("Đã ghi nhận sự cố %s (%s).%n", incident.getId(), incident.getSeverity());
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    private void showProgressLogsFromInput() {
        try {
            List<TourProgressLog> logs = getProgressLogs(readDepartureId());
            if (logs.isEmpty()) {
                System.out.println("Chưa có nhật ký tiến độ cho chuyến này.");
                return;
            }
            logs.forEach(log -> System.out.printf("[%s] %s | hướng dẫn viên: %s%n",
                    log.getRecordedAt(), log.toLogLine(), log.getGuideId()));
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    private String currentGuideId() {
        String guideId = userAccount == null ? null : userAccount.getPersonId();
        if (guideId == null || guideId.isBlank()) {
            throw new IllegalStateException("Tài khoản chưa được liên kết với hồ sơ hướng dẫn viên.");
        }
        return guideId;
    }

    private String readDepartureId() {
        return io.readLine("Mã lịch khởi hành: ");
    }

    private <E extends Enum<E>> E readEnum(Class<E> enumType, String prompt) {
        while (true) {
            try {
                return Enum.valueOf(enumType, io.readLine(prompt).trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                System.out.println("Giá trị không hợp lệ.");
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n=== HƯỚNG DẪN VIÊN ===");
        System.out.println("1. Cập nhật tiến độ chuyến được phân công");
        System.out.println("2. Báo cáo sự cố");
        System.out.println("3. Xem nhật ký tiến độ");
        System.out.println("0. Đăng xuất");
    }

    private static void showError(RuntimeException e) {
        System.out.println("Thao tác thất bại: "
                + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
    }
}
