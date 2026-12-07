package TourSystem.Presentation;

import TourSystem.Business.ModuleB.IncidentService;
import TourSystem.Business.ModuleB.TourProgressService;
import TourSystem.Domain.Enums.IncidentSeverity;
import TourSystem.Domain.ModuleB.TourIncident;
import TourSystem.Domain.ModuleB.TourProgressLog;
import java.util.List;

public class GuideConsole {
    private final TourProgressService progressService;
    private final IncidentService incidentService;
    public GuideConsole(TourProgressService progressService, IncidentService incidentService) {
        this.progressService = progressService; this.incidentService = incidentService;
    }
    public void showMenu() {
        System.out.println("=== HƯỚNG DẪN VIÊN ===");
        System.out.println("1. Cập nhật tiến độ chuyến được phân công");
        System.out.println("2. Báo cáo sự cố");
        System.out.println("3. Xem nhật ký tiến độ");
    }
    public TourProgressLog updateProgress(String departureId, String guideId, String note) {
        return progressService.updateTourProgress(departureId, guideId, note);
    }
    public TourIncident reportIncident(String departureId, String guideId, String description, IncidentSeverity severity) {
        return incidentService.reportIncident(departureId, guideId, description, severity);
    }
    public List<TourProgressLog> getProgressLogs(String departureId) { return progressService.getProgressLogs(departureId); }
}
