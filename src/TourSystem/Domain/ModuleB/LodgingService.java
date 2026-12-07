package TourSystem.Domain.ModuleB;

import java.math.BigDecimal;

public class LodgingService extends TravelService {
    private final String RoomType;
    private final int Stars;
    private final int MaxGuestsPerRoom;
    public LodgingService(String name, String partnerId, BigDecimal unitPrice, String description, boolean available,
                          String roomType, int stars, int maxGuestsPerRoom) {
        super(name, partnerId, unitPrice, description, available);
        if (roomType == null || roomType.isBlank() || stars < 1 || stars > 5 || maxGuestsPerRoom < 1) throw new IllegalArgumentException("Thông tin lưu trú không hợp lệ");
        RoomType = roomType.trim(); Stars = stars; MaxGuestsPerRoom = maxGuestsPerRoom;
    }
    public String getRoomType() { return RoomType; }
    public int getStars() { return Stars; }
    public int getMaxGuestsPerRoom() { return MaxGuestsPerRoom; }
    @Override public BigDecimal calculateCost(int rooms, int nights) { return cost(rooms, nights); }
    @Override public boolean validateRequest(int rooms, int nights) { return isAvailable() && rooms > 0 && nights > 0; }
}
