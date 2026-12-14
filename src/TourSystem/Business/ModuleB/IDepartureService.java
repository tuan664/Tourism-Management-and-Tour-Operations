package TourSystem.Business.ModuleB;

import TourSystem.Domain.ModuleB.TourDeparture;
import java.time.LocalDate;
import java.util.List;

public interface IDepartureService {
    TourDeparture createDeparture(TourDeparture departure);
    void updateDeparture(String departureId, LocalDate startDate, LocalDate endDate, int capacity);
    int getAvailableSeats(String departureId);
    boolean checkDepartureConditions(String departureId);
    default List<TourDeparture> getDepartures() { return List.of(); }
}
