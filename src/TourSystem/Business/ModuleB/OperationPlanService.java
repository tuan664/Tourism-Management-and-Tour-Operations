package TourSystem.Business.ModuleB;

import TourSystem.Business.Contracts.IBookingQueryService;
import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Domain.ModuleA.BookingPassenger;
import TourSystem.Business.Contracts.IDepartureQueryService;
import TourSystem.Data.IRepository;
import TourSystem.Domain.Enums.RequirementType;
import TourSystem.Domain.ModuleB.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class OperationPlanService {
    private final IRepository<OperationPlan> planRepo;
    private final IBookingQueryService bookingQuery;
    private final IDepartureQueryService departureQuery;
    private final int guidePerPassengers;
    private final int estimatedVehicleSeats;
    private final IAuthorizationService authorization;

    public OperationPlanService(IRepository<OperationPlan> planRepo, IBookingQueryService bookingQuery,
                                IDepartureQueryService departureQuery, int guidePerPassengers, int estimatedVehicleSeats,
                                IAuthorizationService authorization) {
        if (guidePerPassengers <= 0 || estimatedVehicleSeats <= 0) throw new IllegalArgumentException("Định mức nhân sự/phương tiện phải lớn hơn 0");
        this.planRepo = planRepo; this.bookingQuery = bookingQuery; this.departureQuery = departureQuery;
        this.guidePerPassengers = guidePerPassengers; this.estimatedVehicleSeats = estimatedVehicleSeats;
        this.authorization = java.util.Objects.requireNonNull(authorization);
    }
    public List<TourSystem.Domain.ModuleA.Booking> getConfirmedBookings(String departureId) {
        return List.copyOf(bookingQuery.getConfirmedBookings(departureId));
    }
    public List<BookingPassenger> buildTravelerManifest(String departureId) {
        return List.copyOf(bookingQuery.getPassengerList(departureId));
    }
    public int calculateGuideRequirement(String departureId) {
        int passengers = buildTravelerManifest(departureId).size();
        return passengers == 0 ? 0 : (passengers + guidePerPassengers - 1) / guidePerPassengers;
    }
    public int calculateVehicleRequirement(String departureId) {
        int passengers = buildTravelerManifest(departureId).size();
        return passengers == 0 ? 0 : (passengers + estimatedVehicleSeats - 1) / estimatedVehicleSeats;
    }
    public List<ResourceRequirement> calculateServiceRequirements(String departureId) {
        departureQuery.getDeparture(departureId);
        int passengers = buildTravelerManifest(departureId).size();
        List<ResourceRequirement> result = new ArrayList<>();
        if (passengers > 0) {
            result.add(new ResourceRequirement(RequirementType.GUIDE, Math.max(1, calculateGuideRequirement(departureId)), "Định mức " + guidePerPassengers + " khách/hướng dẫn viên", BigDecimal.ZERO, true));
            result.add(new ResourceRequirement(RequirementType.VEHICLE, Math.max(1, calculateVehicleRequirement(departureId)), "Tổng sức chứa xe phải đạt ít nhất " + passengers + " chỗ", BigDecimal.ZERO, true));
        }
        return result;
    }
    public ResourceRequirement calculateLodgingRequirement(String departureId, int guestsPerRoom,
                                                            BigDecimal estimatedTotalCost, boolean mandatory) {
        if (guestsPerRoom <= 0) throw new IllegalArgumentException("Số khách mỗi phòng phải lớn hơn 0");
        TourDeparture departure = departureQuery.getDeparture(departureId);
        int guests = buildTravelerManifest(departureId).size();
        if (guests == 0) throw new IllegalStateException("Chưa có hành khách để tính nhu cầu lưu trú");
        long nights = departure.getEndDate().toEpochDay() - departure.getStartDate().toEpochDay();
        if (nights <= 0) throw new IllegalStateException("Chuyến đi trong ngày không phát sinh nhu cầu lưu trú qua đêm");
        int rooms = (guests + guestsPerRoom - 1) / guestsPerRoom;
        return new ResourceRequirement(RequirementType.LODGING, rooms,
                rooms + " phòng x " + nights + " đêm; " + guestsPerRoom + " khách/phòng", estimatedTotalCost, mandatory);
    }
    public ResourceRequirement calculateMealRequirement(String departureId, int mealsPerPassengerPerDay,
                                                         BigDecimal estimatedTotalCost, boolean mandatory) {
        if (mealsPerPassengerPerDay <= 0) throw new IllegalArgumentException("Số bữa/ngày phải lớn hơn 0");
        TourDeparture departure = departureQuery.getDeparture(departureId);
        int guests = buildTravelerManifest(departureId).size();
        if (guests == 0) throw new IllegalStateException("Chưa có hành khách để tính nhu cầu ăn uống");
        long days = departure.getEndDate().toEpochDay() - departure.getStartDate().toEpochDay() + 1;
        int meals = Math.toIntExact((long) guests * mealsPerPassengerPerDay * days);
        return new ResourceRequirement(RequirementType.MEAL, meals,
                guests + " khách x " + mealsPerPassengerPerDay + " bữa/ngày x " + days + " ngày", estimatedTotalCost, mandatory);
    }
    public OperationPlan createOperationPlan(String departureId) {
        authorization.ensurePermission("PLAN_MANAGE");
        if (!planRepo.Find(p -> p.getDepartureId().equals(departureId)).isEmpty()) throw new IllegalStateException("Chuyến khởi hành đã có kế hoạch điều hành");
        int travelers = buildTravelerManifest(departureId).size();
        OperationPlan plan = new OperationPlan(departureId, travelers);
        for (ResourceRequirement requirement : calculateServiceRequirements(departureId)) plan.addRequirement(requirement);
        planRepo.Add(plan); return plan;
    }
    public OperationPlan getPlan(String planId) { return planRepo.GetById(planId); }
    public void addRequirement(String planId, ResourceRequirement requirement) {
        authorization.ensurePermission("PLAN_MANAGE");
        OperationPlan plan = getPlan(planId); plan.addRequirement(requirement); planRepo.Update(plan);
    }
    public void updateOperationPlan(String planId) {
        authorization.ensurePermission("PLAN_MANAGE");
        OperationPlan plan = getPlan(planId);
        int updatedTravelerCount = buildTravelerManifest(plan.getDepartureId()).size();
        if (plan.getStatus() != TourSystem.Domain.Enums.PlanStatus.DRAFT)
            throw new IllegalStateException("Kế hoạch FINAL không được chỉnh sửa");
        boolean hasManualRequirements = plan.getRequirements().stream()
                .anyMatch(r -> r.getType() != RequirementType.GUIDE && r.getType() != RequirementType.VEHICLE);
        if (updatedTravelerCount != plan.getTotalTravelers() && hasManualRequirements)
            throw new IllegalStateException("Số khách đã thay đổi; cần tính lại và truyền các nhu cầu dịch vụ mới trước khi cập nhật kế hoạch");
        updateOperationPlan(planId, plan.getRequirements().stream()
                .filter(r -> r.getType() != RequirementType.GUIDE && r.getType() != RequirementType.VEHICLE).toList());
    }

    /**
     * Updates the traveler count and generated guide/vehicle requirements.
     * The caller must supply recalculated non-generated requirements (for example
     * meals and lodging) whenever the traveler count changes.
     */
    public void updateOperationPlan(String planId, List<ResourceRequirement> refreshedManualRequirements) {
        authorization.ensurePermission("PLAN_MANAGE");
        if (refreshedManualRequirements == null || refreshedManualRequirements.stream().anyMatch(r ->
                r == null || !r.validate() || r.getType() == RequirementType.GUIDE || r.getType() == RequirementType.VEHICLE))
            throw new IllegalArgumentException("Danh sách nhu cầu dịch vụ cập nhật không hợp lệ; GUIDE/VEHICLE được hệ thống tự tính");
        OperationPlan plan = getPlan(planId);
        if (plan.getStatus() != TourSystem.Domain.Enums.PlanStatus.DRAFT)
            throw new IllegalStateException("Kế hoạch FINAL không được chỉnh sửa");
        int updatedTravelerCount = buildTravelerManifest(plan.getDepartureId()).size();
        List<ResourceRequirement> refreshed = new ArrayList<>(calculateServiceRequirements(plan.getDepartureId()));
        refreshed.addAll(refreshedManualRequirements);
        plan.updateTravelerCount(updatedTravelerCount);
        plan.replaceRequirements(refreshed);
        planRepo.Update(plan);
    }
    public void finalizeOperationPlan(String planId) {
        authorization.ensurePermission("PLAN_MANAGE");
        OperationPlan plan = getPlan(planId); plan.finalizePlan(); planRepo.Update(plan);
    }
    public OperationPlan getPlanByDeparture(String departureId) {
        return planRepo.Find(p -> p.getDepartureId().equals(departureId)).stream().findFirst().orElse(null);
    }
}
