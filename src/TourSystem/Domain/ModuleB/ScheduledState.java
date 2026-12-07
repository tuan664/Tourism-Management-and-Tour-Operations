package TourSystem.Domain.ModuleB;
import TourSystem.Domain.Enums.DepartureStatus;
import java.util.EnumSet;
public final class ScheduledState implements IDepartureState {
    public DepartureStatus getStatus() { return DepartureStatus.SCHEDULED; }
    public boolean canTransitionTo(DepartureStatus target) {
        return target != null && EnumSet.of(DepartureStatus.PLANNING, DepartureStatus.POSTPONED, DepartureStatus.CANCELLED).contains(target);
    }
}
