package TourSystem.Business.ModuleA;

import java.math.BigDecimal;
import java.util.List;

import TourSystem.Domain.ModuleA.BookingPassenger;
import TourSystem.Domain.ModuleA.Tour;

public interface IPricingStrategy {
    BigDecimal calculatePrice(Tour tour, List<BookingPassenger> passengers);
}