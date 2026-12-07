import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import TourSystem.Business.Contracts.PaymentQueryCriteria;
import TourSystem.Business.ModuleA.BookingQueryService;
import TourSystem.Business.ModuleA.CustomerService;
import TourSystem.Business.ModuleA.DestinationService;
import TourSystem.Business.ModuleA.GatewayResult;
import TourSystem.Business.ModuleA.IPaymentGateway;
import TourSystem.Business.ModuleA.PaymentService;
import TourSystem.Business.ModuleA.TieredRefundPolicy;
import TourSystem.Data.AppConfig;
import TourSystem.Data.InMemoryRepository;
import TourSystem.Domain.Enums.ActiveStatus;
import TourSystem.Domain.Enums.PaymentMethod;
import TourSystem.Domain.Enums.PaymentType;
import TourSystem.Domain.Enums.TransactionStatus;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.Destination;
import TourSystem.Domain.ModuleA.PaymentTransaction;
import TourSystem.Domain.ModuleC.Customer;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.NotFoundException;
import TourSystem.Exceptions.PaymentException;
import TourSystem.Exceptions.ValidationException;

public final class ModuleAServiceTests {
    private static int passed;

    private ModuleAServiceTests() { }

    public static void main(String[] args) {
        testCustomerService();
        testDestinationService();
        testPaymentService();
        System.out.println("Passed " + passed + " Module A service assertions.");
    }

    private static void testCustomerService() {
        InMemoryRepository<Customer> customerRepo = new InMemoryRepository<>();
        InMemoryRepository<Booking> bookingRepo = new InMemoryRepository<>();
        CustomerService service = new CustomerService(customerRepo, new BookingQueryService(bookingRepo));
        Customer customer = customer("Linh Nguyen", "0900000001", "linh@example.com", "ID-001");

        same(customer, service.AddCustomer(customer), "AddCustomer returns the stored customer");
        eq(1, service.SearchCustomers("  LINH ").size(), "customer search ignores case and surrounding spaces");
        eq(1, service.SearchCustomers("ID-001").size(), "customer search includes identity number");
        eq(1, service.SearchCustomers("hanoi").size(), "customer search includes address");
        eq(1, service.SearchCustomers(null).size(), "blank customer search returns all customers");

        customer.setAddress("Da Nang");
        same(customer, service.UpdateCustomer(customer), "UpdateCustomer returns the updated customer");
        eq("Da Nang", service.SearchCustomers("da nang").get(0).getAddress(), "customer update is visible in search");

        assertThrows(BusinessRuleException.class,
                () -> service.AddCustomer(customer("Another Person", "0900000002", "LINH@example.com", "ID-002")),
                "duplicate customer email is rejected");
        assertThrows(BusinessRuleException.class,
                () -> service.AddCustomer(customer("Another Person", "0900000002", "other@example.com", "id-001")),
                "duplicate customer identity is rejected");
        assertThrows(NotFoundException.class,
                () -> service.UpdateCustomer(customer("Unknown", "0900000003", "unknown@example.com", "ID-003")),
                "updating a customer that is not stored is rejected");

        Booking firstBooking = new Booking(customer.getId(), "departure-1", 30);
        Booking otherBooking = new Booking("other-customer", "departure-2", 30);
        bookingRepo.Add(firstBooking);
        bookingRepo.Add(otherBooking);
        eq(List.of(firstBooking), service.GetBookingHistory(customer.getId()),
                "booking history contains only the selected customer's bookings");
        assertThrows(NotFoundException.class, () -> service.GetBookingHistory("missing-customer"),
                "booking history requires an existing customer");
    }

    private static void testDestinationService() {
        InMemoryRepository<Destination> destinationRepo = new InMemoryRepository<>();
        DestinationService service = new DestinationService(destinationRepo);
        Destination destination = new Destination("Ha Long Bay", "Vietnam", "Quang Ninh", "Coastal destination");

        same(destination, service.AddDestination(destination), "AddDestination returns the stored destination");
        eq(1, service.SearchDestinations("  VIETNAM ").size(), "destination search is case insensitive");
        eq(1, service.SearchDestinations("coastal").size(), "destination search includes description");
        eq(1, service.SearchDestinations(null).size(), "blank destination search returns all destinations");
        same(destination, service.GetDestinationById(destination.getId()), "destination can be fetched by id");

        destination.UpdateInfo("Ha Long Bay UNESCO", "Updated description");
        same(destination, service.UpdateDestination(destination), "UpdateDestination returns the updated destination");
        eq(1, service.SearchDestinations("unesco").size(), "destination update is visible in search");

        assertThrows(BusinessRuleException.class,
                () -> service.AddDestination(new Destination("ha long bay unesco", "VIETNAM", "Other", "Duplicate")),
                "duplicate destination name and country are rejected");
        assertThrows(NotFoundException.class, () -> service.UpdateDestination(
                        new Destination("Unknown", "Vietnam", "Region", "Description")),
                "updating a destination that is not stored is rejected");

        same(destination, service.DeactivateDestination(destination.getId()), "DeactivateDestination returns the destination");
        isFalse(destination.IsActive(), "deactivation updates destination status");
        assertThrows(NotFoundException.class, () -> service.GetDestinationById("missing-destination"),
                "unknown destination id is rejected");
    }

    private static void testPaymentService() {
        PaymentFixture fixture = new PaymentFixture(List.of(
                new AppConfig.RefundTier(0, 10),
                new AppConfig.RefundTier(7, 50),
                new AppConfig.RefundTier(14, 100)));
        Booking booking = fixture.createBooking("1000", 0.30);

        PaymentTransaction deposit = fixture.service.RecordDeposit(booking.getId(), money("300"), PaymentMethod.CARD);
        eq(TransactionStatus.SUCCESS, deposit.getStatus(), "successful gateway charge marks deposit successful");
        eq(money("300"), fixture.service.getPaidAmount(booking.getId()), "successful deposit is included in paid amount");
        eq(money("700"), fixture.service.GetAmountDue(booking.getId()), "amount due subtracts successful payments");

        PaymentTransaction additional = fixture.service.RecordAdditionalPayment(
                booking.getId(), money("700"), PaymentMethod.BANK_TRANSFER);
        eq(TransactionStatus.SUCCESS, additional.getStatus(), "additional payment succeeds through gateway");
        eq(money("0"), fixture.service.GetAmountDue(booking.getId()), "fully paid booking has no amount due");
        eq(2, fixture.service.GetPaymentHistory(booking.getId()).size(), "payment history includes deposit and additional payment");
        eq(2, fixture.service.getTransactions(new PaymentQueryCriteria(List.of(booking.getId()))).size(),
                "payment query filters by booking id");
        assertThrows(BusinessRuleException.class,
                () -> fixture.service.RecordAdditionalPayment(booking.getId(), money("1"), PaymentMethod.CARD),
                "additional payment cannot exceed amount due");
        assertThrows(BusinessRuleException.class,
                () -> fixture.service.RecordDeposit(booking.getId(), money("1"), PaymentMethod.CARD),
                "deposit cannot exceed the remaining deposit amount");

        LocalDateTime cancellation = LocalDateTime.of(2026, 1, 1, 12, 0);
        LocalDateTime departure = cancellation.plusDays(10);
        BigDecimal refunded = fixture.service.ProcessRefund(booking.getId(), cancellation, departure);
        eq(money("500"), refunded, "tiered refund selects the eligible configured percentage");
        eq(money("500"), fixture.service.getPaidAmount(booking.getId()), "successful refund reduces net paid amount");
        eq(0, fixture.service.ProcessRefund(booking.getId(), cancellation, departure).compareTo(BigDecimal.ZERO),
                "repeating the same refund policy does not refund twice");
        isTrue(fixture.gateway.refundCalls >= 2, "gateway receives refund attempts");

        PaymentFixture refundRetryFixture = new PaymentFixture(List.of(
                new AppConfig.RefundTier(0, 10),
                new AppConfig.RefundTier(7, 50),
                new AppConfig.RefundTier(14, 100)));
        Booking refundRetryBooking = refundRetryFixture.createBooking("500", 0.20);
        refundRetryFixture.service.RecordAdditionalPayment(refundRetryBooking.getId(), money("500"), PaymentMethod.CARD);
        refundRetryFixture.gateway.failNextRefund = true;
        assertThrows(PaymentException.class,
                () -> refundRetryFixture.service.ProcessRefund(refundRetryBooking.getId(), cancellation, departure),
                "failed refund with an outstanding amount is reported");
        eq(money("500"), refundRetryFixture.service.getPaidAmount(refundRetryBooking.getId()),
                "failed refund does not reduce paid amount");
        eq(money("250"), refundRetryFixture.service.ProcessRefund(refundRetryBooking.getId(), cancellation, departure),
                "a failed refund can be retried");

        PaymentFixture failedChargeFixture = new PaymentFixture(List.of(new AppConfig.RefundTier(0, 100)));
        Booking secondBooking = failedChargeFixture.createBooking("500", 0.20);
        failedChargeFixture.gateway.failNextCharge = true;
        PaymentTransaction failed = failedChargeFixture.service.RecordDeposit(
                secondBooking.getId(), money("100"), PaymentMethod.E_WALLET);
        eq(TransactionStatus.FAILED, failed.getStatus(), "declined charge is stored as failed");
        eq(money("0"), failedChargeFixture.service.getPaidAmount(secondBooking.getId()),
                "failed charge is excluded from paid amount");

        PaymentTransaction pending = failedChargeFixture.service.createTransaction(
                secondBooking.getId(), PaymentType.ADDITIONAL, money("50"), PaymentMethod.CARD);
        PaymentTransaction updated = failedChargeFixture.service.UpdatePaymentStatus(
                pending.getId(), TransactionStatus.SUCCESS, "provider-ref-1", null);
        eq(TransactionStatus.SUCCESS, updated.getStatus(), "payment status callback marks a pending transaction successful");
        eq("provider-ref-1", updated.getGatewayRef(), "payment status callback stores gateway reference");
        assertThrows(ValidationException.class,
                () -> failedChargeFixture.service.UpdatePaymentStatus(
                        failedChargeFixture.service.createTransaction(secondBooking.getId(), PaymentType.ADDITIONAL,
                                money("25"), PaymentMethod.CARD).getId(), TransactionStatus.SUCCESS),
                "success callback without a gateway reference is rejected");
    }

    private static Customer customer(String name, String phone, String email, String identityNo) {
        return new Customer(name, phone, email, LocalDateTime.of(1995, 4, 12, 0, 0),
                "Hanoi", identityNo, ActiveStatus.ACTIVE);
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value);
    }

    private static void isTrue(boolean value, String message) {
        if (!value) throw new AssertionError(message);
        passed++;
    }

    private static void isFalse(boolean value, String message) {
        isTrue(!value, message);
    }

    private static void eq(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " (expected: " + expected + ", actual: " + actual + ")");
        }
        passed++;
    }

    private static void same(Object expected, Object actual, String message) {
        if (expected != actual) throw new AssertionError(message);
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
            throw new AssertionError(message + " (expected " + expectedType.getSimpleName()
                    + ", got " + actual.getClass().getSimpleName() + ")", actual);
        }
        throw new AssertionError(message + " (expected " + expectedType.getSimpleName() + ")");
    }

    private static final class PaymentFixture {
        private final InMemoryRepository<PaymentTransaction> transactionRepo = new InMemoryRepository<>();
        private final InMemoryRepository<Booking> bookingRepo = new InMemoryRepository<>();
        private final FakePaymentGateway gateway = new FakePaymentGateway();
        private final PaymentService service;

        private PaymentFixture(List<AppConfig.RefundTier> tiers) {
            service = new PaymentService(transactionRepo, bookingRepo, gateway, new TieredRefundPolicy(tiers));
        }

        private Booking createBooking(String total, double depositRate) {
            Booking booking = new Booking("customer-1", "departure-1", 30);
            booking.ApplyPricing(money(total), depositRate);
            bookingRepo.Add(booking);
            return booking;
        }
    }

    private static final class FakePaymentGateway implements IPaymentGateway {
        private int chargeCalls;
        private int refundCalls;
        private boolean failNextCharge;
        private boolean failNextRefund;

        @Override
        public GatewayResult Charge(BigDecimal amount, PaymentMethod method) {
            chargeCalls++;
            if (failNextCharge) {
                failNextCharge = false;
                return GatewayResult.Failure("card declined");
            }
            return GatewayResult.Success("charge-ref-" + chargeCalls);
        }

        @Override
        public GatewayResult Refund(String gatewayRef, BigDecimal amount) {
            refundCalls++;
            if (failNextRefund) {
                failNextRefund = false;
                return GatewayResult.Failure("refund declined");
            }
            return GatewayResult.Success("refund-ref-" + refundCalls);
        }
    }
}
