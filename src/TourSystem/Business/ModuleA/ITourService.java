package TourSystem.Business.ModuleA;

import java.math.BigDecimal;
import java.util.List;

import TourSystem.Domain.ModuleA.ItineraryDay;
import TourSystem.Domain.ModuleA.Tour;

public interface ITourService {
    Tour AddTour(Tour tour);
    Tour UpdateTour(Tour tour);
    Tour DiscontinueTour(String id);
    List<Tour> SearchTours(String criteria);
    Tour AssignDestinations(String tourId, List<String> destinationIds);
    Tour AddItineraryDay(String tourId, ItineraryDay day);
    Tour UpdateItineraryDay(String tourId, ItineraryDay day);
    Tour RemoveItineraryDay(String tourId, int dayNo);
    Tour SetPricingAndCapacity(String id, BigDecimal price, int capacity);
}
