import java.time.LocalDateTime;

import TourSystem.Business.ModuleA.BookingQueryService;
import TourSystem.Data.InMemoryRepository;
import TourSystem.Domain.Enums.PassengerType;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.BookingPassenger;

final class BookingQueryServiceTest {
    private static int passed;
    private InMemoryRepository<Booking> repo;
    private BookingQueryService query;

    public static void main(String[] args) {
        BookingQueryServiceTest test = new BookingQueryServiceTest();
        test.setUp();
        test.countBookedSeats_countsPendingAndConfirmed_notCancelled();
        test.setUp();
        test.countBookedSeats_ignoresOtherDepartures();
        test.setUp();
        test.getConfirmedBookings_returnsOnlyConfirmed();
        test.setUp();
        test.getPassengerList_fromConfirmedBookingsOnly();
        System.out.println("Passed " + passed + " booking query assertions.");
    }

    private void setUp() {
        repo = new InMemoryRepository<>();
        query = new BookingQueryService(repo);
    }

    private Booking booking(String departureId, int passengers) {
        Booking booking = new Booking("CUS01", departureId, 30);
        for (int i = 0; i < passengers; i++) {
            booking.addPassenger(new BookingPassenger("Khách " + i,
                    LocalDateTime.of(1990, 1, 1, 0, 0), "0123", PassengerType.ADULT, null));
        }
        repo.Add(booking);
        return booking;
    }

    private static void assertEquals(Object expected, Object actual) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + " but was " + actual);
        }
        passed++;
    }

    void countBookedSeats_countsPendingAndConfirmed_notCancelled() {
        booking("DEP1", 2);
        Booking confirmed = booking("DEP1", 1);
        confirmed.confirm();
        repo.Update(confirmed);
        Booking cancelled = booking("DEP1", 2);
        cancelled.cancel("Hủy");
        repo.Update(cancelled);
        assertEquals(3, query.countBookedSeats("DEP1"));
    }

    void countBookedSeats_ignoresOtherDepartures() {
        booking("DEP1", 2);
        booking("DEP2", 4);
        assertEquals(2, query.countBookedSeats("DEP1"));
    }

    void getConfirmedBookings_returnsOnlyConfirmed() {
        booking("DEP1", 2);
        Booking confirmed = booking("DEP1", 1);
        confirmed.confirm();
        repo.Update(confirmed);
        assertEquals(1, query.getConfirmedBookings("DEP1").size());
    }

    void getPassengerList_fromConfirmedBookingsOnly() {
        booking("DEP1", 2);
        Booking confirmed = booking("DEP1", 3);
        confirmed.confirm();
        repo.Update(confirmed);
        assertEquals(3, query.getPassengerList("DEP1").size());
    }
}
