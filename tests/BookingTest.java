import java.math.BigDecimal;
import java.time.LocalDateTime;

import TourSystem.Domain.Enums.BookingStatus;
import TourSystem.Domain.Enums.PassengerType;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.BookingPassenger;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.ValidationException;



final class BookingTest {
    private static int passed;

    public static void main(String[] args) {
        BookingTest test = new BookingTest();
        test.newBooking_startsPending();
        test.addPassenger_increasesCount();
        test.addPassenger_null_throwsValidation();
        test.addPassenger_toCancelledBooking_throws();
        test.addPassenger_afterFinalized_throws();
        test.confirm_pendingWithPassenger_becomesConfirmed();
        test.confirm_withoutPassenger_throws();
        test.confirm_twice_throws();
        test.cancel_pending_setsCancelledAndReason();
        test.cancel_confirmed_isAllowed();
        test.cancel_twice_throws();
        test.cancel_blankReason_rejectsWhitespace();
        test.applyPricing_computesDeposit();
        test.isHoldingSeats_pendingAfterExpiry_false();
        System.out.println("Passed 14 Booking assertions.");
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

    private static void assertFalse(boolean value) {
        if (value) throw new AssertionError("Expected false");
        passed++;
    }

    private static void assertNotNull(Object value) {
        if (value == null) throw new AssertionError("Expected non-null value");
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

    private Booking newBooking() { return new Booking("CUS01", "DEP01", 30); }

    private BookingPassenger adult(String name) {
        return new BookingPassenger(name, LocalDateTime.of(1990, 1, 1, 0, 0), "012345678", PassengerType.ADULT, null);
    }

    void newBooking_startsPending() {
        Booking b = newBooking();
        assertEquals(BookingStatus.PENDING, b.getStatus());
        assertTrue(b.getBookingCode().startsWith("BK"));
        assertEquals(0, b.getPassengerCount());
    }

    void addPassenger_increasesCount() {
        Booking b = newBooking();
        b.addPassenger(adult("An"));
        b.addPassenger(adult("Bình"));
        assertEquals(2, b.getPassengerCount());
    }

    void addPassenger_null_throwsValidation() {
        assertThrows(ValidationException.class, () -> newBooking().addPassenger(null));
    }

    void addPassenger_toCancelledBooking_throws() {
        Booking b = newBooking();
        b.cancel("Đổi kế hoạch");
        assertThrows(BusinessRuleException.class, () -> b.addPassenger(adult("An")));
    }

    void addPassenger_afterFinalized_throws() {
        Booking b = newBooking();
        b.addPassenger(adult("An"));
        b.confirm();
        b.finalizePassengerList();
        assertThrows(BusinessRuleException.class, () -> b.addPassenger(adult("Bình")));
    }

    void confirm_pendingWithPassenger_becomesConfirmed() {
        Booking b = newBooking();
        b.addPassenger(adult("An"));
        b.confirm();
        assertEquals(BookingStatus.CONFIRMED, b.getStatus());
        assertNotNull(b.getConfirmedAt());
    }

    void confirm_withoutPassenger_throws() {
        assertThrows(BusinessRuleException.class, () -> newBooking().confirm());
    }

    void confirm_twice_throws() {
        Booking b = newBooking();
        b.addPassenger(adult("An"));
        b.confirm();
        assertThrows(BusinessRuleException.class, b::confirm);
    }

    void cancel_pending_setsCancelledAndReason() {
        Booking b = newBooking();
        b.cancel("Khách đổi ý");
        assertEquals(BookingStatus.CANCELLED, b.getStatus());
        assertEquals("Khách đổi ý", b.getCancelReason());
    }

    void cancel_confirmed_isAllowed() {
        Booking b = newBooking();
        b.addPassenger(adult("An"));
        b.confirm();
        b.cancel("Bận việc");
        assertEquals(BookingStatus.CANCELLED, b.getStatus());
    }

    void cancel_twice_throws() {
        Booking b = newBooking();
        b.cancel("Lần một");
        assertThrows(BusinessRuleException.class, () -> b.cancel("Lần hai"));
    }

    void cancel_blankReason_rejectsWhitespace() {
        assertThrows(ValidationException.class, () -> newBooking().cancel("  "));
    }

    void applyPricing_computesDeposit() {
        Booking b = newBooking();
        b.applyPricing(new BigDecimal("10000000"), 0.3);
        assertEquals(0, new BigDecimal("10000000").compareTo(b.getTotalAmount()));
        assertEquals(0, new BigDecimal("3000000").compareTo(b.getDepositRequired()));
    }

    void isHoldingSeats_pendingAfterExpiry_false() {
        Booking b = newBooking();
        assertTrue(b.isHoldingSeats(LocalDateTime.now()));
        assertFalse(b.isHoldingSeats(LocalDateTime.now().plusMinutes(31)));
    }
}