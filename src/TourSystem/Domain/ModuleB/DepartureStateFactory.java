package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Enums.DepartureStatus;

public final class DepartureStateFactory {
    private DepartureStateFactory() { }
    public static IDepartureState from(DepartureStatus status) {
        return switch (status) {
            case SCHEDULED -> new ScheduledState();
            case PLANNING -> new PlanningState();
            case READY -> new ReadyState();
            case IN_PROGRESS -> new InProgressState();
            case COMPLETED -> new CompletedState();
            case POSTPONED -> new PostponedState();
            case CANCELLED -> new CancelledState();
        };
    }
}
