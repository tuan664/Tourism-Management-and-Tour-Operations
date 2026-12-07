package TourSystem.Business.ModuleB;

import TourSystem.Business.Contracts.IDepartureEventListener;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class DepartureEventPublisher {
    private final List<IDepartureEventListener> listeners = new CopyOnWriteArrayList<>();
    public void subscribe(IDepartureEventListener listener) {
        if (listener == null) throw new IllegalArgumentException("Listener không được null");
        if (!listeners.contains(listener)) listeners.add(listener);
    }
    public void unsubscribe(IDepartureEventListener listener) { listeners.remove(listener); }
    public void notifyCancelled(String departureId, String reason) {
        notifyAllListeners(l -> l.onDepartureCancelled(departureId, reason));
    }
    public void notifyPostponed(String departureId, LocalDate newStart, LocalDate newEnd) {
        notifyAllListeners(l -> l.onDeparturePostponed(departureId, newStart, newEnd));
    }
    public void notifyCompleted(String departureId) {
        notifyAllListeners(l -> l.onDepartureCompleted(departureId));
    }
    public int getListenerCount() { return listeners.size(); }

    private void notifyAllListeners(java.util.function.Consumer<IDepartureEventListener> action) {
        RuntimeException failure = null;
        for (IDepartureEventListener listener : listeners) {
            try {
                action.accept(listener);
            } catch (RuntimeException ex) {
                if (failure == null) failure = new IllegalStateException("Một hoặc nhiều listener xử lý sự kiện thất bại");
                failure.addSuppressed(ex);
            }
        }
        if (failure != null) throw failure;
    }
}
