package TourSystem.Business.ModuleA;

import TourSystem.Domain.ModuleA.BookingPassenger;
import TourSystem.Domain.ModuleA.Tour;
import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

public class StandardPricingStrategy implements IPricingStrategy {
    @Override
    public BigDecimal calculatePrice(Tour tour, List<BookingPassenger> passengers) {
        Objects.requireNonNull(tour, "tour");
        Objects.requireNonNull(passengers, "passengers");
        if (passengers.isEmpty()) throw new IllegalArgumentException("Booking phải có ít nhất một hành khách");
        if (passengers.stream().anyMatch(Objects::isNull))
            throw new IllegalArgumentException("Danh sách hành khách không được có phần tử null");
        return tour.getBasePrice().multiply(BigDecimal.valueOf(passengers.size()));
    }
}
