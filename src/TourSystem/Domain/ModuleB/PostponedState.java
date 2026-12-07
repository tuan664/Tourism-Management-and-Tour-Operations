package TourSystem.Domain.ModuleB;
import TourSystem.Domain.Enums.DepartureStatus;
import java.util.EnumSet;
public final class PostponedState implements IDepartureState {
    public DepartureStatus getStatus() { return DepartureStatus.POSTPONED; }
    public boolean canTransitionTo(DepartureStatus target) {
        return target != null && EnumSet.of(DepartureStatus.SCHEDULED, DepartureStatus.CANCELLED).contains(target);
    }
}
