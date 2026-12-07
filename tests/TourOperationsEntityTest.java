import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import TourSystem.Domain.Enums.GuideStatus;
import TourSystem.Domain.ModuleB.GuideAssignment;
import TourSystem.Domain.ModuleB.TourGuide;

final class TourOperationsEntityTest {
    private static int passed;

    public static void main(String[] args) {
        TourOperationsEntityTest test = new TourOperationsEntityTest();
        test.tourGuide_validatesRequiredFieldsAndCleansQualifications();
        test.tourGuide_rejectsBlankLicenseAndNullStatus();
        test.guideAssignment_overlapsWithUsesInclusiveDateRanges();
        System.out.println("Passed " + passed + " tour operations entity assertions.");
    }

    void tourGuide_validatesRequiredFieldsAndCleansQualifications() {
        TourGuide guide = new TourGuide(
                "Nguyen Van A", "0900000000", "a@example.com",
                LocalDateTime.of(1990, 1, 1, 0, 0), " HDV-001 ",
                Arrays.asList(" Vietnamese ", "", null, "English"),
                List.of("Cultural", " Cultural ", " "), GuideStatus.ACTIVE);

        assertEquals("HDV-001", guide.getLicenseNo());
        assertEquals(List.of("Vietnamese", "English"), guide.getLanguages());
        assertEquals(List.of("Cultural", "Cultural"), guide.getSpecialties());
        assertTrue(guide.hasSpecialty(" cultural "));
        assertTrue(guide.isAvailableForAssignment());
        assertEquals("Hướng dẫn viên", guide.GetRoleLabel());
    }

    void tourGuide_rejectsBlankLicenseAndNullStatus() {
        assertThrows(IllegalArgumentException.class, () -> new TourGuide(
                "A", "090", "a@example.com", LocalDateTime.of(1990, 1, 1, 0, 0),
                "  ", List.of(), List.of(), GuideStatus.ACTIVE));
        assertThrows(IllegalArgumentException.class, () -> new TourGuide(
                "A", "090", "a@example.com", LocalDateTime.of(1990, 1, 1, 0, 0),
                "HDV-001", List.of(), List.of(), null));
    }

    void guideAssignment_overlapsWithUsesInclusiveDateRanges() {
        GuideAssignment assignment = new GuideAssignment("DEP-1", "GUIDE-1",
                LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 15));

        assertTrue(assignment.overlapsWith(LocalDate.of(2026, 12, 15), LocalDate.of(2026, 12, 18)));
        assertTrue(assignment.overlapsWith(LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 10)));
        assertFalse(assignment.overlapsWith(LocalDate.of(2026, 12, 16), LocalDate.of(2026, 12, 18)));
        assertFalse(assignment.overlapsWith(LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 16)));
        assertFalse(assignment.overlapsWith(null, LocalDate.of(2026, 12, 18)));
    }

    private static void assertTrue(boolean condition) {
        if (!condition) throw new AssertionError("Expected condition to be true");
        passed++;
    }

    private static void assertFalse(boolean condition) {
        assertTrue(!condition);
    }

    private static void assertEquals(Object expected, Object actual) {
        if (!Objects.equals(expected, actual))
            throw new AssertionError("Expected " + expected + " but was " + actual);
        passed++;
    }

    private static <T extends Throwable> void assertThrows(Class<T> expectedType, Runnable action) {
        try {
            action.run();
        } catch (Throwable actual) {
            if (expectedType.isInstance(actual)) {
                passed++;
                return;
            }
            throw new AssertionError("Expected " + expectedType.getSimpleName()
                    + " but caught " + actual.getClass().getSimpleName(), actual);
        }
        throw new AssertionError("Expected " + expectedType.getSimpleName() + " but nothing was thrown");
    }
}
