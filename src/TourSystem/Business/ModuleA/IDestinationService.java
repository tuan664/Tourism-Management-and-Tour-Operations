package TourSystem.Business.ModuleA;

import java.util.List;

import TourSystem.Domain.ModuleA.Destination;

public interface IDestinationService {
    Destination AddDestination(Destination destination);
    Destination UpdateDestination(Destination destination);
    Destination DeactivateDestination(String id);
    List<Destination> SearchDestinations(String keyword);

    /** Returns the destination so other business services can validate assignments. */
    Destination GetDestinationById(String id);
}
