package TourSystem.Business.ModuleA;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import TourSystem.Business.Contracts.IDepartureEventListener;
import TourSystem.Business.Contracts.IDepartureQueryService;
import TourSystem.Domain.Enums.BookingStatus;
import TourSystem.Domain.ModuleA.Booking;

/** Handles booking-side effects when a departure is cancelled, postponed, or completed. */
public class BookingDepartureListener implements IDepartureEventListener {
    private final IBookingService bookingService;
    private final IPaymentService paymentService;
    private final IDepartureQueryService departureQuery;

    public BookingDepartureListener(IBookingService bookingService,
                                   IPaymentService paymentService,
                                   IDepartureQueryService departureQuery) {
        this.bookingService = Objects.requireNonNull(bookingService, "bookingService");
        this.paymentService = Objects.requireNonNull(paymentService, "paymentService");
        this.departureQuery = Objects.requireNonNull(departureQuery, "departureQuery");
    }

    @Override
    public void onDepartureCancelled(String departureId, String reason) {
        LocalDate startDate = departureQuery.getDeparture(departureId).getStartDate();
        cancelAndRefund(departureId, reason == null || reason.isBlank()
                ? "Chuyến khởi hành đã bị hủy" : reason, startDate);
    }

    @Override
    public void onDeparturePostponed(String departureId, LocalDate newStart, LocalDate newEnd) {
        Objects.requireNonNull(newEnd, "newEnd");
        cancelAndRefund(departureId, "Chuyến khởi hành bị hoãn; booking được hủy và hoàn tiền", newStart);
    }

    @Override
    public void onDepartureCompleted(String departureId) {
        bookingService.CompleteBookingsByDeparture(departureId);
    }

    private void cancelAndRefund(String departureId, String reason, LocalDate startDate) {
        Objects.requireNonNull(startDate, "startDate");
        List<Booking> bookings = bookingService.GetBookingsByDeparture(departureId);
        LocalDateTime cancellationTime = LocalDateTime.now();
        LocalDateTime departureTime = startDate.atStartOfDay();
        FullRefundPolicy fullRefundPolicy = new FullRefundPolicy();
        RuntimeException failure = null;

        for (Booking booking : bookings) {
            if (booking.getStatus() == BookingStatus.COMPLETED) continue;
            try {
                if (booking.getStatus() == BookingStatus.PENDING || booking.getStatus() == BookingStatus.CONFIRMED) {
                    bookingService.CancelBooking(booking.getId(), booking.getCustomerId(), reason);
                }
                paymentService.ProcessRefund(booking.getId(), cancellationTime, departureTime, fullRefundPolicy);
            } catch (RuntimeException ex) {
                if (failure == null) failure = new IllegalStateException(
                        "Không thể xử lý đầy đủ booking và hoàn tiền cho chuyến khởi hành " + departureId);
                failure.addSuppressed(ex);
            }
        }

        if (failure != null) throw failure;
    }
}
