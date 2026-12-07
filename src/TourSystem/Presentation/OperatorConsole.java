package TourSystem.Presentation;

import TourSystem.Business.ModuleB.*;
import TourSystem.Domain.Enums.*;
import TourSystem.Domain.ModuleB.*;
import TourSystem.Domain.ModuleA.BookingPassenger;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class OperatorConsole {
    private final IDepartureService departureService;
    private final OperationPlanService operationPlanService;
    private final GuideService guideService;
    private final GuideAssignmentService guideAssignmentService;
    private final VehicleService vehicleService;
    private final VehicleAssignmentService vehicleAssignmentService;
    private final PartnerService partnerService;
    private final ServiceCatalogService catalogService;
    private final ServiceReservationService reservationService;
    private final IncidentService incidentService;
    private final DepartureWorkflowService workflowService;

    public OperatorConsole(IDepartureService departureService, OperationPlanService operationPlanService,
                           GuideService guideService, GuideAssignmentService guideAssignmentService,
                           VehicleService vehicleService, VehicleAssignmentService vehicleAssignmentService,
                           PartnerService partnerService, ServiceCatalogService catalogService,
                           ServiceReservationService reservationService, IncidentService incidentService,
                           DepartureWorkflowService workflowService) {
        this.departureService = departureService;
        this.operationPlanService = operationPlanService;
        this.guideService = guideService;
        this.guideAssignmentService = guideAssignmentService;
        this.vehicleService = vehicleService;
        this.vehicleAssignmentService = vehicleAssignmentService;
        this.partnerService = partnerService;
        this.catalogService = catalogService;
        this.reservationService = reservationService;
        this.incidentService = incidentService;
        this.workflowService = workflowService;
    }

    public void showMenu() {
        System.out.println("=== ĐIỀU HÀNH TOUR ===");
        System.out.println("1. Quản lý lịch khởi hành và số chỗ");
        System.out.println("2. Lập danh sách khách và kế hoạch điều hành");
        System.out.println("3. Quản lý, phân công hướng dẫn viên");
        System.out.println("4. Quản lý, bố trí phương tiện");
        System.out.println("5. Quản lý đối tác, dịch vụ và chi phí");
        System.out.println("6. Kiểm tra sẵn sàng, thay đổi trạng thái chuyến");
        System.out.println("7. Tiếp nhận và xử lý sự cố");
    }

    public TourDeparture createDeparture(TourDeparture departure) { return departureService.createDeparture(departure); }
    public void updateDeparture(String id, LocalDate start, LocalDate end, int capacity) { departureService.updateDeparture(id, start, end, capacity); }
    public int getAvailableSeats(String departureId) { return departureService.getAvailableSeats(departureId); }
    public boolean checkDepartureConditions(String departureId) { return departureService.checkDepartureConditions(departureId); }

    public List<BookingPassenger> getTravelerManifest(String departureId) { return operationPlanService.buildTravelerManifest(departureId); }
    public OperationPlan createOperationPlan(String departureId) { return operationPlanService.createOperationPlan(departureId); }
    public void updateOperationPlan(String planId) { operationPlanService.updateOperationPlan(planId); }
    public void addPlanRequirement(String planId, ResourceRequirement requirement) { operationPlanService.addRequirement(planId, requirement); }
    public void finalizeOperationPlan(String planId) { operationPlanService.finalizeOperationPlan(planId); }
    public ResourceRequirement calculateLodgingRequirement(String departureId, int guestsPerRoom, BigDecimal estimatedCost, boolean mandatory) {
        return operationPlanService.calculateLodgingRequirement(departureId, guestsPerRoom, estimatedCost, mandatory);
    }
    public ResourceRequirement calculateMealRequirement(String departureId, int mealsPerPassengerPerDay, BigDecimal estimatedCost, boolean mandatory) {
        return operationPlanService.calculateMealRequirement(departureId, mealsPerPassengerPerDay, estimatedCost, mandatory);
    }

    public TourGuide addGuide(TourGuide guide) { return guideService.addGuide(guide); }
    public void updateGuideStatus(String guideId, GuideStatus status) { guideService.updateGuideStatus(guideId, status); }
    public void updateGuideQualifications(String guideId, List<String> languages, List<String> specialties) {
        guideService.updateQualifications(guideId, languages, specialties);
    }
    public List<TourGuide> searchGuides(String keyword) { return guideService.searchGuides(keyword); }
    public GuideAssignment assignGuide(String departureId, String guideId) { return guideAssignmentService.assignGuide(departureId, guideId); }
    public GuideAssignment assignGuide(String departureId, String guideId, String specialty) {
        return guideAssignmentService.assignGuide(departureId, guideId, specialty);
    }
    public GuideAssignment replaceGuide(String assignmentId, String newGuideId, String reason) {
        return guideAssignmentService.replaceGuide(assignmentId, newGuideId, reason);
    }
    public void cancelGuideAssignment(String assignmentId, String reason) { guideAssignmentService.cancelGuideAssignment(assignmentId, reason); }
    public List<GuideAssignment> getGuideSchedule(String guideId) { return guideAssignmentService.getGuideSchedule(guideId); }

    public Vehicle addVehicle(Vehicle vehicle) { return vehicleService.addVehicle(vehicle); }
    public void updateVehicle(String vehicleId, int seats, VehicleStatus status) { vehicleService.updateVehicle(vehicleId, seats, status); }
    public List<Vehicle> getVehiclesByType(VehicleType type) { return vehicleService.getVehiclesByType(type); }
    public VehicleAssignment assignVehicle(String departureId, String vehicleId) { return vehicleAssignmentService.assignVehicle(departureId, vehicleId); }
    public void cancelVehicleAssignment(String assignmentId) { vehicleAssignmentService.cancelVehicleAssignment(assignmentId); }
    public int getAssignedVehicleCapacity(String departureId) { return vehicleAssignmentService.getAssignedCapacity(departureId); }

    public Partner addPartner(Partner partner) { return partnerService.addPartner(partner); }
    public void updatePartner(String id, String name, String contact, String phone, String email) {
        partnerService.updatePartner(id, name, contact, phone, email);
    }
    public void deactivatePartner(String id) { partnerService.deactivatePartner(id); }
    public List<Partner> searchPartners(String keyword) { return partnerService.searchPartners(keyword); }
    public TravelService addService(ServiceDto dto) { return catalogService.addService(dto); }
    public void updateService(String id, String name, BigDecimal price, String description, boolean available) {
        catalogService.updateService(id, name, price, description, available);
    }
    public List<TravelService> searchServices(String keyword) { return catalogService.searchServices(keyword); }
    public ServiceReservation reserveService(String departureId, String serviceId, String requirementId,
                                             int quantity, LocalDate from, LocalDate to) {
        return reservationService.createServiceReservation(departureId, serviceId, requirementId, quantity, from, to);
    }
    public void confirmReservation(String reservationId) { reservationService.confirmServiceReservation(reservationId); }
    public void cancelReservation(String reservationId) { reservationService.cancelServiceReservation(reservationId); }
    public void recordServiceCost(String reservationId, CostType type, BigDecimal amount, String note) {
        reservationService.recordServiceCost(reservationId, type, amount, note);
    }
    public BigDecimal calculateServiceCost(String departureId) { return reservationService.calculateServiceCost(departureId); }

    public ReadinessResult checkReadiness(String departureId) { return workflowService.checkReadiness(departureId); }
    public void confirmReady(String departureId) { workflowService.markDepartureReady(departureId); }
    public void startDeparture(String departureId) { workflowService.startDeparture(departureId); }
    public void completeDeparture(String departureId) { workflowService.completeDeparture(departureId); }
    public void cancelDeparture(String departureId, String reason) {
        workflowService.changeDepartureStatus(departureId, DepartureStatus.CANCELLED, reason);
    }
    public void postponeDeparture(String departureId, LocalDate newStart, LocalDate newEnd, String reason) {
        workflowService.postponeDeparture(departureId, newStart, newEnd, reason);
    }
    public List<TourIncident> getIncidents(String departureId) { return incidentService.getIncidents(departureId); }
    public void updateIncidentStatus(String incidentId, IncidentStatus status) { incidentService.updateIncidentStatus(incidentId, status); }
}
