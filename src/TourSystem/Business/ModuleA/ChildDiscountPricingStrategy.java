package TourSystem.Business.ModuleA;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import TourSystem.Domain.ModuleA.BookingPassenger;
import TourSystem.Domain.ModuleA.Tour;

public class ChildDiscountPricingStrategy implements  IPricingStrategy{
    private final BigDecimal childRate;
    private final BigDecimal infantRate;

    public ChildDiscountPricingStrategy(BigDecimal childRate, BigDecimal infantRate){
        this.childRate = childRate;
        this.infantRate = infantRate;
    }

    public ChildDiscountPricingStrategy(){
        this(new BigDecimal("0.75"), new BigDecimal("0.10"));
    }

    @Override
    public BigDecimal calculatePrice(Tour tour, List<BookingPassenger> passengers) {
        BigDecimal total = BigDecimal.ZERO;
        for (BookingPassenger p : passengers) {
            total = total.add(tour.getBasePrice().multiply(rateOf(p)));
        }
        return total.setScale(0, RoundingMode.HALF_UP);
    }

    private BigDecimal rateOf(BookingPassenger p) {
        return switch (p.getType()) {
            case CHILD -> childRate;
            case INFANT -> infantRate;
            default -> BigDecimal.ONE;
        };
    }
}
