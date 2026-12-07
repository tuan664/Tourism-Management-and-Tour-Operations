package TourSystem.Domain.ModuleB;
import TourSystem.Domain.Enums.DepartureStatus;
public final class CancelledState implements IDepartureState {
    public DepartureStatus getStatus() { return DepartureStatus.CANCELLED; }
    public boolean canTransitionTo(DepartureStatus target) { return false; }
}
