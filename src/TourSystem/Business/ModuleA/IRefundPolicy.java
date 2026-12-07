package TourSystem.Business.ModuleA;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface IRefundPolicy {
    BigDecimal CalculateRefund(BigDecimal paidAmount, LocalDateTime cancelDate, LocalDateTime startDate);
}
