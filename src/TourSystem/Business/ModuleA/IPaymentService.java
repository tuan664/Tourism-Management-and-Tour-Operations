package TourSystem.Business.ModuleA;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import TourSystem.Domain.Enums.PaymentMethod;
import TourSystem.Domain.Enums.TransactionStatus;
import TourSystem.Domain.ModuleA.PaymentTransaction;

public interface IPaymentService {
    PaymentTransaction RecordDeposit(String bookingId, BigDecimal amount, PaymentMethod method);
    PaymentTransaction RecordAdditionalPayment(String bookingId, BigDecimal amount, PaymentMethod method);
    PaymentTransaction UpdatePaymentStatus(String txId, TransactionStatus status);
    PaymentTransaction UpdatePaymentStatus(String txId, TransactionStatus status,
                                           String gatewayRef, String failureReason);
    List<PaymentTransaction> GetPaymentHistory(String bookingId);
    BigDecimal GetAmountDue(String bookingId);
    BigDecimal ProcessRefund(String bookingId, LocalDateTime cancelDate, LocalDateTime startDate);
    BigDecimal ProcessRefund(String bookingId, LocalDateTime cancelDate, LocalDateTime startDate,
                             IRefundPolicy policy);
}
