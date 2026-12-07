package TourSystem.Domain.ModuleD;

import java.math.BigDecimal;

public class RevenueLine {
    private final String TourId;
    private final BigDecimal BookingValue;
    private final BigDecimal CollectedAmount;
    private final BigDecimal RefundedAmount;
    public RevenueLine(String tourId, BigDecimal bookingValue, BigDecimal collectedAmount, BigDecimal refundedAmount) {
        TourId = tourId; BookingValue = nz(bookingValue); CollectedAmount = nz(collectedAmount); RefundedAmount = nz(refundedAmount);
    }
    private static BigDecimal nz(BigDecimal x) { return x == null ? BigDecimal.ZERO : x; }
    public String getTourId() { return TourId; }
    public BigDecimal getBookingValue() { return BookingValue; }
    public BigDecimal getCollectedAmount() { return CollectedAmount; }
    public BigDecimal getRefundedAmount() { return RefundedAmount; }
    public BigDecimal netCollected() { return CollectedAmount.subtract(RefundedAmount); }
}
