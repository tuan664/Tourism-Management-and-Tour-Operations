package TourSystem.Business.ModuleB;

import TourSystem.Business.Contracts.IDepartureEventListener;
import java.time.LocalDate;

public class ResourceReleaseListener implements IDepartureEventListener {
    private final GuideAssignmentService guideAssignments;
    private final VehicleAssignmentService vehicleAssignments;
    private final ServiceReservationService reservations;
    public ResourceReleaseListener(GuideAssignmentService guideAssignments, VehicleAssignmentService vehicleAssignments,
                                   ServiceReservationService reservations) {
        this.guideAssignments = guideAssignments; this.vehicleAssignments = vehicleAssignments; this.reservations = reservations;
    }
    @Override public void onDepartureCancelled(String departureId, String reason) {
        runAll(
                () -> guideAssignments.releaseByDeparture(departureId, "Chuyến bị hủy: " + reason),
                () -> vehicleAssignments.releaseByDeparture(departureId),
                () -> reservations.releaseByDeparture(departureId));
    }
    @Override public void onDeparturePostponed(String departureId, LocalDate newStart, LocalDate newEnd) {
        runAll(
                () -> guideAssignments.releaseByDeparture(departureId, "Chuyến bị hoãn, cần phân công lại"),
                () -> vehicleAssignments.releaseByDeparture(departureId),
                () -> reservations.releaseByDeparture(departureId));
    }
    @Override public void onDepartureCompleted(String departureId) {
        runAll(
                () -> guideAssignments.releaseByDeparture(departureId, "Chuyến đã hoàn thành"),
                () -> vehicleAssignments.releaseByDeparture(departureId),
                () -> reservations.completeByDeparture(departureId));
    }
    private static void runAll(Runnable... actions) {
        RuntimeException failure = null;
        for (Runnable action : actions) {
            try { action.run(); }
            catch (RuntimeException ex) {
                if (failure == null) failure = new IllegalStateException("Không thể giải phóng toàn bộ tài nguyên của chuyến đi");
                failure.addSuppressed(ex);
            }
        }
        if (failure != null) throw failure;
    }
}
