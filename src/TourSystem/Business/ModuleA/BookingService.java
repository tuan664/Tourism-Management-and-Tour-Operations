package TourSystem.Business.ModuleA;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import TourSystem.Business.Contracts.IDepartureQueryService;
import TourSystem.Business.Contracts.IPaymentQueryService;
import TourSystem.Data.AppConfig;
import TourSystem.Data.IRepository;
import TourSystem.Domain.Common.Validators;
import TourSystem.Domain.Enums.BookingStatus;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.BookingPassenger;
import TourSystem.Domain.ModuleA.Tour;
import TourSystem.Exceptions.AuthorizationException;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.InsufficientCapacityException;
import TourSystem.Exceptions.ValidationException;

public class BookingService implements IBookingService {
    private final IRepository<Booking> bookingRepo;
    private final IRepository<Tour> tourRepo;
    private final IDepartureQueryService departureQuery;
    private final IPaymentQueryService paymentQuery;
    private final IPricingStrategy pricing;
    private final AppConfig config;
    private final Clock clock;

    public BookingService(IRepository<Booking> bookingRepo, IRepository<Tour> tourRepo,
                          IDepartureQueryService departureQuery, IPaymentQueryService paymentQuery,
                          IPricingStrategy pricing, AppConfig config) {
        this(bookingRepo, tourRepo, departureQuery, paymentQuery, pricing, config, Clock.systemDefaultZone());
    }

    /** Constructor có Clock để test được tình huống hết hạn giữ chỗ. */
    public BookingService(IRepository<Booking> bookingRepo, IRepository<Tour> tourRepo,
                          IDepartureQueryService departureQuery, IPaymentQueryService paymentQuery,
                          IPricingStrategy pricing, AppConfig config, Clock clock) {
        this.bookingRepo = java.util.Objects.requireNonNull(bookingRepo, "bookingRepo");
        this.tourRepo = java.util.Objects.requireNonNull(tourRepo, "tourRepo");
        this.departureQuery = java.util.Objects.requireNonNull(departureQuery, "departureQuery");
        this.paymentQuery = java.util.Objects.requireNonNull(paymentQuery, "paymentQuery");
        this.pricing = java.util.Objects.requireNonNull(pricing, "pricing");
        this.config = java.util.Objects.requireNonNull(config, "config");
        this.clock = java.util.Objects.requireNonNull(clock, "clock");
    }

    private LocalDateTime now() { return LocalDateTime.now(clock); }

    /** BR01, BR18: kiểm tra chuyến, tour, số chỗ; tạo booking PENDING và giữ chỗ tạm thời. */
    @Override
    public Booking CreateBooking(String customerId, String departureId, List<BookingPassenger> passengers) {
        customerId = Validators.requireText(customerId, "Mã khách hàng");
        departureId = Validators.requireText(departureId, "Mã lịch khởi hành");
        if (passengers == null || passengers.isEmpty())
            throw new ValidationException("Booking phải có ít nhất một hành khách");

        ReleaseExpiredHolds();   // giải phóng chỗ của booking quá hạn trước khi đếm chỗ trống

        String tourId = departureQuery.getDeparture(departureId).getTourId();
        if (!departureQuery.isOpenForBooking(departureId))
            throw new BusinessRuleException("Lịch khởi hành không còn nhận booking");

        Tour tour = tourRepo.GetById(tourId);
        if (!tour.IsBookable())
            throw new BusinessRuleException("Tour đã ngừng kinh doanh");

        ValidateSeatAvailability(departureId, passengers.size());

        Booking booking = new Booking(customerId, departureId, config.getSeatHoldMinutes());
        for (BookingPassenger p : passengers) booking.AddPassenger(p);
        BigDecimal total = pricing.calculatePrice(tour, booking.getPassengers());
        booking.ApplyPricing(total, config.getDepositRate());

        bookingRepo.Add(booking);
        return booking;
    }

    /** BR02: chỉ xác nhận khi tiền đặt cọc thành công đã đủ. */
    @Override
    public Booking ConfirmBooking(String bookingId) {
        bookingId = Validators.requireText(bookingId, "Mã booking");
        ReleaseExpiredHolds();
        Booking booking = bookingRepo.GetById(bookingId);
        BigDecimal paid = paymentQuery.getPaidAmount(bookingId);
        if (paid.compareTo(booking.getDepositRequired()) < 0)
            throw new BusinessRuleException("Chưa đặt cọc đủ: cần " + booking.getDepositRequired()
                    + ", đã thu " + paid);
        booking.Confirm();
        bookingRepo.Update(booking);
        return booking;
    }

    /** BR03: chốt danh sách khách (chỉ khi booking đã CONFIRMED). */
    @Override
    public Booking FinalizePassengerList(String bookingId) {
        bookingId = Validators.requireText(bookingId, "Mã booking");
        Booking booking = bookingRepo.GetById(bookingId);
        booking.FinalizePassengerList();
        bookingRepo.Update(booking);
        return booking;
    }

    /** Gọi khi chuyến hoàn thành: chuyển các booking CONFIRMED sang COMPLETED. */
    @Override
    public int CompleteBookingsByDeparture(String departureId) {
        departureId = Validators.requireText(departureId, "Mã lịch khởi hành");
        String normalizedDepartureId = departureId;
        int count = 0;
        List<Booking> confirmed = bookingRepo.Find(x -> x.getDepartureId().equals(normalizedDepartureId)
                && x.getStatus() == BookingStatus.CONFIRMED);
        for (Booking b : confirmed) {
            b.complete();
            bookingRepo.Update(b);
            count++;
        }
        return count;
    }

    /** BR18: hủy các booking PENDING quá hạn giữ chỗ. Trả về số booking đã hủy. */
    @Override
    public int ReleaseExpiredHolds() {
        LocalDateTime current = now();
        int count = 0;
        for (Booking b : bookingRepo.Find(x -> x.IsHoldingExpired(current))) {
            b.Cancel("Hết hạn giữ chỗ");
            bookingRepo.Update(b);
            count++;
        }
        return count;
    }

    @Override
    public Booking GetBooking(String bookingId) {
        return bookingRepo.GetById(Validators.requireText(bookingId, "Mã booking"));
    }

    @Override
    public List<Booking> GetBookingsByCustomer(String customerId) {
        customerId = Validators.requireText(customerId, "Mã khách hàng");
        String normalizedCustomerId = customerId;
        return bookingRepo.Find(b -> b.getCustomerId().equals(normalizedCustomerId));
    }

    @Override
    public List<Booking> GetBookingsByDeparture(String departureId) {
        String normalizedDepartureId = Validators.requireText(departureId, "Mã lịch khởi hành");
        return bookingRepo.Find(booking -> booking.getDepartureId().equals(normalizedDepartureId));
    }

    @Override
    public Booking CancelBooking(String bookingId, String customerId, String reason) {
        bookingId = Validators.requireText(bookingId, "Mã booking");
        customerId = Validators.requireText(customerId, "Mã khách hàng");
        Booking booking = bookingRepo.GetById(bookingId);
        if (!booking.getCustomerId().equals(customerId))
            throw new AuthorizationException("Khách hàng không được phép hủy booking này");
        booking.Cancel(reason);
        bookingRepo.Update(booking);
        return booking;
    }

    @Override
    public int CancelBookingsByDeparture(String departureId, String reason) {
        departureId = Validators.requireText(departureId, "Mã lịch khởi hành");
        reason = Validators.requireText(reason, "Lý do hủy");
        String normalizedDepartureId = departureId;
        int count = 0;
        for (Booking booking : bookingRepo.Find(b -> b.getDepartureId().equals(normalizedDepartureId)
                && (b.getStatus() == BookingStatus.PENDING || b.getStatus() == BookingStatus.CONFIRMED))) {
            booking.Cancel(reason);
            bookingRepo.Update(booking);
            count++;
        }
        return count;
    }

    private void ValidateSeatAvailability(String departureId, int needed) {
        int available = departureQuery.getAvailableSeats(departureId);
        if (needed > available)
            throw new InsufficientCapacityException("Chỉ còn " + available + " chỗ, cần " + needed);
    }
}
 