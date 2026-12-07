package TourSystem.Domain.ModuleB;

import java.math.BigDecimal;

public class TransportService extends TravelService {
    private final String TransportType;
    private final String Route;
    private final int SeatCapacity;
    public TransportService(String name, String partnerId, BigDecimal unitPrice, String description, boolean available,
                            String transportType, String route, int seatCapacity) {
        super(name, partnerId, unitPrice, description, available);
        if (transportType == null || transportType.isBlank() || seatCapacity <= 0) throw new IllegalArgumentException("Thông tin vận chuyển không hợp lệ");
        TransportType = transportType.trim(); Route = route == null ? "" : route.trim(); SeatCapacity = seatCapacity;
    }
    public String getTransportType() { return TransportType; }
    public String getRoute() { return Route; }
    public int getSeatCapacity() { return SeatCapacity; }
    @Override public BigDecimal calculateCost(int trips, int days) { return cost(trips, days); }
    @Override public boolean validateRequest(int seats, int days) { return isAvailable() && seats > 0 && seats <= SeatCapacity && days > 0; }
}
