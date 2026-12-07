package TourSystem.Domain.ModuleB;

import java.math.BigDecimal;

public class MealService extends TravelService {
    private final String MealType;
    private String MenuDescription;
    public MealService(String name, String partnerId, BigDecimal unitPrice, String description, boolean available,
                       String mealType, String menuDescription) {
        super(name, partnerId, unitPrice, description, available);
        if (mealType == null || mealType.isBlank()) throw new IllegalArgumentException("Loại bữa ăn không được để trống");
        MealType = mealType.trim(); MenuDescription = menuDescription == null ? "" : menuDescription.trim();
    }
    public String getMealType() { return MealType; }
    public String getMenuDescription() { return MenuDescription; }
    public void setMenuDescription(String value) { MenuDescription = value == null ? "" : value.trim(); touch(); }
    @Override public BigDecimal calculateCost(int meals, int days) { return cost(meals, days); }
    @Override public boolean validateRequest(int meals, int days) { return isAvailable() && meals > 0 && days > 0; }
}
