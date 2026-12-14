package TourSystem.Business.ModuleB;

import TourSystem.Data.IRepository;
import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Domain.Enums.DepartureStatus;
import TourSystem.Domain.ModuleB.TourDeparture;
import TourSystem.Domain.ModuleB.TourProgressLog;
import java.util.List;

public class TourProgressService {
    private final IRepository<TourProgressLog> logRepo;
    private final IRepository<TourDeparture> departureRepo;
    private final GuideAssignmentService assignmentService;
    private final IAuthorizationService authorization;
    public TourProgressService(IRepository<TourProgressLog> logRepo, IRepository<TourDeparture> departureRepo,
                               GuideAssignmentService assignmentService, IAuthorizationService authorization) {
        this.logRepo = logRepo; this.departureRepo = departureRepo; this.assignmentService = assignmentService;
        this.authorization = java.util.Objects.requireNonNull(authorization);
    }
    public TourProgressLog updateTourProgress(String departureId, String guideId, String note) {
        authorization.ensurePermission("TOUR_PROGRESS_UPDATE");
        if (!authorization.isCurrentPerson(guideId)) throw new TourSystem.Exceptions.AuthorizationException("Chỉ hướng dẫn viên đang đăng nhập mới được cập nhật tiến độ");
        TourDeparture departure = departureRepo.GetById(departureId);
        if (departure.getStatus() != DepartureStatus.IN_PROGRESS) throw new IllegalStateException("Chỉ cập nhật tiến độ khi chuyến đang IN_PROGRESS");
        boolean assigned = assignmentService.getActiveAssignments(departureId).stream().anyMatch(a -> a.getGuideId().equals(guideId));
        if (!assigned) throw new IllegalStateException("Hướng dẫn viên không được phân công cho chuyến này");
        TourProgressLog log = new TourProgressLog(departureId, guideId, note, departure.getStatus());
        logRepo.Add(log); departure.addProgressLog(log); departureRepo.Update(departure); return log;
    }
    public List<TourProgressLog> getProgressLogs(String departureId) {
        authorization.ensurePermission("TOUR_PROGRESS_UPDATE");
        return logRepo.Find(l -> l.getDepartureId().equals(departureId)
                && authorization.isCurrentPerson(l.getGuideId()));
    }
}
