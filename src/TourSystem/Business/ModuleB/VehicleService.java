package TourSystem.Business.ModuleB;

import TourSystem.Data.IRepository;
import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Domain.Enums.VehicleType;
import TourSystem.Domain.ModuleB.Vehicle;
import java.util.List;

public class VehicleService {
    private final IRepository<Vehicle> vehicleRepo;
    private final IAuthorizationService authorization;
    public VehicleService(IRepository<Vehicle> vehicleRepo, IAuthorizationService authorization) { this.vehicleRepo = vehicleRepo; this.authorization = java.util.Objects.requireNonNull(authorization); }
    public Vehicle addVehicle(Vehicle vehicle) { authorization.ensurePermission("VEHICLE_MANAGE"); vehicleRepo.Add(vehicle); return vehicle; }
    public void updateVehicle(String id, int passengerSeats, TourSystem.Domain.Enums.VehicleStatus status) {
        authorization.ensurePermission("VEHICLE_MANAGE");
        Vehicle vehicle = vehicleRepo.GetById(id); vehicle.update(passengerSeats, status); vehicleRepo.Update(vehicle);
    }
    public List<Vehicle> getVehiclesByType(VehicleType type) { return vehicleRepo.Find(v -> type == null || v.getVehicleType() == type); }
    public Vehicle getVehicle(String id) { return vehicleRepo.GetById(id); }
    public boolean isVehicleAvailable(String id) { return getVehicle(id).isOperational(); }
    public List<Vehicle> getOperationalVehicles() { return vehicleRepo.Find(Vehicle::isOperational); }
}
