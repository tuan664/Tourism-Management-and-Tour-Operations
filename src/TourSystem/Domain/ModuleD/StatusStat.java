package TourSystem.Domain.ModuleD;

import TourSystem.Domain.Enums.BookingStatus;
import java.math.BigDecimal;

public class StatusStat {
    private final BookingStatus Status;
    private final int BookingCount;
    private final int PassengerCount;
    private final BigDecimal Ratio;
    public StatusStat(BookingStatus status, int bookingCount, int passengerCount, BigDecimal ratio) {
        if (status == null || bookingCount < 0 || passengerCount < 0 || ratio == null) throw new IllegalArgumentException("Dòng thống kê không hợp lệ");
        Status = status; BookingCount = bookingCount; PassengerCount = passengerCount; Ratio = ratio;
    }
    public BookingStatus getStatus() { return Status; }
    public int getBookingCount() { return BookingCount; }
    public int getPassengerCount() { return PassengerCount; }
    public BigDecimal getRatio() { return Ratio; }
}
