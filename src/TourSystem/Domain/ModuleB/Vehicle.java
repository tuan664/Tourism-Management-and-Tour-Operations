package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Enums.VehicleStatus;
import TourSystem.Domain.Enums.VehicleType;

public class Vehicle extends BaseEntity {
    private final String PlateNo;
    private final VehicleType Type;
    private int PassengerSeats;
    private VehicleStatus Status;

    public Vehicle(String plateNo, VehicleType type, int passengerSeats, VehicleStatus status) {
        super();
        if (plateNo == null || plateNo.isBlank()) throw new IllegalArgumentException("Biển số xe không được để trống");
        if (type == null || status == null) throw new IllegalArgumentException("Loại xe và trạng thái không được null");
        if (passengerSeats <= 0) throw new IllegalArgumentException("Số ghế phải lớn hơn 0");
        PlateNo = plateNo.trim(); Type = type; PassengerSeats = passengerSeats; Status = status;
    }
    public String getPlateNo() { return PlateNo; }
    public VehicleType getVehicleType() { return Type; }
    public int getPassengerSeats() { return PassengerSeats; }
    public VehicleStatus getStatus() { return Status; }
    public boolean isOperational() { return Status == VehicleStatus.ACTIVE; }
    public int getCapacity() { return PassengerSeats; }
    public void update(int passengerSeats, VehicleStatus status) {
        if (passengerSeats <= 0 || status == null) throw new IllegalArgumentException("Thông tin xe không hợp lệ");
        PassengerSeats = passengerSeats; Status = status; touch();
    }
}
