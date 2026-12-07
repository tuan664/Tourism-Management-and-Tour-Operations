package TourSystem.Business.ModuleA;

import java.math.BigDecimal;

import TourSystem.Domain.Enums.PaymentMethod;

/** Boundary for charging and refunding through an external payment provider. */
public interface IPaymentGateway {
    GatewayResult Charge(BigDecimal amount, PaymentMethod method);
    GatewayResult Refund(String gatewayRef, BigDecimal amount);
}
