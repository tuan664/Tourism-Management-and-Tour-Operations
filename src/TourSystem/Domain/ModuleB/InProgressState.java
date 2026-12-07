package TourSystem.Domain.ModuleB;
import TourSystem.Domain.Enums.DepartureStatus;
public final class InProgressState implements IDepartureState {
    public DepartureStatus getStatus() { return DepartureStatus.IN_PROGRESS; }
    public boolean canTransitionTo(DepartureStatus target) { return target == DepartureStatus.COMPLETED; }
}
