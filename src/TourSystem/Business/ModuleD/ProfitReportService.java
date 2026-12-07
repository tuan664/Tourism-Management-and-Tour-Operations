package TourSystem.Business.ModuleD;

import TourSystem.Business.Contracts.*;
import TourSystem.Domain.Enums.CostType;
import TourSystem.Domain.Enums.PaymentType;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.PaymentTransaction;
import TourSystem.Domain.ModuleB.ServiceCostEntry;
import TourSystem.Domain.ModuleD.*;
import java.math.BigDecimal;
import java.util.*;

public class ProfitReportService implements IReportGenerator {
    private final IServiceCostQueryService costQuery;
    private final IPaymentQueryService paymentQuery;
    private final IBookingQueryService bookingQuery;
    private final IAuthorizationService authorization;
    public ProfitReportService(IServiceCostQueryService costQuery, IPaymentQueryService paymentQuery, IBookingQueryService bookingQuery, IAuthorizationService authorization) {
        this.costQuery = costQuery; this.paymentQuery = paymentQuery; this.bookingQuery = bookingQuery; this.authorization = java.util.Objects.requireNonNull(authorization);
    }
    @Override public ProfitReport generate(ReportCriteria criteria) {
        if (criteria == null || criteria.getDepartureId() == null) throw new IllegalArgumentException("Báo cáo lợi nhuận cần DepartureId");
        return generateDepartureProfitReport(criteria);
    }
    public ProfitReport generateDepartureProfitReport(ReportCriteria criteria) {
        authorization.ensurePermission("REPORT_VIEW");
        if (criteria == null || criteria.getDepartureId() == null) throw new IllegalArgumentException("Báo cáo lợi nhuận cần DepartureId");
        criteria.validate();
        List<Booking> bookings = bookingQuery.getBookings(new BookingQueryCriteria(criteria.getFromDate(), criteria.getToDate(), criteria.getTourId(), criteria.getDepartureId()));
        List<Booking> selected = bookings.stream().filter(b -> b != null && criteria.getDepartureId().equals(b.getDepartureId()))
                .filter(b -> (criteria.getFromDate() == null || !b.getCreatedAt().toLocalDate().isBefore(criteria.getFromDate()))
                        && (criteria.getToDate() == null || !b.getCreatedAt().toLocalDate().isAfter(criteria.getToDate())))
                .collect(java.util.stream.Collectors.collectingAndThen(
                        java.util.stream.Collectors.toMap(Booking::getId, b -> b, (first, ignored) -> first, LinkedHashMap::new),
                        map -> new ArrayList<>(map.values())));
        Set<String> bookingIds = new HashSet<>(); selected.forEach(b -> bookingIds.add(b.getId()));
        BigDecimal collected = BigDecimal.ZERO, refunded = BigDecimal.ZERO;
        for (PaymentTransaction tx : paymentQuery.getTransactions(new PaymentQueryCriteria(new ArrayList<>(bookingIds)))) {
            if (tx == null || !tx.IsSuccess()) continue;
            if (tx.getType() == PaymentType.REFUND) refunded = refunded.add(tx.getAmount());
            else if (tx.getType() == PaymentType.DEPOSIT || tx.getType() == PaymentType.ADDITIONAL) collected = collected.add(tx.getAmount());
        }
        List<ServiceCostEntry> entries = costQuery.getCostEntries(criteria.getDepartureId());
        Map<CostType, BigDecimal> byType = new EnumMap<>(CostType.class);
        for (CostType type : CostType.values()) byType.put(type, BigDecimal.ZERO);
        Map<String, List<ServiceCostEntry>> byReservation = new LinkedHashMap<>();
        for (ServiceCostEntry entry : entries) {
            if (entry == null) continue;
            byReservation.computeIfAbsent(entry.getReservationId(), ignored -> new ArrayList<>()).add(entry);
        }
        BigDecimal totalServiceCost = BigDecimal.ZERO;
        for (List<ServiceCostEntry> reservationEntries : byReservation.values()) {
            boolean hasActual = reservationEntries.stream().anyMatch(e -> e.getType() == CostType.ACTUAL);
            for (ServiceCostEntry entry : reservationEntries) {
                CostType type = entry.getType();
                boolean include = switch (type) {
                    case ESTIMATED -> !hasActual;
                    case ACTUAL, ADJUSTMENT, CANCEL_FEE, REFUND -> true;
                };
                if (include) byType.merge(type, entry.getAmount(), BigDecimal::add);
            }
            totalServiceCost = totalServiceCost.add(TourSystem.Domain.ModuleB.ServiceReservation.calculateTotalCost(reservationEntries));
        }
        BigDecimal netRevenue = collected.subtract(refunded);
        return new ProfitReport(criteria, criteria.getDepartureId(), byType, totalServiceCost, netRevenue);
    }
}
