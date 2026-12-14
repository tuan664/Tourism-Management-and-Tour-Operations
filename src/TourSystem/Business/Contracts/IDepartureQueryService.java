package TourSystem.Business.Contracts;

import TourSystem.Domain.ModuleB.TourDeparture;
import java.util.List;



public interface IDepartureQueryService {
    TourDeparture getDeparture(String departureId);
    int getAvailableSeats(String departureId);
    boolean isOpenForBooking(String departureId);

    /** Public catalog view used by customer booking screens. */
    default List<TourDeparture> getOpenDepartures() { return List.of(); }
}
