package TourSystem.Business.ModuleB;

import TourSystem.Business.Contracts.IDepartureQueryService;
import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Data.IRepository;
import TourSystem.Domain.Enums.DepartureStatus;
import TourSystem.Domain.ModuleB.TourDeparture;
import java.time.LocalDate;

public class DepartureWorkflowService {
    private final IRepository<TourDeparture> departureRepo;
    private final DepartureEventPublisher publisher;
    private final ReadinessService readiness;
    private final IncidentService incidentService;
    private final IAuthorizationService authorization;
    public DepartureWorkflowService(IRepository<TourDeparture> departureRepo, DepartureEventPublisher publisher,
                                    ReadinessService readiness, IncidentService incidentService, IAuthorizationService authorization) {
        this.departureRepo = departureRepo; this.publisher = publisher; this.readiness = readiness; this.incidentService = incidentService;
        this.authorization = java.util.Objects.requireNonNull(authorization);
    }
    public void changeDepartureStatus(String departureId, DepartureStatus target, String reason) {
        authorization.ensurePermission("DEPARTURE_MANAGE");
        TourDeparture departure = departureRepo.GetById(departureId);
        if (target == DepartureStatus.READY || target == DepartureStatus.IN_PROGRESS || target == DepartureStatus.COMPLETED || target == DepartureStatus.POSTPONED) {
            throw new IllegalArgumentException("Dùng đúng nghiệp vụ markReady, startDeparture hoặc completeDeparture");
        }
        departure.transitionTo(target);
        departureRepo.Update(departure);
        if (target == DepartureStatus.CANCELLED) publisher.notifyCancelled(departureId, reason == null ? "" : reason);
    }
    public void postponeDeparture(String departureId, LocalDate newStart, LocalDate newEnd, String reason) {
        authorization.ensurePermission("DEPARTURE_MANAGE");
        if (newStart == null || newEnd == null || newStart.isBefore(LocalDate.now()) || newEnd.isBefore(newStart))
            throw new IllegalArgumentException("Ngày hoãn mới phải hợp lệ và không nằm trong quá khứ");
        TourDeparture departure = departureRepo.GetById(departureId);
        departure.transitionTo(DepartureStatus.POSTPONED);
        departure.updateSchedule(newStart, newEnd, departure.getCapacity());
        departureRepo.Update(departure);
        publisher.notifyPostponed(departureId, newStart, newEnd);
        departure.transitionTo(DepartureStatus.SCHEDULED);
        departureRepo.Update(departure);
    }
    public void reschedulePostponedDeparture(String departureId) {
        authorization.ensurePermission("DEPARTURE_MANAGE");
        TourDeparture departure = departureRepo.GetById(departureId);
        if (departure.getStatus() != DepartureStatus.POSTPONED) throw new IllegalStateException("Chuyến đi không ở trạng thái POSTPONED");
        departure.transitionTo(DepartureStatus.SCHEDULED);
        departureRepo.Update(departure);
    }
    public ReadinessResult checkReadiness(String departureId) {
        authorization.ensurePermission("DEPARTURE_MANAGE");
        return readiness.checkReadiness(departureId);
    }
    public void markDepartureReady(String departureId) {
        authorization.ensurePermission("DEPARTURE_MANAGE");
        readiness.markDepartureReady(departureId); departureRepo.Update(departureRepo.GetById(departureId));
    }
    public void startDeparture(String departureId) {
        authorization.ensurePermission("DEPARTURE_MANAGE");
        TourDeparture departure = departureRepo.GetById(departureId);
        if (departure.getStatus() != DepartureStatus.READY) throw new IllegalStateException("Chuyến đi chỉ được bắt đầu khi READY");
        if (LocalDate.now().isBefore(departure.getStartDate())) throw new IllegalStateException("Chưa đến ngày khởi hành");
        departure.transitionTo(DepartureStatus.IN_PROGRESS); departureRepo.Update(departure);
    }
    public void completeDeparture(String departureId) {
        authorization.ensurePermission("INCIDENT_MANAGE");
        TourDeparture departure = departureRepo.GetById(departureId);
        if (departure.getStatus() != DepartureStatus.IN_PROGRESS) throw new IllegalStateException("Chỉ chuyến IN_PROGRESS mới được hoàn thành");
        if (incidentService.hasUnresolvedCriticalIncident(departureId)) throw new IllegalStateException("Còn sự cố CRITICAL chưa xử lý hoặc bàn giao");
        departure.transitionTo(DepartureStatus.COMPLETED); departureRepo.Update(departure);
        publisher.notifyCompleted(departureId);
    }
    public void retryDepartureSideEffects(String departureId, String cancellationReason) {
        authorization.ensurePermission("DEPARTURE_MANAGE");
        TourDeparture departure = departureRepo.GetById(departureId);
        switch (departure.getStatus()) {
            case CANCELLED -> publisher.notifyCancelled(departureId, cancellationReason == null ? "" : cancellationReason);
            case POSTPONED -> {
                publisher.notifyPostponed(departureId, departure.getStartDate(), departure.getEndDate());
                departure.transitionTo(DepartureStatus.SCHEDULED);
                departureRepo.Update(departure);
            }
            case COMPLETED -> publisher.notifyCompleted(departureId);
            default -> throw new IllegalStateException("Chuyến không có sự kiện cần xử lý lại: " + departure.getStatus());
        }
    }
}
