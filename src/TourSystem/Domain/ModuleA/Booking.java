package TourSystem.Domain.ModuleA;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Common.Validators;
import TourSystem.Domain.Enums.BookingStatus;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.NotFoundException;
import TourSystem.Exceptions.ValidationException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Booking extends BaseEntity{
    private final String BookingCode;
    private final String CustomerId;
    private final String DepartureId;
    private BookingStatus Status;
    private final List<BookingPassenger> Passengers = new ArrayList<>();
    private BigDecimal TotalAmount;
    private BigDecimal DepositRequired;
    private final LocalDateTime SeatHoldExpiresAt;
    private String CancelReason;
    private boolean PassengerListFinalized;
    private LocalDateTime ConfirmedAt;

    /*holdMinutes: Thời gian giữ chỗ tạm thời, lấy từ AppConfig.getSeatHoldMinutes() */
    public Booking(String CustomerId, String DepartureId, int HoldMinutes){
        super();
        this.CustomerId = Validators.requireText(CustomerId, "Mã khách hàng");
        this.DepartureId = Validators.requireText(DepartureId, "Mã lịch khởi hành");
        Validators.requirePositive(HoldMinutes, "Thời gian giữ chỗ");
        this.BookingCode = "BK" + java.util.UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        this.Status = BookingStatus.PENDING;
        this.TotalAmount = BigDecimal.ZERO;
        this.DepositRequired = BigDecimal.ZERO;
        this.SeatHoldExpiresAt = LocalDateTime.now().plusMinutes(HoldMinutes);
    }

    public String getBookingCode() { return BookingCode; }
    public String getCustomerId() { return CustomerId; }
    public String getDepartureId() { return DepartureId; }
    public BookingStatus getStatus() { return Status; }
    public List<BookingPassenger> getPassengers() { return List.copyOf(Passengers); }
    public BigDecimal getTotalAmount() { return TotalAmount; }
    public BigDecimal getDepositRequired() { return DepositRequired; }
    public LocalDateTime getSeatHoldExpiresAt() { return SeatHoldExpiresAt; }
    public LocalDateTime getConfirmedAt() { return ConfirmedAt; }
    public String getCancelReason() { return CancelReason; }
    public boolean isPassengerListFinalized() { return PassengerListFinalized; }
    public int getPassengerCount() { return Passengers.size(); }

    public void AddPassenger(BookingPassenger passenger) throws BusinessRuleException {
        Validators.requireNotNull(passenger, "Hành khách");
        ensureEditable();
        Passengers.add(passenger);
        touch();
    }

    public void addPassenger(BookingPassenger passenger) throws BusinessRuleException {
        AddPassenger(passenger);
    }

    public void RemovePassenger(String PassengerId){
        ensureEditable();
        BookingPassenger found = null;
        for (BookingPassenger p: Passengers){
            if (p.getId().equals(PassengerId)) {
                found = p;
            }
        }
        if (found == null) throw new NotFoundException("Không có hành khách: " + PassengerId);
        if (Status == BookingStatus.CONFIRMED && Passengers.size() == 1)
            throw new BusinessRuleException("Booking đã xác nhận phải còn ít nhất một hành khách");
        Passengers.remove(found);
        touch();
        
    }

    private void ensureEditable() throws BusinessRuleException {
        if (Status != BookingStatus.PENDING && Status != BookingStatus.CONFIRMED)
            throw new BusinessRuleException("Booking đang ở trạng thái " + Status + ", không sửa được danh sách khách");
        if (PassengerListFinalized)
            throw new BusinessRuleException("Danh sách khách đã chốt");
    }

        /** Chỉ chốt khi đã CONFIRMED; sau khi chốt không sửa danh sách. */
    public void FinalizePassengerList() {
        if (Status != BookingStatus.CONFIRMED)
            throw new BusinessRuleException("Chỉ chốt danh sách khi booking đã được xác nhận");
        if (PassengerListFinalized)
            throw new BusinessRuleException("Danh sách khách đã được chốt trước đó");
        PassengerListFinalized = true;
        touch();
    }

    public void finalizePassengerList() {
        FinalizePassengerList();
    }

    /*Price */
    /*Tổng tiền do BookingService tính bằng IPricingStrategy rồi truyền vào */
    public void ApplyPricing(BigDecimal total, double depositRate) {
        if (Status != BookingStatus.PENDING)
            throw new BusinessRuleException("Chỉ đặt giá cho booking đang PENDING");
        Validators.requireNonNegative(total, "Tổng tiền");
        if (depositRate <= 0 || depositRate > 1)
            throw new ValidationException("Tỷ lệ đặt cọc phải trong khoảng (0, 1]");
        this.TotalAmount = total;
        this.DepositRequired = total.multiply(BigDecimal.valueOf(depositRate)).setScale(0, RoundingMode.HALF_UP);
        touch();
    }

    public void applyPricing(BigDecimal total, double depositRate) {
        ApplyPricing(total, depositRate);
    }

    /*Trạng thái*/
    public void Confirm(){
        if (Status != BookingStatus.PENDING) throw new BusinessRuleException("Chỉ booking PENDING mới xác nhận được");
        if (Passengers.isEmpty()) throw new BusinessRuleException("Booking phải có ít nhất một hành khách");
        Status = BookingStatus.CONFIRMED;
        ConfirmedAt = LocalDateTime.now();
        touch();
    }

    public void confirm() {
        Confirm();
    }

    public void Cancel(String reason){
        if (Status != BookingStatus.PENDING && Status != BookingStatus.CONFIRMED)
            throw new BusinessRuleException("Không thể hủy booking khi ở trạng thái: " + Status);
        this.CancelReason = Validators.requireText(reason, "Lí do hủy");
        Status = BookingStatus.CANCELLED;
        touch();
    }

    public void cancel(String reason) {
        Cancel(reason);
    }

    public void complete(){
        if (Status != BookingStatus.CONFIRMED){
            throw new BusinessRuleException("Chỉ có booking ở trạng thái: " + Status + "mới có thể chuyển sang COMPLETED");
        }
        Status = BookingStatus.COMPLETED;
        touch();
    }

    /*Giữ chỗ: Business Rule */
    public boolean IsHoldingExpired(LocalDateTime now){
        return Status == BookingStatus.PENDING && !now.isBefore(SeatHoldExpiresAt);
    }

    public boolean IsHoldingSeats(LocalDateTime now){
        return switch (Status) {
            case CONFIRMED, COMPLETED -> true;
            case PENDING -> !IsHoldingExpired(now);
            default -> false;
        };
    }

    public boolean isHoldingSeats(LocalDateTime now){
        return IsHoldingSeats(now);
    }

    public boolean IsHoldingSeats(){
        return IsHoldingSeats(LocalDateTime.now());
    }
}
