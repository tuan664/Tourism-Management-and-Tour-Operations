package TourSystem.Business.ModuleA;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import TourSystem.Business.Contracts.IPaymentQueryService;
import TourSystem.Business.Contracts.PaymentQueryCriteria;
import TourSystem.Data.IRepository;
import TourSystem.Domain.Common.Validators;
import TourSystem.Domain.Enums.BookingStatus;
import TourSystem.Domain.Enums.PaymentMethod;
import TourSystem.Domain.Enums.PaymentType;
import TourSystem.Domain.Enums.TransactionStatus;
import TourSystem.Domain.ModuleA.Booking;
import TourSystem.Domain.ModuleA.PaymentTransaction;
import TourSystem.Exceptions.BusinessRuleException;
import TourSystem.Exceptions.PaymentException;
import TourSystem.Exceptions.ValidationException;

public class PaymentService implements IPaymentService, IPaymentQueryService {
    private final IRepository<PaymentTransaction> transactionRepo;
    private final IRepository<Booking> bookingRepo;
    private final IPaymentGateway gateway;
    private final IRefundPolicy refundPolicy;

    /** Query-only constructor retained for consumers that only need IPaymentQueryService. */
    public PaymentService(IRepository<PaymentTransaction> transactionRepo) {
        this(transactionRepo, null, null, null);
    }

    public PaymentService(IRepository<PaymentTransaction> transactionRepo,
                          IRepository<Booking> bookingRepo,
                          IPaymentGateway gateway,
                          IRefundPolicy refundPolicy) {
        this.transactionRepo = Objects.requireNonNull(transactionRepo, "transactionRepo");
        this.bookingRepo = bookingRepo;
        this.gateway = gateway;
        this.refundPolicy = refundPolicy;
    }

    public PaymentTransaction createTransaction(String bookingId, PaymentType type,
                                                BigDecimal amount, PaymentMethod method) {
        PaymentTransaction transaction = new PaymentTransaction(bookingId, type, amount, method);
        transactionRepo.Add(transaction);
        return transaction;
    }

    public PaymentTransaction markSuccessful(String transactionId, String gatewayRef) {
        PaymentTransaction transaction = transactionRepo.GetById(transactionId);
        transaction.MarkSuccess(gatewayRef);
        transactionRepo.Update(transaction);
        return transaction;
    }

    public PaymentTransaction markFailed(String transactionId, String reason) {
        PaymentTransaction transaction = transactionRepo.GetById(transactionId);
        transaction.MarkFailed(reason);
        transactionRepo.Update(transaction);
        return transaction;
    }

    @Override
    public PaymentTransaction RecordDeposit(String bookingId, BigDecimal amount, PaymentMethod method) {
        ensurePaymentDependencies();
        Booking booking = getPayableBooking(bookingId);
        BigDecimal paymentAmount = Validators.requirePositive(amount, "Số tiền đặt cọc");
        BigDecimal depositRemaining = booking.getDepositRequired().subtract(getPaidAmount(booking.getId()));
        if (depositRemaining.signum() <= 0 || paymentAmount.compareTo(depositRemaining) > 0) {
            throw new BusinessRuleException("Số tiền đặt cọc vượt quá số tiền đặt cọc còn phải trả: "
                    + depositRemaining.max(BigDecimal.ZERO));
        }
        return charge(booking.getId(), PaymentType.DEPOSIT, paymentAmount, method);
    }

    @Override
    public PaymentTransaction RecordAdditionalPayment(String bookingId, BigDecimal amount, PaymentMethod method) {
        ensurePaymentDependencies();
        Booking booking = getPayableBooking(bookingId);
        BigDecimal paymentAmount = Validators.requirePositive(amount, "Số tiền thanh toán bổ sung");
        BigDecimal amountDue = GetAmountDue(booking.getId());
        if (paymentAmount.compareTo(amountDue) > 0) {
            throw new BusinessRuleException("Số tiền thanh toán vượt quá số tiền còn phải trả: " + amountDue);
        }
        return charge(booking.getId(), PaymentType.ADDITIONAL, paymentAmount, method);
    }

    @Override
    public PaymentTransaction UpdatePaymentStatus(String txId, TransactionStatus status) {
        PaymentTransaction transaction = transactionRepo.GetById(Validators.requireText(txId, "Mã giao dịch"));
        if (status == TransactionStatus.SUCCESS) {
            String gatewayRef = transaction.getGatewayRef();
            if (gatewayRef == null || gatewayRef.isBlank()) {
                throw new ValidationException("Cần gatewayRef để xác nhận giao dịch thành công");
            }
            return UpdatePaymentStatus(txId, status, gatewayRef, null);
        }
        return UpdatePaymentStatus(txId, status, null, "Payment failed");
    }

    @Override
    public PaymentTransaction UpdatePaymentStatus(String txId, TransactionStatus status,
                                                 String gatewayRef, String failureReason) {
        String id = Validators.requireText(txId, "Mã giao dịch");
        TransactionStatus normalizedStatus = Validators.requireNotNull(status, "Trạng thái giao dịch");
        PaymentTransaction transaction = transactionRepo.GetById(id);
        switch (normalizedStatus) {
            case SUCCESS ->
                transaction.MarkSuccess(Validators.requireText(gatewayRef, "Mã tham chiếu cổng thanh toán"));
            case FAILED ->
                transaction.MarkFailed(failureReason == null || failureReason.isBlank()
                        ? "Payment failed" : failureReason.trim());
            default ->
                throw new BusinessRuleException("Không thể chuyển giao dịch về trạng thái PENDING");
        }
        transactionRepo.Update(transaction);
        return transaction;
    }

    @Override
    public List<PaymentTransaction> GetPaymentHistory(String bookingId) {
        ensurePaymentDependencies();
        String id = Validators.requireText(bookingId, "Mã booking");
        bookingRepo.GetById(id);
        return transactionRepo.Find(transaction -> transaction.getBookingId().equals(id)).stream()
                .sorted(Comparator.comparing(PaymentTransaction::getCreatedAt))
                .toList();
    }

    @Override
    public BigDecimal GetAmountDue(String bookingId) {
        ensurePaymentDependencies();
        String id = Validators.requireText(bookingId, "Mã booking");
        Booking booking = bookingRepo.GetById(id);
        if (booking.getStatus() == BookingStatus.CANCELLED) return BigDecimal.ZERO;
        return booking.getTotalAmount().subtract(getPaidAmount(id).max(BigDecimal.ZERO)).max(BigDecimal.ZERO);
    }

    @Override
    public BigDecimal ProcessRefund(String bookingId, LocalDateTime cancelDate, LocalDateTime startDate) {
        ensurePaymentDependencies();
        if (refundPolicy == null) throw new IllegalStateException("A refund policy is required");
        return ProcessRefund(bookingId, cancelDate, startDate, refundPolicy);
    }

    @Override
    public BigDecimal ProcessRefund(String bookingId, LocalDateTime cancelDate, LocalDateTime startDate,
                                   IRefundPolicy policy) {
        ensurePaymentDependencies();
        String id = Validators.requireText(bookingId, "Mã booking");
        Validators.requireNotNull(cancelDate, "Ngày hủy");
        Validators.requireNotNull(startDate, "Ngày khởi hành");
        IRefundPolicy selectedPolicy = Objects.requireNonNull(policy, "policy");
        bookingRepo.GetById(id);

        List<PaymentTransaction> successfulTransactions = transactionRepo.Find(transaction ->
                transaction.getBookingId().equals(id) && transaction.IsSuccess());
        BigDecimal capturedAmount = successfulTransactions.stream()
                .filter(transaction -> transaction.getType() != PaymentType.REFUND)
                .map(PaymentTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal alreadyRefunded = successfulTransactions.stream()
                .filter(transaction -> transaction.getType() == PaymentType.REFUND)
                .map(PaymentTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (capturedAmount.signum() == 0) return BigDecimal.ZERO;
        BigDecimal requestedRefund = Validators.requireNonNegative(
                selectedPolicy.CalculateRefund(capturedAmount, cancelDate, startDate), "Số tiền hoàn");
        if (requestedRefund.compareTo(capturedAmount) > 0) {
            throw new ValidationException("Số tiền hoàn không được lớn hơn số tiền đã thanh toán");
        }
        requestedRefund = requestedRefund.subtract(alreadyRefunded).max(BigDecimal.ZERO);
        if (requestedRefund.signum() == 0) return BigDecimal.ZERO;
        return refund(id, requestedRefund);
    }

    @Override
    public BigDecimal getPaidAmount(String bookingId) {
        String id = Validators.requireText(bookingId, "Mã booking");
        return transactionRepo.Find(transaction -> transaction.getBookingId().equals(id)
                        && transaction.IsSuccess())
                .stream()
                .map(PaymentTransaction::SignedAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public List<PaymentTransaction> getTransactions(PaymentQueryCriteria criteria) {
        if (criteria == null) return transactionRepo.GetAll();
        List<String> bookingIds = criteria.getBookingIds();
        if (bookingIds.isEmpty()) return List.of();
        return transactionRepo.Find(transaction -> bookingIds.contains(transaction.getBookingId()));
    }

    private PaymentTransaction charge(String bookingId, PaymentType type,
                                      BigDecimal amount, PaymentMethod method) {
        PaymentTransaction transaction = createTransaction(bookingId, type, amount, method);
        try {
            GatewayResult result = gateway.Charge(amount, Validators.requireNotNull(method, "Phương thức thanh toán"));
            if (result == null) result = GatewayResult.Failure("Payment gateway returned no result");
            if (result.isSuccessful()) {
                return UpdatePaymentStatus(transaction.getId(), TransactionStatus.SUCCESS,
                        result.getGatewayRef(), null);
            }
            return UpdatePaymentStatus(transaction.getId(), TransactionStatus.FAILED,
                    null, result.getFailureReason());
        } catch (RuntimeException ex) {
            PaymentTransaction current = transactionRepo.GetById(transaction.getId());
            if (current.getStatus() == TransactionStatus.PENDING) {
                current.MarkFailed("Payment gateway error: " + ex.getMessage());
                transactionRepo.Update(current);
            }
            if (ex instanceof PaymentException) throw ex;
            throw new PaymentException("Payment gateway could not process the charge: " + ex.getMessage());
        }
    }

    private BigDecimal refund(String bookingId, BigDecimal requestedAmount) {
        List<PaymentTransaction> history = transactionRepo.Find(transaction ->
                transaction.getBookingId().equals(bookingId) && transaction.IsSuccess());
        List<PaymentTransaction> capturedPayments = history.stream()
                .filter(transaction -> transaction.getType() != PaymentType.REFUND)
                .sorted(Comparator.comparing(PaymentTransaction::getCreatedAt))
                .toList();
        BigDecimal unlinkedRefunds = history.stream()
                .filter(transaction -> transaction.getType() == PaymentType.REFUND
                        && transaction.getRelatedTransactionId() == null)
                .map(PaymentTransaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remaining = requestedAmount;
        BigDecimal refunded = BigDecimal.ZERO;
        RuntimeException failure = null;
        for (PaymentTransaction capture : capturedPayments) {
            BigDecimal alreadyRefunded = history.stream()
                    .filter(transaction -> transaction.getType() == PaymentType.REFUND
                            && capture.getId().equals(transaction.getRelatedTransactionId()))
                    .map(PaymentTransaction::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal available = capture.getAmount().subtract(alreadyRefunded).max(BigDecimal.ZERO);
            BigDecimal legacyOffset = available.min(unlinkedRefunds);
            available = available.subtract(legacyOffset);
            unlinkedRefunds = unlinkedRefunds.subtract(legacyOffset);
            if (available.signum() <= 0 || remaining.signum() <= 0) continue;
            if (capture.getGatewayRef() == null || capture.getGatewayRef().isBlank()) continue;

            BigDecimal part = remaining.min(available);
            PaymentTransaction refundTransaction = new PaymentTransaction(bookingId, PaymentType.REFUND,
                    part, capture.getMethod(), capture.getId());
            transactionRepo.Add(refundTransaction);
            try {
                GatewayResult result = gateway.Refund(capture.getGatewayRef(), part);
                if (result == null) result = GatewayResult.Failure("Payment gateway returned no result");
                if (result.isSuccessful()) {
                    refundTransaction.MarkSuccess(result.getGatewayRef());
                    refunded = refunded.add(part);
                    remaining = remaining.subtract(part);
                } else {
                    refundTransaction.MarkFailed(result.getFailureReason());
                    RuntimeException ex = new PaymentException("Refund failed: " + result.getFailureReason());
                    if (failure == null) failure = ex;
                    else failure.addSuppressed(ex);
                }
                transactionRepo.Update(refundTransaction);
            } catch (RuntimeException ex) {
                PaymentTransaction current = transactionRepo.GetById(refundTransaction.getId());
                if (current.getStatus() == TransactionStatus.PENDING) {
                    current.MarkFailed("Payment gateway error: " + ex.getMessage());
                    transactionRepo.Update(current);
                }
                if (failure == null) failure = new PaymentException("Payment gateway could not process a refund");
                failure.addSuppressed(ex);
            }
        }

        if (remaining.signum() > 0) {
            PaymentException ex = new PaymentException("Could not refund the full requested amount; remaining: " + remaining);
            if (failure != null) ex.addSuppressed(failure);
            throw ex;
        }
        return refunded;
    }

    private Booking getPayableBooking(String bookingId) {
        String id = Validators.requireText(bookingId, "Mã booking");
        Booking booking = bookingRepo.GetById(id);
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BusinessRuleException("Không thể nhận thanh toán cho booking đã hủy");
        }
        return booking;
    }

    private void ensurePaymentDependencies() {
        if (bookingRepo == null || gateway == null) {
            throw new IllegalStateException("Payment operations require bookingRepo and payment gateway");
        }
    }
}
