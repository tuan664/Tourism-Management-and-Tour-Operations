package TourSystem.Business.ModuleB;

import TourSystem.Business.Contracts.IBookingQueryService;
import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Business.Contracts.IDepartureQueryService;
import TourSystem.Data.IRepository;
import TourSystem.Domain.Enums.DepartureStatus;
import TourSystem.Domain.ModuleB.TourDeparture;
import TourSystem.Exceptions.InsufficientCapacityException;
import java.time.LocalDate;

public class DepartureService implements IDepartureService, IDepartureQueryService {
    private final IRepository<TourDeparture> departureRepo;
    private final IBookingQueryService bookingQuery;
    private final IAuthorizationService authorization;
    private final GuideAssignmentService guideAssignments;
    private final VehicleAssignmentService vehicleAssignments;
    public DepartureService(IRepository<TourDeparture> departureRepo, IBookingQueryService bookingQuery, IAuthorizationService authorization) {
        this(departureRepo, bookingQuery, authorization, null, null);
    }
    public DepartureService(IRepository<TourDeparture> departureRepo, IBookingQueryService bookingQuery,
                            IAuthorizationService authorization, GuideAssignmentService guideAssignments,
                            VehicleAssignmentService vehicleAssignments) {
        this.departureRepo = departureRepo; this.bookingQuery = bookingQuery; this.authorization = java.util.Objects.requireNonNull(authorization);
        this.guideAssignments = guideAssignments; this.vehicleAssignments = vehicleAssignments;
    }
    @Override public TourDeparture createDeparture(TourDeparture departure) {
        authorization.ensurePermission("DEPARTURE_MANAGE");
        if (departure == null) throw new IllegalArgumentException("Chuyến khởi hành không được null");
        departureRepo.Add(departure); return departure;
    }
    @Override public void updateDeparture(String id, LocalDate start, LocalDate end, int capacity) {
        authorization.ensurePermission("DEPARTURE_MANAGE");
        TourDeparture departure = getDeparture(id);
        int held = bookingQuery.countBookedSeats(id);
        if (capacity < held) throw new InsufficientCapacityException("Sức chứa mới nhỏ hơn số chỗ đã giữ");
        boolean datesChanged = !departure.getStartDate().equals(start) || !departure.getEndDate().equals(end);
        if (datesChanged) {
            if (guideAssignments == null || vehicleAssignments == null)
                throw new IllegalStateException("Cần cấu hình GuideAssignmentService và VehicleAssignmentService trước khi thay đổi ngày khởi hành");
            if (!guideAssignments.getActiveAssignments(id).isEmpty() || !vehicleAssignments.getActiveAssignments(id).isEmpty())
                throw new IllegalStateException("Không thể đổi ngày khi còn phân công hướng dẫn viên/phương tiện ACTIVE; hãy hủy và phân công lại trước");
        }
        departure.updateSchedule(start, end, capacity); departureRepo.Update(departure);
    }
    @Override public TourDeparture getDeparture(String id) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("DepartureId không được để trống");
        return departureRepo.GetById(id);
    }
    @Override public int getAvailableSeats(String id) {
        TourDeparture departure = getDeparture(id);
        int remaining = departure.getCapacity() - bookingQuery.countBookedSeats(id);
        return Math.max(0, remaining);
    }
    @Override public boolean isOpenForBooking(String id) {
        TourDeparture d = getDeparture(id);
        return (d.getStatus() == DepartureStatus.SCHEDULED || d.getStatus() == DepartureStatus.PLANNING)
                && d.getStartDate().isAfter(LocalDate.now()) && getAvailableSeats(id) > 0;
    }
    @Override public java.util.List<TourDeparture> getOpenDepartures() {
        return departureRepo.Find(d -> (d.getStatus() == DepartureStatus.SCHEDULED
                || d.getStatus() == DepartureStatus.PLANNING)
                && d.getStartDate().isAfter(LocalDate.now())
                && d.getCapacity() - bookingQuery.countBookedSeats(d.getId()) > 0);
    }
    @Override public java.util.List<TourDeparture> getDepartures() {
        authorization.ensurePermission("DEPARTURE_MANAGE");
        return departureRepo.GetAll();
    }
    public int getGuestCount(String id) { return bookingQuery.countBookedSeats(id); }
    @Override public boolean checkDepartureConditions(String id) {
        TourDeparture d = getDeparture(id);
        return bookingQuery.getPassengerList(id).size() >= d.getMinParticipants();
    }

}
