package TourSystem.Business.ModuleA;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import TourSystem.Data.AppConfig;
import TourSystem.Domain.Common.Validators;
import TourSystem.Exceptions.ValidationException;

/** Applies the configured refund percentage for the greatest eligible day threshold. */
public class TieredRefundPolicy implements IRefundPolicy {
    private final List<AppConfig.RefundTier> tiers;

    public TieredRefundPolicy(AppConfig config) {
        this(Objects.requireNonNull(config, "config").getRefundTiers());
    }

    public TieredRefundPolicy(List<AppConfig.RefundTier> tiers) {
        if (tiers == null) throw new ValidationException("refund tiers must not be null");
        if (tiers.isEmpty()) throw new ValidationException("At least one refund tier must be configured");
        this.tiers = tiers.stream()
                .map(tier -> Objects.requireNonNull(tier, "refund tier"))
                .sorted(Comparator.comparingInt(AppConfig.RefundTier::getMinDaysBefore).reversed())
                .toList();
        for (int i = 0; i < this.tiers.size(); i++) {
            AppConfig.RefundTier tier = this.tiers.get(i);
            if (tier.getMinDaysBefore() < 0 || tier.getRefundPercent() < 0 || tier.getRefundPercent() > 100) {
                throw new ValidationException("refund tier thresholds and percentage are invalid");
            }
            if (i > 0 && this.tiers.get(i - 1).getMinDaysBefore() == tier.getMinDaysBefore()) {
                throw new ValidationException("refund tier thresholds must be unique");
            }
        }
    }

    @Override
    public BigDecimal CalculateRefund(BigDecimal paidAmount, LocalDateTime cancelDate, LocalDateTime startDate) {
        BigDecimal paid = Validators.requireNonNegative(paidAmount, "Số tiền đã thanh toán");
        Validators.requireNotNull(cancelDate, "Ngày hủy");
        Validators.requireNotNull(startDate, "Ngày khởi hành");
        if (!cancelDate.isBefore(startDate) || tiers.isEmpty()) return BigDecimal.ZERO;

        long daysBefore = ChronoUnit.DAYS.between(cancelDate, startDate);
        for (AppConfig.RefundTier tier : tiers) {
            if (daysBefore >= tier.getMinDaysBefore()) {
                return paid.multiply(BigDecimal.valueOf(tier.getRefundPercent()))
                        .divide(BigDecimal.valueOf(100));
            }
        }
        return BigDecimal.ZERO;
    }
}
