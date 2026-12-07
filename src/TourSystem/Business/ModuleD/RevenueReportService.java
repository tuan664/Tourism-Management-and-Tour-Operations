package TourSystem.Business.ModuleD;

import TourSystem.Business.Contracts.*;
import TourSystem.Domain.Enums.BookingStatus;
import TourSystem.Domain.Enums.PaymentType;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.PaymentTransaction;
import TourSystem.Domain.ModuleB.TourDeparture;
import TourSystem.Domain.ModuleD.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

public class RevenueReportService implements IReportGenerator {
    private final IBookingQueryService bookingQuery;
    private final IPaymentQueryService paymentQuery;
    private final IDepartureQueryService departureQuery;
    private final IAuthorizationService authorization;
    public RevenueReportService(IBookingQueryService bookingQuery, IPaymentQueryService paymentQuery, IDepartureQueryService departureQuery, IAuthorizationService authorization) {
        this.bookingQuery = bookingQuery; this.paymentQuery = paymentQuery; this.departureQuery = departureQuery; this.authorization = java.util.Objects.requireNonNull(authorization);
    }
    @Override public RevenueReport generate(ReportCriteria criteria) { return generateRevenueReport(criteria); }
    public RevenueReport generateRevenueReport(ReportCriteria criteria) {
        authorization.ensurePermission("REPORT_VIEW");
        validate(criteria);
        List<Booking> bookings = selectedBookings(criteria);
        Map<String, Accumulator> byTour = new TreeMap<>();
        Set<String> bookingIds = new HashSet<>();
        for (Booking booking : bookings) {
            String tourId = tourIdOf(booking);
            Accumulator a = byTour.computeIfAbsent(tourId, ignored -> new Accumulator());
            bookingIds.add(booking.getId());
            if (booking.getStatus() == BookingStatus.CONFIRMED || booking.getStatus() == BookingStatus.COMPLETED) {
                a.bookingValue = a.bookingValue.add(booking.getTotalAmount());
            }
        }
        List<PaymentTransaction> transactions = paymentQuery.getTransactions(new PaymentQueryCriteria(new ArrayList<>(bookingIds)));
        for (PaymentTransaction tx : transactions) {
            if (tx == null || !tx.IsSuccess()) continue;
            String bookingId = tx.getBookingId();
            Booking booking = bookings.stream().filter(b -> b.getId().equals(bookingId)).findFirst().orElse(null);
            if (booking == null) continue;
            Accumulator a = byTour.computeIfAbsent(tourIdOf(booking), ignored -> new Accumulator());
            if (tx.getType() == PaymentType.REFUND) a.refunded = a.refunded.add(tx.getAmount());
            else if (tx.getType() == PaymentType.DEPOSIT || tx.getType() == PaymentType.ADDITIONAL) a.collected = a.collected.add(tx.getAmount());
        }
        List<RevenueLine> lines = byTour.entrySet().stream().map(e -> new RevenueLine(e.getKey(), e.getValue().bookingValue,
                e.getValue().collected, e.getValue().refunded)).toList();
        return new RevenueReport(criteria, lines);
    }
    private List<Booking> selectedBookings(ReportCriteria criteria) {
        BookingQueryCriteria q = new BookingQueryCriteria(criteria.getFromDate(), criteria.getToDate(), criteria.getTourId(), criteria.getDepartureId());
        List<Booking> result = bookingQuery.getBookings(q);
        Map<String, Booking> distinct = new LinkedHashMap<>();
        for (Booking booking : result) {
            if (booking == null) continue;
            if (!inRange(booking.getCreatedAt().toLocalDate(), criteria.getFromDate(), criteria.getToDate())) continue;
            if (criteria.getDepartureId() != null && !criteria.getDepartureId().equals(booking.getDepartureId())) continue;
            if (criteria.getTourId() != null && !criteria.getTourId().equals(tourIdOf(booking))) continue;
            distinct.putIfAbsent(booking.getId(), booking);
        }
        return new ArrayList<>(distinct.values());
    }
    private String tourIdOf(Booking booking) {
        TourDeparture departure = departureQuery.getDeparture(booking.getDepartureId());
        return departure.getTourId();
    }
    private static boolean inRange(LocalDate date, LocalDate from, LocalDate to) {
        return date != null && (from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to));
    }
    private static void validate(ReportCriteria criteria) { if (criteria == null) throw new IllegalArgumentException("ReportCriteria không được null"); criteria.validate(); }
    private static final class Accumulator { BigDecimal bookingValue = BigDecimal.ZERO; BigDecimal collected = BigDecimal.ZERO; BigDecimal refunded = BigDecimal.ZERO; }
}
