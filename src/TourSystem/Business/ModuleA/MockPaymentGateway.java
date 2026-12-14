package TourSystem.Business.ModuleA;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import TourSystem.Domain.Enums.PaymentMethod;

/**
 * Simulates a payment provider for local development and demonstrations.
 * The configured success rate is the probability that a charge or refund succeeds.
 */
public class MockPaymentGateway implements IPaymentGateway {
    private final double successRate;

    /**
     * @param successRate probability of success, from 0.0 (always fail) to 1.0 (always succeed)
     */
    public MockPaymentGateway(double successRate) {
        if (!Double.isFinite(successRate) || successRate < 0.0 || successRate > 1.0) {
            throw new IllegalArgumentException("successRate must be between 0.0 and 1.0");
        }
        this.successRate = successRate;
    }

    @Override
    public GatewayResult Charge(BigDecimal amount, PaymentMethod method) {
        if (amount == null || amount.signum() <= 0) {
            return GatewayResult.Failure("Charge amount must be greater than zero");
        }
        if (method == null) {
            return GatewayResult.Failure("Payment method is required");
        }
        if (!succeeds()) {
            return GatewayResult.Failure("Mock payment declined the charge");
        }
        return GatewayResult.Success("mock-charge-" + UUID.randomUUID());
    }

    @Override
    public GatewayResult Refund(String gatewayRef, BigDecimal amount) {
        if (gatewayRef == null || gatewayRef.isBlank()) {
            return GatewayResult.Failure("Original gateway reference is required for a refund");
        }
        if (amount == null || amount.signum() <= 0) {
            return GatewayResult.Failure("Refund amount must be greater than zero");
        }
        if (!succeeds()) {
            return GatewayResult.Failure("Mock payment declined the refund");
        }
        return GatewayResult.Success("mock-refund-" + UUID.randomUUID());
    }

    private boolean succeeds() {
        return ThreadLocalRandom.current().nextDouble() < successRate;
    }
}
