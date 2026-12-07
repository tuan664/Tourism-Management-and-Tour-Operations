package TourSystem.Business.ModuleB;

import TourSystem.Business.Contracts.IServiceCostQueryService;
import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Data.IRepository;
import TourSystem.Domain.Enums.CostType;
import TourSystem.Domain.ModuleB.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ServiceReservationService implements IServiceCostQueryService {
    private final IRepository<ServiceReservation> reservationRepo;
    private final ServiceCatalogService catalog;
    private final IAuthorizationService authorization;
    public ServiceReservationService(IRepository<ServiceReservation> reservationRepo, ServiceCatalogService catalog, IAuthorizationService authorization) {
        this.reservationRepo = reservationRepo; this.catalog = catalog; this.authorization = java.util.Objects.requireNonNull(authorization);
    }
    public ServiceReservation createServiceReservation(String departureId, String serviceId, String requirementId,
                                                       int quantity, LocalDate from, LocalDate to) {
        authorization.ensurePermission("SERVICE_RESERVE");
        if (from == null || to == null || to.isBefore(from)) throw new IllegalArgumentException("Khoảng thời gian sử dụng dịch vụ không hợp lệ");
        TravelService service = catalog.getReservableService(serviceId);
        if (service instanceof LodgingService && from.equals(to))
            throw new IllegalArgumentException("Dịch vụ lưu trú phải có ít nhất một đêm; chuyến đi trong ngày không đặt lưu trú qua đêm");
        int units = pricingUnits(service, from, to);
        if (!service.validateRequest(quantity, units)) throw new IllegalArgumentException("Yêu cầu sử dụng dịch vụ không hợp lệ");
        ServiceReservation reservation = new ServiceReservation(departureId, serviceId, requirementId, quantity, from, to);
        reservationRepo.Add(reservation); return reservation;
    }
    public void confirmServiceReservation(String id) {
        authorization.ensurePermission("SERVICE_RESERVE");
        ServiceReservation reservation = reservationRepo.GetById(id);
        TravelService service = catalog.getReservableService(reservation.getServiceId());
        reservation.confirm(service);
        int units = pricingUnits(service, reservation.getUsageFrom(), reservation.getUsageTo());
        BigDecimal estimate = service.calculateCost(reservation.getQuantity(), units);
        if (reservation.getCostEntries().stream().noneMatch(e -> e.getType() == CostType.ESTIMATED)) {
            reservation.addCost(new ServiceCostEntry(reservation.getId(), CostType.ESTIMATED, estimate, "Chi phí dự kiến theo giá tại thời điểm xác nhận"));
        }
        reservationRepo.Update(reservation);
    }
    public void cancelServiceReservation(String id) { authorization.ensurePermission("SERVICE_RESERVE"); ServiceReservation r = reservationRepo.GetById(id); r.cancel(); reservationRepo.Update(r); }
    public void completeServiceReservation(String id) { authorization.ensurePermission("SERVICE_RESERVE"); ServiceReservation r = reservationRepo.GetById(id); r.complete(); reservationRepo.Update(r); }
    public void updateReservationStatus(String id, TourSystem.Domain.Enums.ReservationStatus status) {
        if (status == null) throw new IllegalArgumentException("Trạng thái đặt dịch vụ không được null");
        ServiceReservation r = reservationRepo.GetById(id);
        switch (status) {
            case CONFIRMED -> confirmServiceReservation(id);
            case CANCELLED -> cancelServiceReservation(id);
            case COMPLETED -> completeServiceReservation(id);
            case REQUESTED -> throw new IllegalArgumentException("Không thể chuyển ngược về REQUESTED");
        }
    }
    public void recordServiceCost(String reservationId, CostType type, BigDecimal amount, String note) {
        authorization.ensurePermission("SERVICE_RESERVE");
        ServiceReservation r = reservationRepo.GetById(reservationId);
        r.addCost(new ServiceCostEntry(reservationId, type, amount, note)); reservationRepo.Update(r);
    }
    public BigDecimal calculateServiceCost(String departureId) {
        return reservationRepo.Find(r -> r.getDepartureId().equals(departureId))
                .stream().map(ServiceReservation::getTotalCost).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    @Override public List<ServiceCostEntry> getCostEntries(String departureId) {
        List<ServiceCostEntry> result = new ArrayList<>();
        for (ServiceReservation r : reservationRepo.Find(x -> x.getDepartureId().equals(departureId))) result.addAll(r.getCostEntries());
        return List.copyOf(result);
    }
    public List<ServiceReservation> getReservations(String departureId) {
        return reservationRepo.Find(r -> r.getDepartureId().equals(departureId));
    }
    public boolean matchesRequirementType(ServiceReservation reservation, TourSystem.Domain.Enums.RequirementType requirementType) {
        if (reservation == null || requirementType == null) return false;
        TravelService service = catalog.getService(reservation.getServiceId());
        return switch (requirementType) {
            case LODGING -> service instanceof LodgingService;
            case MEAL -> service instanceof MealService;
            case VEHICLE -> service instanceof TransportService;
            case GUIDE -> false;
            case OTHER -> true;
        };
    }
    public void releaseByDeparture(String departureId) {
        for (ServiceReservation r : getReservations(departureId)) {
            if (r.getStatus() == TourSystem.Domain.Enums.ReservationStatus.REQUESTED || r.getStatus() == TourSystem.Domain.Enums.ReservationStatus.CONFIRMED) {
                r.cancel(); reservationRepo.Update(r);
            }
        }
    }
    public void completeByDeparture(String departureId) {
        for (ServiceReservation r : getReservations(departureId)) {
            if (r.getStatus() == TourSystem.Domain.Enums.ReservationStatus.CONFIRMED) { r.complete(); reservationRepo.Update(r); }
        }
    }
    private static int pricingUnits(TravelService service, LocalDate from, LocalDate to) {
        long inclusiveDays = to.toEpochDay() - from.toEpochDay() + 1;
        if (service instanceof LodgingService) return Math.toIntExact(inclusiveDays - 1);
        if (service instanceof MealService) return 1;
        return Math.toIntExact(inclusiveDays);
    }

}
