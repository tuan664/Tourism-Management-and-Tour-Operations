import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import TourSystem.Business.ModuleA.ChildDiscountPricingStrategy;
import TourSystem.Business.ModuleA.StandardPricingStrategy;
import TourSystem.Domain.Enums.PassengerType;
import TourSystem.Domain.ModuleA.BookingPassenger;
import TourSystem.Domain.ModuleA.Tour;

final class PricingStrategyTest {
    private static int passed;

    private final Tour tour = new Tour("T001", "Hà Nội - Sa Pa", "Tour 3 ngày", 3, new BigDecimal("2000000"), 20);

    private BookingPassenger passenger(PassengerType type, int age) {
        return new BookingPassenger("Khách", LocalDate.now().minusYears(age).atTime(LocalTime.MIDNIGHT),
                null, type, null);
    }

    public static void main(String[] args) {
        PricingStrategyTest test = new PricingStrategyTest();
        test.standard_chargesFullPriceForEveryone();
        test.childDiscount_adultsOnly_equalsStandard();
        test.childDiscount_childPays75Percent();
        test.childDiscount_infantPays10Percent();
        System.out.println("Passed " + passed + " pricing strategy assertions.");
    }

    private static void assertEquals(Object expected, Object actual) {
        if (!java.util.Objects.equals(expected, actual)) {
            throw new AssertionError("Expected " + expected + " but was " + actual);
        }
        passed++;
    }

    void standard_chargesFullPriceForEveryone() {
        List<BookingPassenger> list = List.of(
                passenger(PassengerType.ADULT, 30), passenger(PassengerType.ADULT, 28), passenger(PassengerType.CHILD, 8));
        assertEquals(0, new BigDecimal("6000000").compareTo(new StandardPricingStrategy().calculatePrice(tour, list)));
    }

    void childDiscount_adultsOnly_equalsStandard() {
        List<BookingPassenger> list = List.of(passenger(PassengerType.ADULT, 30), passenger(PassengerType.ADULT, 28));
        assertEquals(0, new BigDecimal("4000000").compareTo(new ChildDiscountPricingStrategy().calculatePrice(tour, list)));
    }

    void childDiscount_childPays75Percent() {
        List<BookingPassenger> list = List.of(
                passenger(PassengerType.ADULT, 30), passenger(PassengerType.ADULT, 28), passenger(PassengerType.CHILD, 8));
        assertEquals(0, new BigDecimal("5500000").compareTo(new ChildDiscountPricingStrategy().calculatePrice(tour, list)));
    }

    void childDiscount_infantPays10Percent() {
        List<BookingPassenger> list = List.of(
                passenger(PassengerType.ADULT, 30), passenger(PassengerType.ADULT, 28),
                passenger(PassengerType.CHILD, 8), passenger(PassengerType.INFANT, 1));
        assertEquals(0, new BigDecimal("5700000").compareTo(new ChildDiscountPricingStrategy().calculatePrice(tour, list)));
    }
}