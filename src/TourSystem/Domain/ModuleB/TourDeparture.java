package TourSystem.Domain.ModuleB;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Enums.DepartureStatus;
import TourSystem.Exceptions.InvalidStateTransitionException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TourDeparture extends BaseEntity {
    private final String TourId;
    private LocalDate StartDate;
    private LocalDate EndDate;
    private int Capacity;
    private final int MinParticipants;
    private DepartureStatus Status = DepartureStatus.SCHEDULED;
    private final List<TourIncident> Incidents = new ArrayList<>();
    private final List<TourProgressLog> ProgressLogs = new ArrayList<>();

    public TourDeparture(String tourId, LocalDate startDate, LocalDate endDate, int capacity, int minParticipants) {
        super();
        if (tourId == null || tourId.isBlank()) throw new IllegalArgumentException("TourId không được để trống");
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) throw new IllegalArgumentException("Khoảng ngày khởi hành không hợp lệ");
        if (capacity <= 0) throw new IllegalArgumentException("Sức chứa phải lớn hơn 0");
        if (minParticipants < 1 || minParticipants > capacity) throw new IllegalArgumentException("Số khách tối thiểu không hợp lệ");
        TourId = tourId; StartDate = startDate; EndDate = endDate;
        Capacity = capacity; MinParticipants = minParticipants;
    }

    public String getTourId() { return TourId; }
    public LocalDate getStartDate() { return StartDate; }
    public LocalDate getEndDate() { return EndDate; }
    public int getCapacity() { return Capacity; }
    public int getMinParticipants() { return MinParticipants; }
    public DepartureStatus getStatus() { return Status; }
    public IDepartureState getState() { return DepartureStateFactory.from(Status); }
    public List<TourIncident> getIncidents() { return Collections.unmodifiableList(Incidents); }
    public List<TourProgressLog> getProgressLogs() { return Collections.unmodifiableList(ProgressLogs); }
    public boolean isDateRangeValid() { return StartDate != null && EndDate != null && !EndDate.isBefore(StartDate); }
    public boolean canBeUpdated() { return getStatus() == DepartureStatus.SCHEDULED || getStatus() == DepartureStatus.PLANNING || getStatus() == DepartureStatus.POSTPONED; }

    public void updateSchedule(LocalDate startDate, LocalDate endDate, int capacity) {
        if (!canBeUpdated()) throw new IllegalStateException("Không thể sửa lịch của chuyến đã bắt đầu hoặc kết thúc");
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) throw new IllegalArgumentException("Khoảng ngày không hợp lệ");
        if (capacity < MinParticipants) throw new IllegalArgumentException("Sức chứa nhỏ hơn số khách tối thiểu");
        StartDate = startDate; EndDate = endDate; Capacity = capacity; touch();
    }

    public void transitionTo(DepartureStatus target) {
        IDepartureState currentState = getState();
        if (target == null || !currentState.canTransitionTo(target)) {
            throw new InvalidStateTransitionException("Không thể chuyển chuyến đi từ " + getStatus() + " sang " + target);
        }
        Status = target;
        DepartureStateFactory.from(target).onEnter(this);
        touch();
    }

    public void addIncident(TourIncident incident) {
        if (incident == null || !getId().equals(incident.getDepartureId())) throw new IllegalArgumentException("Sự cố không thuộc chuyến đi này");
        Incidents.add(incident); touch();
    }
    public void addProgressLog(TourProgressLog log) {
        if (log == null || !getId().equals(log.getDepartureId())) throw new IllegalArgumentException("Nhật ký không thuộc chuyến đi này");
        ProgressLogs.add(log); touch();
    }
}
