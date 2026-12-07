package TourSystem.Business.ModuleB;

import TourSystem.Business.Contracts.IDepartureQueryService;
import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Data.IRepository;
import TourSystem.Domain.Enums.AssignmentStatus;
import TourSystem.Domain.ModuleB.*;
import TourSystem.Exceptions.ScheduleConflictException;
import java.time.LocalDate;
import java.util.List;

public class GuideAssignmentService {
    private final IRepository<GuideAssignment> assignRepo;
    private final GuideService guideService;
    private final IDepartureQueryService departureQuery;
    private final IAuthorizationService authorization;
    public GuideAssignmentService(IRepository<GuideAssignment> assignRepo, GuideService guideService, IDepartureQueryService departureQuery, IAuthorizationService authorization) {
        this.assignRepo = assignRepo; this.guideService = guideService; this.departureQuery = departureQuery; this.authorization = java.util.Objects.requireNonNull(authorization);
    }
    public GuideAssignment assignGuide(String departureId, String guideId) { return assignGuide(departureId, guideId, null); }
    public GuideAssignment assignGuide(String departureId, String guideId, String requiredSpecialty) {
        authorization.ensurePermission("GUIDE_ASSIGN");
        TourDeparture departure = departureQuery.getDeparture(departureId);
        if (!departure.canBeUpdated()) throw new IllegalStateException("Không thể phân công hướng dẫn viên sau khi chuyến đã READY hoặc kết thúc");
        TourGuide guide = guideService.getGuide(guideId);
        if (!guide.isAvailableForAssignment()) throw new IllegalStateException("Hướng dẫn viên không ở trạng thái ACTIVE");
        if (requiredSpecialty != null && !requiredSpecialty.isBlank() && !guide.hasSpecialty(requiredSpecialty))
            throw new IllegalStateException("Hướng dẫn viên không có chuyên môn yêu cầu: " + requiredSpecialty);
        if (hasGuideScheduleConflict(guideId, departure.getStartDate(), departure.getEndDate(), null)) {
            throw new ScheduleConflictException("Hướng dẫn viên đã có lịch phân công trùng");
        }
        GuideAssignment assignment = new GuideAssignment(departureId, guideId, departure.getStartDate(), departure.getEndDate());
        assignRepo.Add(assignment); return assignment;
    }
    public GuideAssignment replaceGuide(String assignmentId, String newGuideId, String reason) {
        authorization.ensurePermission("GUIDE_ASSIGN");
        GuideAssignment old = assignRepo.GetById(assignmentId);
        if (!old.isActive()) throw new IllegalStateException("Chỉ phân công ACTIVE mới được thay thế");
        TourDeparture departure = departureQuery.getDeparture(old.getDepartureId());
        if (!departure.canBeUpdated())
            throw new IllegalStateException("Không thể thay thế hướng dẫn viên sau khi chuyến đã READY hoặc kết thúc");
        TourGuide guide = guideService.getGuide(newGuideId);
        if (!guide.isAvailableForAssignment()) throw new IllegalStateException("Hướng dẫn viên thay thế không ACTIVE");
        if (hasGuideScheduleConflict(newGuideId, old.getStartDate(), old.getEndDate(), null)) throw new ScheduleConflictException("Hướng dẫn viên thay thế bị trùng lịch");
        GuideAssignment replacement = new GuideAssignment(old.getDepartureId(), newGuideId, old.getStartDate(), old.getEndDate());
        assignRepo.Add(replacement);
        try {
            old.markReplaced(replacement.getId(), reason);
            assignRepo.Update(old);
        } catch (RuntimeException ex) {
            replacement.cancel("Hủy tự động vì không hoàn tất được thao tác thay thế");
            assignRepo.Update(replacement);
            throw ex;
        }
        return replacement;
    }
    public void cancelGuideAssignment(String assignmentId, String reason) {
        authorization.ensurePermission("GUIDE_ASSIGN");
        GuideAssignment assignment = assignRepo.GetById(assignmentId); assignment.cancel(reason); assignRepo.Update(assignment);
    }
    public boolean hasGuideScheduleConflict(String guideId, LocalDate from, LocalDate to, String ignoredAssignmentId) {
        return !assignRepo.Find(a -> a.isActive() && a.getGuideId().equals(guideId)
                && (ignoredAssignmentId == null || !a.getId().equals(ignoredAssignmentId)) && a.overlapsWith(from, to)).isEmpty();
    }
    public List<GuideAssignment> getGuideSchedule(String guideId) {
        return assignRepo.Find(a -> a.getGuideId().equals(guideId) && a.getStatus() != AssignmentStatus.CANCELLED);
    }
    public List<GuideAssignment> getActiveAssignments(String departureId) {
        return assignRepo.Find(a -> a.getDepartureId().equals(departureId) && a.isActive());
    }
    public int countAvailableGuides(String departureId) {
        return (int) getActiveAssignments(departureId).stream()
                .filter(a -> guideService.getGuide(a.getGuideId()).isAvailableForAssignment()).count();
    }
    public void releaseByDeparture(String departureId, String reason) {
        for (GuideAssignment a : getActiveAssignments(departureId)) { a.cancel(reason); assignRepo.Update(a); }
    }
}
