package TourSystem.Business.Contracts;

import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.BookingPassenger;
import java.util.List;
import java.util.Objects;

public interface IBookingQueryService {
    List<Booking> getConfirmedBookings(String departureId);
    List<BookingPassenger> getPassengerList(String departureId);
    int countBookedSeats(String departureId);
    List<Booking> getBookings(BookingQueryCriteria criteria);
    default List<Booking> getBookingsByCustomerId(String customerId) {
        return getBookings(null).stream()
                .filter(booking -> Objects.equals(customerId, booking.getCustomerId()))
                .toList();
    }
}
