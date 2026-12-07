package TourSystem.Business.ModuleC;

import java.time.LocalDateTime;

import TourSystem.Exceptions.ValidationException;

/** Optional filters used when querying access logs. */
public final class AccessLogCriteria {
    private final String accountId;
    private final String action;
    private final String resource;
    private final Boolean success;
    private final LocalDateTime from;
    private final LocalDateTime to;

    public AccessLogCriteria(String accountId, String action, String resource, Boolean success,
                             LocalDateTime from, LocalDateTime to) throws ValidationException {
        if (from != null && to != null && to.isBefore(from)) {
            throw new ValidationException("Khoảng thời gian truy vấn log không hợp lệ");
        }
        this.accountId = blankToNull(accountId);
        this.action = blankToNull(action);
        this.resource = blankToNull(resource);
        this.success = success;
        this.from = from;
        this.to = to;
    }

    public String getAccountId() { return accountId; }
    public String getAction() { return action; }
    public String getResource() { return resource; }
    public Boolean getSuccess() { return success; }
    public LocalDateTime getFrom() { return from; }
    public LocalDateTime getTo() { return to; }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}