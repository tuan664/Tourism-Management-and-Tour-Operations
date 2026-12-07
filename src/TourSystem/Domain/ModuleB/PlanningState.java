package TourSystem.Domain.ModuleB;
import TourSystem.Domain.Enums.DepartureStatus;
import java.util.EnumSet;
public final class PlanningState implements IDepartureState {
    public DepartureStatus getStatus() { return DepartureStatus.PLANNING; }
    public boolean canTransitionTo(DepartureStatus target) {
        return target != null && EnumSet.of(DepartureStatus.READY, DepartureStatus.POSTPONED, DepartureStatus.CANCELLED).contains(target);
    }
}
