package TourSystem.Business.ModuleA;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import TourSystem.Business.Contracts.IBookingQueryService;
import TourSystem.Business.Contracts.BookingQueryCriteria;
import TourSystem.Data.IRepository;
import TourSystem.Domain.Enums.BookingStatus;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.BookingPassenger;

public class BookingQueryService implements IBookingQueryService {
    private final IRepository<Booking> bookingRepo;

    public BookingQueryService(IRepository<Booking> bookingRepo) {
        this.bookingRepo = bookingRepo;
    }

    @Override
    public List<Booking> getConfirmedBookings(String departureId) {
        return bookingRepo.Find(b -> b.getDepartureId().equals(departureId)
                && b.getStatus() == BookingStatus.CONFIRMED);
    }

    @Override
    public List<BookingPassenger> getPassengerList(String departureId) {
        return getConfirmedBookings(departureId).stream()
                .flatMap(booking -> booking.getPassengers().stream())
                .toList();
    }

    /** Tổng khách đang giữ chỗ: PENDING còn hạn, CONFIRMED, COMPLETED. */
    @Override
    public int countBookedSeats(String departureId) {
        LocalDateTime now = LocalDateTime.now();
        return bookingRepo.Find(b -> b.getDepartureId().equals(departureId) && b.IsHoldingSeats(now))
                .stream().mapToInt(b -> b.getPassengers().size()).sum();
    }

    /** Lọc theo chuyến và ngày tạo. Bộ tạo báo cáo ghép tourId với dữ liệu chuyến. */
    @Override
    public List<Booking> getBookings(BookingQueryCriteria c) {
        return bookingRepo.Find(b -> {
            if (c == null) return true;
            if (c.getDepartureId() != null && !c.getDepartureId().equals(b.getDepartureId())) return false;
            LocalDate created = b.getCreatedAt().toLocalDate();
            if (c.getFromDate() != null && created.isBefore(c.getFromDate())) return false;
            if (c.getToDate() != null && created.isAfter(c.getToDate())) return false;
            return true;
        });
    }

    @Override
    public List<Booking> getBookingsByCustomerId(String customerId) {
        if (customerId == null || customerId.isBlank()) {
            throw new IllegalArgumentException("customerId must not be blank");
        }
        String normalizedCustomerId = customerId.trim();
        return bookingRepo.Find(b -> normalizedCustomerId.equals(b.getCustomerId()));
    }
}
