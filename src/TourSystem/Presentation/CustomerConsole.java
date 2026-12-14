package TourSystem.Presentation;

import TourSystem.Business.ModuleA.IBookingService;
import TourSystem.Business.ModuleA.ICustomerService;
import TourSystem.Business.ModuleA.IPaymentService;
import TourSystem.Business.ModuleA.ITourService;
import TourSystem.Domain.Enums.PassengerType;
import TourSystem.Domain.Enums.PaymentMethod;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.BookingPassenger;
import TourSystem.Domain.ModuleA.PaymentTransaction;
import TourSystem.Domain.ModuleA.Tour;
import TourSystem.Domain.ModuleC.UserAccount;
import TourSystem.Domain.Enums.BookingStatus;
import TourSystem.Exceptions.AuthorizationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CustomerConsole {
    private final ConsoleIO io;
    private final UserAccount userAccount;
    private final ITourService tourService;
    private final IBookingService bookingService;
    private final IPaymentService paymentService;
    private final ICustomerService customerService;

    public CustomerConsole(ConsoleIO io, UserAccount userAccount, ITourService tourService,
                           IBookingService bookingService, IPaymentService paymentService,
                           ICustomerService customerService) {
        this.io = io;
        this.userAccount = userAccount;
        this.tourService = tourService;
        this.bookingService = bookingService;
        this.paymentService = paymentService;
        this.customerService = customerService;
    }

    public void showMenu() {
        while (true) {
            System.out.println("\n=== MENU KHÁCH HÀNG ===");
            System.out.println("1. Tìm kiếm tour");
            System.out.println("2. Đặt tour");
            System.out.println("3. Thanh toán tiền cọc");
            System.out.println("4. Hủy booking");
            System.out.println("5. Lịch sử booking");
            System.out.println("0. Đăng xuất");

            switch (io.readInt("Chọn: ")) {
                case 1 -> searchTours();
                case 2 -> createBooking();
                case 3 -> payDeposit();
                case 4 -> cancelBooking();
                case 5 -> viewHistory();
                case 0 -> { return; }
                default -> System.out.println("Lựa chọn không hợp lệ.");
            }
        }
    }

    public void searchTours() {
        String keywords = io.readLine("Từ khóa (mã hoặc tên tour): ");
        try {
            List<Tour> results = tourService.SearchTours(keywords);
            if (results.isEmpty()) {
                System.out.println("Không tìm thấy tour.");
                return;
            }

            results.forEach(tour -> System.out.printf("[%s] %s — %s VND%n",
                    tour.getId(), tour.getName(), tour.getBasePrice().toPlainString()));
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    public void createBooking() {
        String customerId = currentCustomerId();
        if (customerId == null) return;

        String departureId = io.readLine("Mã lịch khởi hành: ");
        int passengerCount = io.readInt("Số hành khách: ");
        if (passengerCount < 1) {
            System.out.println("Booking phải có ít nhất một hành khách.");
            return;
        }

        List<BookingPassenger> passengers = new ArrayList<>();
        try {
            for (int i = 1; i <= passengerCount; i++) {
                System.out.printf("-- Hành khách %d --%n", i);
                String fullName = io.readLine("Họ tên: ");
                LocalDate dateOfBirth = readDate("Ngày sinh (yyyy-MM-dd): ");
                String identityNo = io.readLine("Số định danh (có thể bỏ trống): ");
                PassengerType type = readEnum(PassengerType.class, "Loại khách (ADULT/CHILD/INFANT): ");
                String specialRequest = io.readLine("Yêu cầu đặc biệt (có thể bỏ trống): ");
                passengers.add(new BookingPassenger(fullName, dateOfBirth.atStartOfDay(), identityNo,
                        type, specialRequest));
            }

            Booking booking = bookingService.CreateBooking(customerId, departureId, passengers);
            System.out.printf("Đã tạo booking %s (%s). Tổng tiền: %s VND; tiền cọc: %s VND.%n",
                    booking.getBookingCode(), booking.getId(), booking.getTotalAmount().toPlainString(),
                    booking.getDepositRequired().toPlainString());
            System.out.printf("Thời hạn giữ chỗ: %s%n", booking.getSeatHoldExpiresAt());
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    public void payDeposit() {
        String customerId = currentCustomerId();
        if (customerId == null) return;

        try {
            Booking booking = bookingService.GetBooking(io.readLine("Mã booking: "));
            ensureOwnsBooking(booking, customerId);
            System.out.printf("Tiền cọc yêu cầu: %s VND; tổng tiền còn phải trả: %s VND.%n",
                    booking.getDepositRequired().toPlainString(),
                    paymentService.GetAmountDue(booking.getId()).toPlainString());

            BigDecimal amount = new BigDecimal(io.readLine("Số tiền đặt cọc: "));
            PaymentMethod method = readEnum(PaymentMethod.class,
                    "Phương thức (CARD/BANK_TRANSFER/E_WALLET): ");
            PaymentTransaction transaction = paymentService.RecordDeposit(booking.getId(), amount, method);
            System.out.printf("Giao dịch %s: %s (%s).%n", transaction.getId(), transaction.getStatus(),
                    transaction.getFailureReason() == null ? "" : transaction.getFailureReason());
            if (transaction.IsSuccess() && booking.getStatus() == BookingStatus.PENDING) {
                BigDecimal paidAmount = paymentService.GetPaymentHistory(booking.getId()).stream()
                        .filter(PaymentTransaction::IsSuccess)
                        .map(PaymentTransaction::SignedAmount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
                if (paidAmount.compareTo(booking.getDepositRequired()) >= 0) {
                    Booking confirmed = bookingService.ConfirmBooking(booking.getId());
                    System.out.printf("Đã xác nhận booking %s.%n", confirmed.getBookingCode());
                } else {
                    System.out.printf("Còn thiếu %s VND để đủ tiền cọc.%n",
                            booking.getDepositRequired().subtract(paidAmount).max(BigDecimal.ZERO).toPlainString());
                }
            }
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    public void cancelBooking() {
        String customerId = currentCustomerId();
        if (customerId == null) return;

        try {
            String bookingId = io.readLine("Mã booking: ");
            Booking booking = bookingService.GetBooking(bookingId);
            ensureOwnsBooking(booking, customerId);
            System.out.printf("Booking %s đang ở trạng thái %s.%n", booking.getBookingCode(), booking.getStatus());
            if (!io.confirm("Bạn có chắc muốn hủy booking này?")) return;

            String reason = io.readLine("Lý do hủy: ");
            bookingService.CancelBooking(bookingId, customerId, reason);
            System.out.println("Đã hủy booking.");
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    public void viewHistory() {
        String customerId = currentCustomerId();
        if (customerId == null) return;

        try {
            List<Booking> bookings = customerService.GetBookingHistory(customerId);
            if (bookings.isEmpty()) {
                System.out.println("Bạn chưa có booking nào.");
                return;
            }
            bookings.forEach(booking -> System.out.printf(
                    "[%s] %s | lịch khởi hành: %s | %s | khách: %d | tổng: %s VND | cọc: %s VND%n",
                    booking.getId(), booking.getBookingCode(), booking.getDepartureId(), booking.getStatus(),
                    booking.getPassengerCount(), booking.getTotalAmount().toPlainString(),
                    booking.getDepositRequired().toPlainString()));
        } catch (RuntimeException e) {
            showError(e);
        }
    }

    private String currentCustomerId() {
        String customerId = userAccount == null ? null : userAccount.getPersonId();
        if (customerId == null || customerId.isBlank()) {
            System.out.println("Tài khoản chưa được liên kết với hồ sơ khách hàng.");
            return null;
        }
        return customerId;
    }

    private static void ensureOwnsBooking(Booking booking, String customerId) {
        if (!booking.getCustomerId().equals(customerId)) {
            throw new AuthorizationException("Bạn không có quyền thao tác trên booking này.");
        }
    }

    private LocalDate readDate(String prompt) {
        while (true) {
            String value = io.readLine(prompt);
            try {
                return LocalDate.parse(value);
            } catch (DateTimeParseException e) {
                System.out.println("Ngày phải có định dạng yyyy-MM-dd.");
            }
        }
    }

    private <E extends Enum<E>> E readEnum(Class<E> enumType, String prompt) {
        while (true) {
            try {
                return Enum.valueOf(enumType, io.readLine(prompt).trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                System.out.println("Giá trị không hợp lệ. Các lựa chọn: "
                        + String.join(", ", java.util.Arrays.stream(enumType.getEnumConstants())
                                .map(Enum::name).toList()));
            }
        }
    }

    private static void showError(RuntimeException e) {
        System.out.println("Thao tác thất bại: " + (e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage()));
    }
}
