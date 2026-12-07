package TourSystem.Domain.ModuleB;
import TourSystem.Domain.Enums.DepartureStatus;
import java.util.EnumSet;
public final class ReadyState implements IDepartureState {
    public DepartureStatus getStatus() { return DepartureStatus.READY; }
    public boolean canTransitionTo(DepartureStatus target) {
        return target != null && EnumSet.of(DepartureStatus.IN_PROGRESS, DepartureStatus.POSTPONED, DepartureStatus.CANCELLED).contains(target);
    }
}
