package TourSystem.Business.ModuleA;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import TourSystem.Domain.Common.Validators;

public class FullRefundPolicy implements IRefundPolicy {
    @Override
    public BigDecimal CalculateRefund(BigDecimal paidAmount, LocalDateTime cancelDate, LocalDateTime startDate) {
        BigDecimal paid = Validators.requireNonNegative(paidAmount, "Số tiền đã thanh toán");
        Validators.requireNotNull(cancelDate, "Ngày hủy");
        Validators.requireNotNull(startDate, "Ngày khởi hành");
        return paid;
    }
}
