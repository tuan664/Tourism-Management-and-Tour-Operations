package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Enums.DepartureStatus;

public interface IDepartureState {
    DepartureStatus getStatus();
    boolean canTransitionTo(DepartureStatus target);
    default void onEnter(TourDeparture departure) { }
}
