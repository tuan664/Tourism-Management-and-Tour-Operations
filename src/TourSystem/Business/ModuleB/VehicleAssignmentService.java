package TourSystem.Business.ModuleB;

import TourSystem.Business.Contracts.IBookingQueryService;
import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Business.Contracts.IDepartureQueryService;
import TourSystem.Data.IRepository;
import TourSystem.Domain.ModuleB.*;
import TourSystem.Exceptions.InsufficientCapacityException;
import TourSystem.Exceptions.ScheduleConflictException;
import java.time.LocalDate;
import java.util.List;

public class VehicleAssignmentService {
    private final IRepository<VehicleAssignment> assignRepo;
    private final VehicleService vehicleService;
    private final IDepartureQueryService departureQuery;
    private final IBookingQueryService bookingQuery;
    private final IAuthorizationService authorization;
    public VehicleAssignmentService(IRepository<VehicleAssignment> assignRepo, VehicleService vehicleService,
                                    IDepartureQueryService departureQuery, IBookingQueryService bookingQuery, IAuthorizationService authorization) {
        this.assignRepo = assignRepo; this.vehicleService = vehicleService; this.departureQuery = departureQuery; this.bookingQuery = bookingQuery;
        this.authorization = java.util.Objects.requireNonNull(authorization);
    }
    public VehicleAssignment assignVehicle(String departureId, String vehicleId) {
        authorization.ensurePermission("VEHICLE_ASSIGN");
        TourDeparture departure = departureQuery.getDeparture(departureId);
        if (!departure.canBeUpdated()) throw new IllegalStateException("Không thể bố trí phương tiện sau khi chuyến đã READY hoặc kết thúc");
        Vehicle vehicle = vehicleService.getVehicle(vehicleId);
        if (!vehicle.isOperational()) throw new IllegalStateException("Phương tiện không ở trạng thái ACTIVE");
        if (hasVehicleScheduleConflict(vehicleId, departure.getStartDate(), departure.getEndDate(), null)) throw new ScheduleConflictException("Phương tiện bị trùng lịch");
        VehicleAssignment assignment = new VehicleAssignment(departureId, vehicleId, departure.getStartDate(), departure.getEndDate());
        assignRepo.Add(assignment); return assignment;
    }
    public void cancelVehicleAssignment(String assignmentId) {
        authorization.ensurePermission("VEHICLE_ASSIGN");
        VehicleAssignment assignment = assignRepo.GetById(assignmentId); assignment.cancel(); assignRepo.Update(assignment);
    }
    public boolean isVehicleAvailable(String vehicleId, LocalDate from, LocalDate to) {
        return vehicleService.isVehicleAvailable(vehicleId) && !hasVehicleScheduleConflict(vehicleId, from, to, null);
    }
    public boolean hasVehicleScheduleConflict(String vehicleId, LocalDate from, LocalDate to, String ignoredAssignmentId) {
        return !assignRepo.Find(a -> a.isActive() && a.getVehicleId().equals(vehicleId)
                && (ignoredAssignmentId == null || !a.getId().equals(ignoredAssignmentId)) && a.overlapsWith(from, to)).isEmpty();
    }
    public int getAssignedCapacity(String departureId) {
        return assignRepo.Find(a -> a.getDepartureId().equals(departureId) && a.isActive())
                .stream().map(a -> vehicleService.getVehicle(a.getVehicleId()))
                .filter(Vehicle::isOperational).mapToInt(Vehicle::getCapacity).sum();
    }
    public void validateVehicleCapacity(String departureId) {
        int travelers = bookingQuery.countBookedSeats(departureId);
        int capacity = getAssignedCapacity(departureId);
        if (capacity < travelers) throw new InsufficientCapacityException("Tổng sức chứa xe " + capacity + " nhỏ hơn số khách " + travelers);
    }
    public List<VehicleAssignment> getActiveAssignments(String departureId) {
        return assignRepo.Find(a -> a.getDepartureId().equals(departureId) && a.isActive());
    }
    public void releaseByDeparture(String departureId) {
        for (VehicleAssignment a : getActiveAssignments(departureId)) { a.cancel(); assignRepo.Update(a); }
    }
}
