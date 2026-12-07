package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Enums.VehicleType;
import java.math.BigDecimal;

public class ServiceDto {
    public enum Kind { LODGING, MEAL, TRANSPORT }
    private final Kind kind;
    private final String name;
    private final String partnerId;
    private final BigDecimal unitPrice;
    private final String description;
    private final boolean available;
    private final String detail1;
    private final String detail2;
    private final int number1;
    private final int number2;

    private ServiceDto(Kind kind, String name, String partnerId, BigDecimal unitPrice, String description,
                       boolean available, String detail1, String detail2, int number1, int number2) {
        this.kind = kind; this.name = name; this.partnerId = partnerId; this.unitPrice = unitPrice;
        this.description = description; this.available = available; this.detail1 = detail1; this.detail2 = detail2;
        this.number1 = number1; this.number2 = number2;
    }
    public static ServiceDto lodging(String name, String partnerId, BigDecimal price, String description,
                                     boolean available, String roomType, int stars, int maxGuestsPerRoom) {
        return new ServiceDto(Kind.LODGING, name, partnerId, price, description, available, roomType, "", stars, maxGuestsPerRoom);
    }
    public static ServiceDto meal(String name, String partnerId, BigDecimal price, String description,
                                  boolean available, String mealType, String menu) {
        return new ServiceDto(Kind.MEAL, name, partnerId, price, description, available, mealType, menu, 0, 0);
    }
    public static ServiceDto transport(String name, String partnerId, BigDecimal price, String description,
                                       boolean available, String transportType, String route, int seatCapacity) {
        return new ServiceDto(Kind.TRANSPORT, name, partnerId, price, description, available, transportType, route, seatCapacity, 0);
    }
    public Kind getKind() { return kind; }
    public String getName() { return name; }
    public String getPartnerId() { return partnerId; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public String getDescription() { return description; }
    public boolean isAvailable() { return available; }
    public String getDetail1() { return detail1; }
    public String getDetail2() { return detail2; }
    public int getNumber1() { return number1; }
    public int getNumber2() { return number2; }
}
