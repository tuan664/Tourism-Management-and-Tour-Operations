package TourSystem.Business.ModuleA;

public final class GatewayResult {
    private final boolean Successful;
    private final String GatewayRef;
    private final String FailureReason;

    private GatewayResult(boolean successful, String gatewayRef, String failureReason) {
        Successful = successful;
        GatewayRef = gatewayRef;
        FailureReason = failureReason;
    }

    public static GatewayResult Success(String gatewayRef) {
        if (gatewayRef == null || gatewayRef.isBlank()) {
            throw new IllegalArgumentException("gatewayRef must not be blank for a successful payment");
        }
        return new GatewayResult(true, gatewayRef.trim(), null);
    }

    public static GatewayResult Failure(String reason) {
        return new GatewayResult(false, null,
                reason == null || reason.isBlank() ? "Payment gateway declined the transaction" : reason.trim());
    }

    public boolean isSuccessful() { return Successful; }
    public String getGatewayRef() { return GatewayRef; }
    public String getFailureReason() { return FailureReason; }
}
