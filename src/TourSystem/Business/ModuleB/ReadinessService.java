package TourSystem.Business.ModuleB;

import TourSystem.Business.Contracts.IBookingQueryService;
import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Business.Contracts.IDepartureQueryService;
import TourSystem.Domain.Enums.PlanStatus;
import TourSystem.Domain.Enums.RequirementType;
import TourSystem.Domain.Enums.ReservationStatus;
import TourSystem.Domain.ModuleB.*;
import TourSystem.Data.IRepository;
import java.util.ArrayList;
import java.util.List;

public class ReadinessService {
    private final IDepartureQueryService departureQuery;
    private final IBookingQueryService bookingQuery;
    private final IRepository<OperationPlan> planRepo;
    private final GuideAssignmentService guideAssignments;
    private final VehicleAssignmentService vehicleAssignments;
    private final ServiceReservationService reservationService;
    private final IAuthorizationService authorization;
    public ReadinessService(IDepartureQueryService departureQuery, IBookingQueryService bookingQuery,
                            IRepository<OperationPlan> planRepo, GuideAssignmentService guideAssignments,
                            VehicleAssignmentService vehicleAssignments, ServiceReservationService reservationService,
                            IAuthorizationService authorization) {
        this.departureQuery = departureQuery; this.bookingQuery = bookingQuery; this.planRepo = planRepo;
        this.guideAssignments = guideAssignments; this.vehicleAssignments = vehicleAssignments; this.reservationService = reservationService;
        this.authorization = java.util.Objects.requireNonNull(authorization);
    }
    public ReadinessResult checkReadiness(String departureId) {
        List<String> issues = new ArrayList<>();
        TourDeparture departure = departureQuery.getDeparture(departureId);
        int travelers = bookingQuery.getPassengerList(departureId).size();
        if (travelers < departure.getMinParticipants()) issues.add("Chưa đạt số khách tối thiểu " + departure.getMinParticipants());
        OperationPlan plan = planRepo.Find(p -> p.getDepartureId().equals(departureId)).stream().findFirst().orElse(null);
        if (plan == null) issues.add("Chưa có kế hoạch điều hành");
        else {
            if (plan.getStatus() != PlanStatus.FINAL) issues.add("Kế hoạch điều hành chưa FINAL");
            int confirmedTravelers = travelers;
            if (plan.getTotalTravelers() != confirmedTravelers) issues.add("Danh sách khách đã thay đổi; cần cập nhật lại kế hoạch điều hành");
            int requiredGuides = plan.getRequirements().stream().filter(r -> r.getType() == RequirementType.GUIDE && r.isMandatory()).mapToInt(ResourceRequirement::getQuantity).sum();
            int assignedGuides = guideAssignments.countAvailableGuides(departureId);
            if (assignedGuides < requiredGuides) issues.add("Thiếu hướng dẫn viên: cần " + requiredGuides + ", hiện có " + assignedGuides);
        }
        int capacity = vehicleAssignments.getAssignedCapacity(departureId);
        if (capacity < travelers) issues.add("Tổng sức chứa xe " + capacity + " nhỏ hơn số khách " + travelers);
        if (plan != null) {
            for (ResourceRequirement requirement : plan.getRequirements()) {
                if (!requirement.isMandatory() || requirement.getType() == RequirementType.GUIDE || requirement.getType() == RequirementType.VEHICLE) continue;
                int confirmedQuantity = reservationService.getReservations(departureId).stream()
                        .filter(r -> r.getRequirementId().equals(requirement.getId()) && r.getStatus() == ReservationStatus.CONFIRMED)
                        .filter(r -> reservationService.matchesRequirementType(r, requirement.getType()))
                        .filter(r -> !r.getUsageFrom().isAfter(departure.getStartDate())
                                && !r.getUsageTo().isBefore(departure.getEndDate()))
                        .mapToInt(ServiceReservation::getQuantity).sum();
                if (confirmedQuantity < requirement.getQuantity()) issues.add("Dịch vụ bắt buộc chưa đủ số lượng: " + requirement.getDescription());
            }
        }
        return new ReadinessResult(issues);
    }
    void markDepartureReady(String departureId) {
        authorization.ensurePermission("DEPARTURE_MANAGE");
        ReadinessResult result = checkReadiness(departureId);
        if (!result.isReady()) throw new IllegalStateException(result.summary());
        departureQuery.getDeparture(departureId).transitionTo(TourSystem.Domain.Enums.DepartureStatus.READY);
    }
}
