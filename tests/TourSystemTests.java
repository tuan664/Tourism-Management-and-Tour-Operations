import java.time.LocalDateTime;
import java.util.List;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Common.PasswordHasher;
import TourSystem.Domain.Enums.AccountStatus;
import TourSystem.Domain.Enums.ActiveStatus;
import TourSystem.Domain.Enums.RoleType;
import TourSystem.Domain.ModuleC.AccessLog;
import TourSystem.Domain.ModuleC.Customer;
import TourSystem.Domain.ModuleC.Employee;
import TourSystem.Domain.ModuleC.PasswordResetToken;
import TourSystem.Domain.ModuleC.Permission;
import TourSystem.Domain.ModuleC.Role;
import TourSystem.Domain.ModuleC.UserAccount;
import TourSystem.Exceptions.AuthorizationException;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.InsufficientCapacityException;
import TourSystem.Exceptions.InvalidStateTransitionException;
import TourSystem.Exceptions.NotFoundException;
import TourSystem.Exceptions.PaymentException;
import TourSystem.Exceptions.ScheduleConflictException;
import TourSystem.Exceptions.ValidationException;

public final class TourSystemTests {
    private static int passed;

    TourSystemTests() {}

    void allSharedModuleAssertionsPass() throws Exception {
        main(new String[0]);
    }

    public static void main(String[] args) throws Exception {
        testBaseEntity();
        testPasswordHasher();
        testPeople();
        testPermissionsAndRoles();
        testPasswordResetToken();
        testUserAccount();
        testAccessLog();
        testEnums();
        testExceptions();
        System.out.println("Passed " + passed + " assertions.");
    }

    private static void testBaseEntity() throws InterruptedException {
        TestEntity first = new TestEntity();
        TestEntity second = new TestEntity();
        assertTrue(first.getId() != null && !first.getId().isBlank(), "entity id is generated");
        assertFalse(first.getId().equals(second.getId()), "entity ids are unique");
        assertTrue(first.getCreatedAt() != null, "created timestamp is initialized");
        assertEquals(first.getCreatedAt(), first.getUpDateTime(), "updated timestamp starts at creation");

        Thread.sleep(10);
        first.touch();
        assertTrue(first.getUpDateTime().isAfter(first.getCreatedAt()), "touch updates timestamp");
    }

    private static void testPasswordHasher() {
        String raw = "Tour!2026[secure].*";
        String firstHash = PasswordHasher.hash(raw);
        String secondHash = PasswordHasher.hash(raw);
        assertTrue(PasswordHasher.matches(raw, firstHash), "correct password matches hash");
        assertFalse(PasswordHasher.matches("wrong", firstHash), "wrong password does not match hash");
        assertFalse(firstHash.equals(secondHash), "each hash uses a fresh salt");
        assertFalse(PasswordHasher.matches(raw, "not-a-hash"), "malformed hash is rejected");
        assertFalse(PasswordHasher.matches(raw, "%%%:%%%"), "invalid Base64 hash is rejected");
        assertFalse(PasswordHasher.matches(null, firstHash), "null password is rejected");
        assertFalse(PasswordHasher.matches(raw, null), "null stored hash is rejected");
    }

    private static void testPeople() throws InterruptedException {
        LocalDateTime birthDate = LocalDateTime.of(1995, 4, 12, 0, 0);
        Customer customer = new Customer("Linh Nguyen", "0900000000", "linh@example.com", birthDate,
                "Hanoi", "ID-001", ActiveStatus.ACTIVE);
        assertEquals("Khách hàng", customer.GetRoleLabel(), "customer role label");
        assertEquals("Linh Nguyen (Khách hàng)", customer.GetDisplayName(), "customer display name");
        assertEquals("Hanoi", customer.getAddress(), "customer address getter");
        customer.setAddress("Da Nang");
        assertEquals("Da Nang", customer.getAddress(), "customer address setter");
        assertEquals("ID-001", customer.IdentityNo(), "customer identity getter");
        customer.Deactivate();
        assertEquals(ActiveStatus.INACTIVE, customer.getStatus(), "customer deactivation");

        Employee employee = new Employee("An Tran", "0911111111", "an@example.com", birthDate,
                "Guide", "Operations", ActiveStatus.ACTIVE);
        assertEquals("Nhân viên (Guide)", employee.GetRoleLabel(), "employee role label");
        employee.setPosition("Senior guide");
        assertEquals("Nhân viên (Senior guide)", employee.GetRoleLabel(), "employee role label follows position");
        employee.Deactivate();
        assertEquals(ActiveStatus.INACTIVE, employee.getStatus(), "employee deactivation");
    }

    private static void testPermissionsAndRoles() {
        Permission permission = new Permission("TOUR_READ", "Read tours");
        assertTrue(permission.Matches(" tour_read "), "permission matching ignores case and surrounding spaces");
        assertFalse(permission.Matches(null), "null permission code does not match");

        Role role = new Role(RoleType.OPERATOR);
        role.GrantPermission(permission);
        role.GrantPermission(new Permission("tour_read", "Duplicate"));
        assertTrue(role.HasPermission("TOUR_READ"), "role has granted permission");
        assertEquals(1, role.getPermissions().size(), "role does not add duplicate permission codes");
        assertThrows(UnsupportedOperationException.class,
                () -> role.getPermissions().add(new Permission("TOUR_WRITE", "Write tours")),
                "permission list is exposed as an immutable copy");

        LocalDateTime before = permission.getUpDateTime();
        pauseBriefly();
        permission.setDescription("Updated description");
        assertEquals("Updated description", permission.getDescription(), "permission description setter");
        assertTrue(permission.getUpDateTime().isAfter(before), "permission setter updates entity timestamp");
        assertThrows(IllegalArgumentException.class, () -> role.GrantPermission(null), "null permission is rejected");
        assertThrows(IllegalArgumentException.class, () -> new Role(null), "null role type is rejected");
        assertThrows(IllegalArgumentException.class, () -> new Permission(" ", "Invalid"), "blank permission code is rejected");
    }

    private static void testPasswordResetToken() {
        PasswordResetToken token = new PasswordResetToken("account-1", "reset-code", 5);
        assertEquals("account-1", token.getAccountId(), "reset token account id");
        assertTrue(token.VerifyCode("reset-code"), "correct reset code verifies");
        assertFalse(token.VerifyCode("wrong-code"), "wrong reset code fails");
        assertTrue(token.IsUsable(3), "new reset token is usable");
        token.ResigterFailedAttempt();
        token.ResigterFailedAttempt();
        assertEquals(2, token.getFailedAttempts(), "failed attempts are counted");
        assertTrue(token.IsUsable(3), "token remains usable below attempt limit");
        token.ResigterFailedAttempt();
        assertFalse(token.IsUsable(3), "token is unusable at attempt limit");
        token.MaskUsed();
        assertTrue(token.IsUsed(), "token is marked used");
        assertFalse(token.IsUsable(10), "used token cannot be reused");

        assertThrows(IllegalArgumentException.class, () -> new PasswordResetToken(" ", "code", 5),
                "blank account id is rejected");
        assertThrows(IllegalArgumentException.class, () -> new PasswordResetToken("account", " ", 5),
                "blank reset code is rejected");
        assertThrows(IllegalArgumentException.class, () -> new PasswordResetToken("account", "code", 0),
                "non-positive token lifetime is rejected");
    }

    private static void testUserAccount() {
        UserAccount account = new UserAccount("  linhtour  ", "Tour!2026[secure].*", "linh@example.com",
                "person-1", "role-1");
        assertEquals("linhtour", account.getUsername(), "username is trimmed");
        assertEquals(AccountStatus.ACTIVE, account.getStatus(), "new account is active");
        assertTrue(account.VerifyPassword("Tour!2026[secure].*"), "account verifies its correct password");
        assertFalse(account.VerifyPassword("wrong"), "account rejects a wrong password");
        assertFalse(account.VerifyPassword(null), "account rejects a null password");

        account.ChangePassword("Tour!2026[secure].*", "NewPassword#42");
        assertTrue(account.VerifyPassword("NewPassword#42"), "changed password verifies");
        assertFalse(account.VerifyPassword("Tour!2026[secure].*"), "old password stops verifying after change");
        assertThrows(AuthorizationException.class, () -> account.ChangePassword("wrong", "Another#42"),
                "incorrect old password is rejected");
        assertThrows(ValidationException.class, () -> account.ChangePassword("NewPassword#42", "NewPassword#42"),
                "unchanged password is rejected");
        assertThrows(ValidationException.class, () -> account.ChangePassword("NewPassword#42", " "),
                "blank new password is rejected");

        account.Lock();
        assertTrue(account.isLocked(), "lock changes account state");
        assertThrows(AuthorizationException.class, () -> account.ChangePassword("NewPassword#42", "Next#43"),
                "locked account cannot change password");
        assertThrows(AuthorizationException.class, () -> account.ResetPassword("Next#43"),
                "locked account cannot reset password");
        account.Unlock();
        assertEquals(AccountStatus.ACTIVE, account.getStatus(), "unlock restores active state");
        account.ResetPassword("Reset#44");
        assertTrue(account.VerifyPassword("Reset#44"), "reset password verifies");

        assertThrows(ValidationException.class, () -> new UserAccount(" ", "pass", "e", "p", "r"),
                "blank username is rejected");
        assertThrows(ValidationException.class, () -> new UserAccount("user", " ", "e", "p", "r"),
                "blank password is rejected");
        assertThrows(ValidationException.class, () -> new UserAccount("user", "pass", "e", "p", " "),
                "blank role id is rejected");
    }

    private static void testAccessLog() {
        LocalDateTime timestamp = LocalDateTime.of(2026, 11, 28, 9, 5);
        AccessLog success = new AccessLog("account-1", "READ", "tours", true, timestamp);
        assertEquals("READ", success.getAction(), "access log action getter");
        assertTrue(success.isSuccess(), "successful access status");
        assertTrue(success.ToLogLine().contains("[2026-11-28 09:05]account-1|READ|tours|THÀNH CÔNG"),
                "access log line contains time, account, action, resource and outcome");

        AccessLog failure = new AccessLog("account-2", "DELETE", "bookings", false, timestamp);
        assertFalse(failure.isSuccess(), "failed access status");
        assertTrue(failure.ToLogLine().endsWith("account-2|DELETE|bookings|THẤT BẠI"),
                "failed access log contains the action and failure outcome");
    }

    private static void testExceptions() {
        assertEquals("UNAUTHORIZED_ACCESS", new AuthorizationException("denied").getErrorCode(), "authorization error code");
        assertEquals("BUSINESS_RULE_VIOLATION", new BusinessRuleException("invalid").getErrorCode(), "business rule error code");
        assertEquals("INSUFFICIENT_CAPACITY", new InsufficientCapacityException("full").getErrorCode(), "capacity error code");
        assertEquals("INVALID_STATE_TRANSITION", new InvalidStateTransitionException("transition").getErrorCode(), "state error code");
        assertEquals("ENTITY_NOT_FOUND", new NotFoundException("Tour", "T-1").getErrorCode(), "not found error code");
        assertEquals("PAYMENT_FAILED", new PaymentException("failed").getErrorCode(), "payment error code");
        assertEquals("SCHEDULE_CONFLICT", new ScheduleConflictException("conflict").getErrorCode(), "schedule error code");
        assertEquals("VALIDATION_ERROR", new ValidationException("invalid").getErrorCode(), "validation error code");
        assertEquals("CUSTOM", new ValidationException("invalid", "CUSTOM").getErrorCode(), "custom error code");
    }

    private static void testEnums() throws ClassNotFoundException {
        String[] enumNames = {
                "AccountStatus", "ActiveStatus", "AssignmentStatus", "BookingStatus", "CostType",
                "DepartureStatus", "GuideStatus", "IncidentStatus", "IncidentSeverity", "PassengerType",
                "PaymentMethod", "PaymentType", "PlanStatus", "RequirementType", "ReservationStatus",
                "RoleType", "TourStatus", "TransactionStatus", "VehicleStatus"
        };
        for (String enumName : enumNames) {
            Class<?> enumClass = Class.forName("TourSystem.Domain.Enums." + enumName);
            assertTrue(enumClass.isEnum() && enumClass.getEnumConstants().length > 0,
                    enumName + " is a non-empty enum");
        }
    }

    private static void pauseBriefly() {
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError("interrupted while checking timestamps", e);
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        passed++;
    }

    private static void assertFalse(boolean condition, String message) {
        assertTrue(!condition, message);
    }

    private static void assertEquals(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " (expected: " + expected + ", actual: " + actual + ")");
        }
        passed++;
    }

    private static <T extends Throwable> void assertThrows(Class<T> expectedType, Runnable action, String message) {
        try {
            action.run();
        } catch (Throwable actual) {
            if (expectedType.isInstance(actual)) {
                passed++;
                return;
            }
            throw new AssertionError(message + " (expected " + expectedType.getSimpleName() + ", got "
                    + actual.getClass().getSimpleName() + ")", actual);
        }
        throw new AssertionError(message + " (expected " + expectedType.getSimpleName() + ")");
    }

    private static final class TestEntity extends BaseEntity {}
}
