import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import TourSystem.Business.Contracts.IBookingQueryService;
import TourSystem.Business.Contracts.IDepartureQueryService;
import TourSystem.Business.Contracts.IPaymentQueryService;
import TourSystem.Business.Contracts.PaymentQueryCriteria;
import TourSystem.Business.ModuleA.BookingQueryService;
import TourSystem.Business.ModuleA.BookingService;
import TourSystem.Business.ModuleA.StandardPricingStrategy;
import TourSystem.Data.AppConfig;
import TourSystem.Data.InMemoryRepository;
import TourSystem.Domain.Enums.BookingStatus;
import TourSystem.Domain.Enums.PassengerType;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.BookingPassenger;
import TourSystem.Domain.ModuleA.PaymentTransaction;
import TourSystem.Domain.ModuleA.Tour;
import TourSystem.Domain.ModuleB.TourDeparture;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.InsufficientCapacityException;
import TourSystem.Exceptions.ValidationException;

final class BookingServiceTest {
    private static int passed;

    /** Giả lập phía phân hệ B: số chỗ trống = sức chứa trừ số khách đang giữ chỗ. */
    static class StubDepartureQuery implements IDepartureQueryService {
        private final TourDeparture departure;
        private final int capacity;
        private final IBookingQueryService bookingQuery;
        boolean open = true;

        StubDepartureQuery(TourDeparture departure, int capacity, IBookingQueryService bookingQuery) {
            this.departure = departure;
            this.capacity = capacity;
            this.bookingQuery = bookingQuery;
        }
        @Override public TourDeparture getDeparture(String id) { return departure; }
        @Override public int getAvailableSeats(String id) { return capacity - bookingQuery.countBookedSeats(id); }
        @Override public boolean isOpenForBooking(String id) { return open; }
    }

    /** Giả lập phía thanh toán (Thứ Ba sẽ thay bằng PaymentService thật). */
    static class StubPaymentQuery implements IPaymentQueryService {
        private final Map<String, BigDecimal> paid = new HashMap<>();
        void setPaid(String bookingId, BigDecimal amount) { paid.put(bookingId, amount); }
        @Override public BigDecimal getPaidAmount(String id) { return paid.getOrDefault(id, BigDecimal.ZERO); }
        @Override public List<PaymentTransaction> getTransactions(PaymentQueryCriteria criteria) { return List.of(); }
    }

    private InMemoryRepository<Booking> bookingRepo;
    private InMemoryRepository<Tour> tourRepo;
    private Tour tour;
    private TourDeparture departure;
    private StubDepartureQuery departureQuery;
    private StubPaymentQuery paymentQuery;
    private BookingService service;

    void setUp() {
        bookingRepo = new InMemoryRepository<>();
        tourRepo = new InMemoryRepository<>();
        tour = new Tour("T001", "Hà Nội - Sa Pa", "Tour 3 ngày", 3, new BigDecimal("2000000"), 20);
        tourRepo.Add(tour);
        departure = new TourDeparture(tour.getId(), LocalDate.now().plusDays(30), LocalDate.now().plusDays(32), 5, 2); // [TUẤN]
        BookingQueryService bookingQuery = new BookingQueryService(bookingRepo);
        departureQuery = new StubDepartureQuery(departure, 5, bookingQuery);
        paymentQuery = new StubPaymentQuery();
        service = new BookingService(bookingRepo, tourRepo, departureQuery, paymentQuery,
                new StandardPricingStrategy(), new AppConfig());
    }

    private BookingPassenger adult(String name) {
        return new BookingPassenger(name, LocalDateTime.of(1990, 1, 1, 0, 0),
                "0123", PassengerType.ADULT, null);
    }

    private List<BookingPassenger> adults(int n) {
        BookingPassenger[] arr = new BookingPassenger[n];
        for (int i = 0; i < n; i++) arr[i] = adult("Khách " + i);
        return List.of(arr);
    }

    private BookingService serviceAfter(Duration later) {
        Clock clock = Clock.fixed(Instant.now().plus(later), ZoneId.systemDefault());
        return new BookingService(bookingRepo, tourRepo, departureQuery, paymentQuery,
                new StandardPricingStrategy(), new AppConfig(), clock);
    }

    public static void main(String[] args) {
        BookingServiceTest test = new BookingServiceTest();
        test.run(test::createBooking_success_isPendingWithPriceAndDeposit);
        test.run(test::createBooking_notEnoughSeats_throws);
        test.run(test::createBooking_afterCancel_seatsAreFreed);
        test.run(test::createBooking_departureClosed_throws);
        test.run(test::createBooking_tourDiscontinued_throws);
        test.run(test::createBooking_noPassengers_throws);
        test.run(test::confirmBooking_depositNotEnough_throwsAndStaysPending);
        test.run(test::confirmBooking_depositEnough_becomesConfirmed);
        test.run(test::releaseExpiredHolds_cancelsExpiredPendingOnly);
        test.run(test::confirmBooking_afterHoldExpired_throws);
        test.run(test::finalizePassengerList_requiresConfirmed);
        test.run(test::completeBookingsByDeparture_onlyConfirmedBecomeCompleted);
        test.run(test::getBookingsByCustomer_returnsOnlyTheirs);
        System.out.println("Passed " + passed + " booking service assertions.");
    }

    private void run(ThrowingRunnable test) {
        setUp();
        try {
            test.run();
        } catch (RuntimeException | Error failure) {
            throw failure;
        } catch (Throwable failure) {
            throw new AssertionError("Booking service test failed", failure);
        }
    }

    private interface ThrowingRunnable {
        void run() throws Throwable;
    }

    private static void assertEquals(Object expected, Object actual) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + " but was " + actual);
        }
        passed++;
    }

    private static void assertTrue(boolean value) {
        if (!value) throw new AssertionError("Expected true");
        passed++;
    }

    private static void assertThrows(Class<? extends Throwable> expectedType, ThrowingRunnable action) {
        try {
            action.run();
        } catch (Throwable thrown) {
            if (expectedType.isInstance(thrown)) {
                passed++;
                return;
            }
            throw new AssertionError("Expected " + expectedType.getSimpleName()
                    + " but was " + thrown.getClass().getSimpleName(), thrown);
        }
        throw new AssertionError("Expected " + expectedType.getSimpleName() + " to be thrown");
    }

    private static void assertDoesNotThrow(ThrowingRunnable action) {
        try {
            action.run();
            passed++;
        } catch (Throwable thrown) {
            throw new AssertionError("Expected no exception but got " + thrown.getClass().getSimpleName(), thrown);
        }
    }

    // ---------- createBooking ----------
    void createBooking_success_isPendingWithPriceAndDeposit() {
        Booking b = service.CreateBooking("CUS01", departure.getId(), adults(2));
        assertEquals(BookingStatus.PENDING, b.getStatus());
        assertEquals(0, new BigDecimal("4000000").compareTo(b.getTotalAmount()));
        assertEquals(0, new BigDecimal("1200000").compareTo(b.getDepositRequired()));   // cọc 30%
        assertEquals(1, bookingRepo.GetAll().size());
    }

    void createBooking_notEnoughSeats_throws() {
        service.CreateBooking("CUS01", departure.getId(), adults(3));
        assertThrows(InsufficientCapacityException.class,
                () -> service.CreateBooking("CUS02", departure.getId(), adults(3)));
    }

    void createBooking_afterCancel_seatsAreFreed() {
        Booking first = service.CreateBooking("CUS01", departure.getId(), adults(3));
        first.cancel("Đổi kế hoạch");
        bookingRepo.Update(first);
        assertDoesNotThrow(() -> service.CreateBooking("CUS02", departure.getId(), adults(3)));
    }

    void createBooking_departureClosed_throws() {
        departureQuery.open = false;
        assertThrows(BusinessRuleException.class,
                () -> service.CreateBooking("CUS01", departure.getId(), adults(1)));
    }

    void createBooking_tourDiscontinued_throws() {
        tour.Discontinue();
        tourRepo.Update(tour);
        assertThrows(BusinessRuleException.class,
                () -> service.CreateBooking("CUS01", departure.getId(), adults(1)));
    }

    void createBooking_noPassengers_throws() {
        assertThrows(ValidationException.class, () -> service.CreateBooking("CUS01", departure.getId(), List.of()));
        assertThrows(ValidationException.class, () -> service.CreateBooking("CUS01", departure.getId(), null));
    }

    // ---------- confirmBooking ----------
    void confirmBooking_depositNotEnough_throwsAndStaysPending() {
        Booking b = service.CreateBooking("CUS01", departure.getId(), adults(2));
        paymentQuery.setPaid(b.getId(), new BigDecimal("500000"));
        assertThrows(BusinessRuleException.class, () -> service.ConfirmBooking(b.getId()));
        assertEquals(BookingStatus.PENDING, bookingRepo.GetById(b.getId()).getStatus());
    }

    void confirmBooking_depositEnough_becomesConfirmed() {
        Booking b = service.CreateBooking("CUS01", departure.getId(), adults(2));
        paymentQuery.setPaid(b.getId(), new BigDecimal("1200000"));
        service.ConfirmBooking(b.getId());
        assertEquals(BookingStatus.CONFIRMED, bookingRepo.GetById(b.getId()).getStatus());
    }

    // ---------- hết hạn giữ chỗ ----------
    void releaseExpiredHolds_cancelsExpiredPendingOnly() {
        Booking pending = service.CreateBooking("CUS01", departure.getId(), adults(1));
        Booking confirmed = service.CreateBooking("CUS02", departure.getId(), adults(1));
        paymentQuery.setPaid(confirmed.getId(), new BigDecimal("600000"));
        service.ConfirmBooking(confirmed.getId());

        int released = serviceAfter(Duration.ofMinutes(31)).ReleaseExpiredHolds();

        assertEquals(1, released);
        assertEquals(BookingStatus.CANCELLED, bookingRepo.GetById(pending.getId()).getStatus());
        assertEquals("Hết hạn giữ chỗ", bookingRepo.GetById(pending.getId()).getCancelReason());
        assertEquals(BookingStatus.CONFIRMED, bookingRepo.GetById(confirmed.getId()).getStatus());
    }

    void confirmBooking_afterHoldExpired_throws() {
        Booking b = service.CreateBooking("CUS01", departure.getId(), adults(1));
        paymentQuery.setPaid(b.getId(), new BigDecimal("600000"));
        assertThrows(BusinessRuleException.class,
                () -> serviceAfter(Duration.ofMinutes(31)).ConfirmBooking(b.getId()));
        assertEquals(BookingStatus.CANCELLED, bookingRepo.GetById(b.getId()).getStatus());
    }

    // ---------- chốt danh sách, hoàn thành, tra cứu ----------
    void finalizePassengerList_requiresConfirmed() {
        Booking b = service.CreateBooking("CUS01", departure.getId(), adults(1));
        assertThrows(BusinessRuleException.class, () -> service.FinalizePassengerList(b.getId()));

        paymentQuery.setPaid(b.getId(), new BigDecimal("600000"));
        service.ConfirmBooking(b.getId());
        assertTrue(service.FinalizePassengerList(b.getId()).isPassengerListFinalized());
    }

    void completeBookingsByDeparture_onlyConfirmedBecomeCompleted() {
        Booking confirmed = service.CreateBooking("CUS01", departure.getId(), adults(1));
        Booking pending = service.CreateBooking("CUS02", departure.getId(), adults(1));
        paymentQuery.setPaid(confirmed.getId(), new BigDecimal("600000"));
        service.ConfirmBooking(confirmed.getId());

        int done = service.CompleteBookingsByDeparture(departure.getId());

        assertEquals(1, done);
        assertEquals(BookingStatus.COMPLETED, bookingRepo.GetById(confirmed.getId()).getStatus());
        assertEquals(BookingStatus.PENDING, bookingRepo.GetById(pending.getId()).getStatus());
    }

    void getBookingsByCustomer_returnsOnlyTheirs() {
        service.CreateBooking("CUS01", departure.getId(), adults(1));
        service.CreateBooking("CUS01", departure.getId(), adults(1));
        service.CreateBooking("CUS02", departure.getId(), adults(1));
        assertEquals(2, service.GetBookingsByCustomer("CUS01").size());
    }
}