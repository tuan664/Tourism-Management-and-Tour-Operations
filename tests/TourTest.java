

import java.math.BigDecimal;

import TourSystem.Domain.ModuleA.ItineraryDay;
import TourSystem.Domain.ModuleA.Tour;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.ValidationException;

public final class TourTest {
    private static int passed;

    TourTest() {}

    void allTourAssertionsPass() {
        main(new String[0]);
    }

    public static void main(String[] args) {
        constructor_invalidDuration_throws();
        addItineraryDay_keepsOrderByDayNo();
        addItineraryDay_duplicateDay_throws();
        addItineraryDay_beyondDuration_throws();
        discontinue_makesTourNotBookable();
        System.out.println("Passed " + passed + " Tour assertions.");
    }

    private static Tour newTour() {
        return new Tour("T001", "Hà Nội to Đà Nẵng", "Tour 3 ngày 2 đêm",
                3, new BigDecimal("8000000"), 20);
    }

    private static ItineraryDay day(int no) {
        return new ItineraryDay(no, "Ngày " + no, "Tham quan", "Sáng, trưa", "Khách sạn");
    }

    private static void constructor_invalidDuration_throws() {
        assertThrows(ValidationException.class,
                () -> new Tour("T002", "Tour lỗi", "", 0, new BigDecimal("1000"), 10),
                "invalid tour duration is rejected");
    }

    private static void addItineraryDay_keepsOrderByDayNo() {
        Tour tour = newTour();
        tour.AddItineraryDay(day(2));
        tour.AddItineraryDay(day(1));
        assertEquals(1, tour.getItinerary().get(0).getDayNo(), "first itinerary day is day 1");
        assertEquals(2, tour.getItinerary().get(1).getDayNo(), "second itinerary day is day 2");
    }

    private static void addItineraryDay_duplicateDay_throws() {
        Tour tour = newTour();
        tour.AddItineraryDay(day(1));
        assertThrows(BusinessRuleException.class,
                () -> tour.AddItineraryDay(day(1)),
                "duplicate itinerary day is rejected");
    }

    private static void addItineraryDay_beyondDuration_throws() {
        assertThrows(ValidationException.class,
                () -> newTour().AddItineraryDay(day(4)),
                "itinerary day beyond tour duration is rejected");
    }

    private static void discontinue_makesTourNotBookable() {
        Tour tour = newTour();
        assertTrue(tour.IsBookable(), "new tour is bookable");
        tour.Discontinue();
        assertFalse(tour.IsBookable(), "discontinued tour is not bookable");
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        passed++;
    }

    private static void assertFalse(boolean condition, String message) {
        assertTrue(!condition, message);
    }

    private static void assertEquals(int expected, int actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " (expected: " + expected + ", actual: " + actual + ")");
        }
        passed++;
    }

    private static <T extends Throwable> void assertThrows(
            Class<T> expectedType, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable actual) {
            if (expectedType.isInstance(actual)) {
                passed++;
                return;
            }
            throw new AssertionError(message + " (expected " + expectedType.getSimpleName()
                    + ", got " + actual.getClass().getSimpleName() + ")", actual);
        }
        throw new AssertionError(message + " (expected " + expectedType.getSimpleName() + ")");
    }
}
