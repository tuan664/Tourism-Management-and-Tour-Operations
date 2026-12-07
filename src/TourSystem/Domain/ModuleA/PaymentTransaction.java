package TourSystem.Domain.ModuleA;

import TourSystem.Domain.Common.BaseEntity;
import TourSystem.Domain.Common.Validators;
import TourSystem.Domain.Enums.PaymentMethod;
import TourSystem.Domain.Enums.PaymentType;
import TourSystem.Domain.Enums.TransactionStatus;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.ValidationException;

import java.math.BigDecimal;

public class PaymentTransaction extends BaseEntity{
    private final String BookingId;
    private final PaymentType Type;
    private final BigDecimal Amount;
    private final PaymentMethod Method;
    private final String RelatedTransactionId;
    private TransactionStatus Status;
    private String GatewayRef;
    private String FailureReason;

    public PaymentTransaction(String BookingId, PaymentType Type, BigDecimal Amount, PaymentMethod Method) throws ValidationException{
        this(BookingId, Type, Amount, Method, null);
    }

    public PaymentTransaction(String BookingId, PaymentType Type, BigDecimal Amount, PaymentMethod Method,
                              String RelatedTransactionId) throws ValidationException{
        this.BookingId = Validators.requireText(BookingId, "Mã booking");
        this.Type = Validators.requireNotNull(Type, "Loại giao dịch");
        if (Amount == null || Amount.signum() <= 0) throw new ValidationException("Số tiền phải lớn hơn không");
        this.Amount = Amount;
        this.Method = Validators.requireNotNull(Method, "Phương thức thanh toán");
        this.RelatedTransactionId = RelatedTransactionId == null || RelatedTransactionId.isBlank()
                ? null : RelatedTransactionId.trim();
        this.Status = TransactionStatus.PENDING;
    }

    /*Getter & Setter */
    public String getBookingId(){
        return BookingId;
    }
    public PaymentType getType(){
        return Type;
    }
    public BigDecimal getAmount(){
        return Amount;
    }
    public PaymentMethod getMethod(){
        return Method;
    }
    public String getRelatedTransactionId(){
        return RelatedTransactionId;
    }
    public TransactionStatus getStatus(){
        return Status;
    }
    public String getGatewayRef(){
        return GatewayRef;
    }
    public String getFailureReason(){
        return FailureReason;
    }

    public void MarkSuccess(String ref){
        ensurePending();
        this.GatewayRef = Validators.requireText(ref, "Mã tham chiếu giao dịch");
        this.Status = TransactionStatus.SUCCESS;
        touch();
    }

    public void MarkFailed(String Reason){
        ensurePending();
        this.FailureReason = Reason;
        this.Status = TransactionStatus.FAILED;
        touch();
    }

    /** @deprecated Use {@link #MarkFailed(String)}. */
    @Deprecated
    public void MarkFaied(String Reason){
        MarkFailed(Reason);
    }

    public boolean IsSuccess(){
        return Status == TransactionStatus.SUCCESS;
    }

    /*Hoan tien la so am, dat coc va thanh toan bo sung la so duong  */
    public BigDecimal SignedAmount(){
        return Type == PaymentType.REFUND ? Amount.negate() : Amount;
    }

    public void ensurePending(){
        if (Status != TransactionStatus.PENDING) throw new BusinessRuleException("Giao dịch đã ở trạng thái " + Status);
    }

}
