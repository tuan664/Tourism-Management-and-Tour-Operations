package TourSystem.Business.ModuleB;

import TourSystem.Data.IRepository;
import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Domain.Enums.IncidentSeverity;
import TourSystem.Domain.Enums.IncidentStatus;
import TourSystem.Domain.ModuleB.TourDeparture;
import TourSystem.Domain.ModuleB.TourIncident;
import java.util.List;

public class IncidentService {
    private final IRepository<TourIncident> incidentRepo;
    private final IRepository<TourDeparture> departureRepo;
    private final GuideAssignmentService assignmentService;
    private final IAuthorizationService authorization;
    public IncidentService(IRepository<TourIncident> incidentRepo, IRepository<TourDeparture> departureRepo,
                           GuideAssignmentService assignmentService, IAuthorizationService authorization) {
        this.incidentRepo = incidentRepo; this.departureRepo = departureRepo; this.assignmentService = assignmentService;
        this.authorization = java.util.Objects.requireNonNull(authorization);
    }
    public TourIncident reportIncident(String departureId, String guideId, String description, IncidentSeverity severity) {
        authorization.ensurePermission("INCIDENT_REPORT");
        if (!authorization.isCurrentPerson(guideId)) throw new TourSystem.Exceptions.AuthorizationException("Chỉ hướng dẫn viên đang đăng nhập mới được báo cáo sự cố");
        TourDeparture departure = departureRepo.GetById(departureId);
        if (departure.getStatus() != TourSystem.Domain.Enums.DepartureStatus.IN_PROGRESS) throw new IllegalStateException("Chỉ báo cáo sự cố khi chuyến đang IN_PROGRESS");
        boolean assigned = assignmentService.getActiveAssignments(departureId).stream().anyMatch(a -> a.getGuideId().equals(guideId));
        if (!assigned) throw new IllegalStateException("Chỉ hướng dẫn viên đang được phân công mới được báo cáo sự cố");
        TourIncident incident = new TourIncident(departureId, guideId, description, severity);
        incidentRepo.Add(incident);
        departure.addIncident(incident); departureRepo.Update(departure);
        return incident;
    }
    public void updateIncidentStatus(String id, IncidentStatus status) { authorization.ensurePermission("INCIDENT_MANAGE"); TourIncident incident = incidentRepo.GetById(id); incident.updateStatus(status); incidentRepo.Update(incident); }
    public boolean hasUnresolvedCriticalIncident(String departureId) {
        return !incidentRepo.Find(i -> i.getDepartureId().equals(departureId) && i.isCritical() && !i.isResolvedOrHandedOver()).isEmpty();
    }
    public List<TourIncident> getIncidents(String departureId) {
        authorization.ensurePermission("INCIDENT_MANAGE");
        return incidentRepo.Find(i -> i.getDepartureId().equals(departureId));
    }
    public List<TourIncident> getMyIncidents(String guideId) {
        authorization.ensurePermission("INCIDENT_REPORT");
        if (!authorization.isCurrentPerson(guideId))
            throw new TourSystem.Exceptions.AuthorizationException("Chá»‰ cÃ³ thá»ƒ xem cÃ¡c sá»± cá»‘ do chÃ­nh mÃ¬nh bÃ¡o cÃ¡o");
        return incidentRepo.Find(i -> i.getReportedByGuideId().equals(guideId));
    }
}
