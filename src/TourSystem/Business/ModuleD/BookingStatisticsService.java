package TourSystem.Business.ModuleD;

import TourSystem.Business.Contracts.BookingQueryCriteria;
import TourSystem.Business.Contracts.IAuthorizationService;
import TourSystem.Business.Contracts.IBookingQueryService;
import TourSystem.Domain.Enums.BookingStatus;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleD.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

public class BookingStatisticsService implements IReportGenerator {
    private final IBookingQueryService bookingQuery;
    private final IAuthorizationService authorization;
    public BookingStatisticsService(IBookingQueryService bookingQuery, IAuthorizationService authorization) { this.bookingQuery = bookingQuery; this.authorization = java.util.Objects.requireNonNull(authorization); }
    @Override public BookingStatisticsReport generate(ReportCriteria criteria) { return generateBookingStatistics(criteria); }
    public BookingStatisticsReport generateBookingStatistics(ReportCriteria criteria) {
        authorization.ensurePermission("REPORT_VIEW");
        if (criteria == null) throw new IllegalArgumentException("ReportCriteria không được null"); criteria.validate();
        List<Booking> bookings = bookingQuery.getBookings(new BookingQueryCriteria(criteria.getFromDate(), criteria.getToDate(), criteria.getTourId(), criteria.getDepartureId()));
        Map<String, Booking> distinct = new LinkedHashMap<>();
        for (Booking booking : bookings) if (booking != null) distinct.putIfAbsent(booking.getId(), booking);
        List<Booking> valid = distinct.values().stream()
                .filter(b -> (criteria.getFromDate() == null || !b.getCreatedAt().toLocalDate().isBefore(criteria.getFromDate()))
                        && (criteria.getToDate() == null || !b.getCreatedAt().toLocalDate().isAfter(criteria.getToDate())))
                .filter(b -> b.getStatus() != BookingStatus.PENDING || b.IsHoldingSeats()).toList();
        Map<BookingStatus, int[]> counts = new EnumMap<>(BookingStatus.class);
        for (BookingStatus status : BookingStatus.values()) counts.put(status, new int[2]);
        int passengers = 0;
        for (Booking b : valid) {
            int[] row = counts.get(b.getStatus()); row[0]++; row[1] += b.getPassengers().size();
            passengers += b.getPassengers().size();
        }
        int total = valid.size();
        List<StatusStat> items = new ArrayList<>();
        for (BookingStatus status : BookingStatus.values()) {
            int[] row = counts.get(status);
            BigDecimal ratio = total == 0 ? BigDecimal.ZERO : BigDecimal.valueOf(row[0] * 100L).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
            items.add(new StatusStat(status, row[0], row[1], ratio));
        }
        return new BookingStatisticsReport(criteria, items, total, passengers);
    }
}
