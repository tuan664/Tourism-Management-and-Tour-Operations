package TourSystem.Business.ModuleC;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import TourSystem.Data.IRepository;
import TourSystem.Domain.Common.Validators;
import TourSystem.Domain.ModuleC.AccessLog;

public class AccessLogService {
    private final IRepository<AccessLog> logRepo;

    public AccessLogService(IRepository<AccessLog> logRepo) {
        this.logRepo = Objects.requireNonNull(logRepo, "logRepo");
    }

    public AccessLog LogAccess(String accountId, String action, String resource, boolean success) {
        String normalizedAccountId = accountId == null || accountId.isBlank()
                ? "UNKNOWN" : accountId.trim();
        AccessLog log = new AccessLog(
                normalizedAccountId,
                Validators.requireText(action, "Hành động"),
                Validators.requireText(resource, "Tài nguyên"),
                success,
                LocalDateTime.now());
        logRepo.Add(log);
        return log;
    }

    /** Returns matching logs newest first; null criteria means no filters. */
    public List<AccessLog> QueryLogs(AccessLogCriteria criteria) {
        List<AccessLog> logs = criteria == null
                ? logRepo.GetAll()
                : logRepo.Find(log -> matches(log, criteria));
        return logs.stream()
                .sorted(Comparator.comparing(AccessLog::getTimestamp,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    private static boolean matches(AccessLog log, AccessLogCriteria criteria) {
        if (criteria.getAccountId() != null
                && !criteria.getAccountId().equalsIgnoreCase(log.getAccountId())) return false;
        if (criteria.getAction() != null && !contains(log.getAction(), criteria.getAction())) return false;
        if (criteria.getResource() != null && !contains(log.getResource(), criteria.getResource())) return false;
        if (criteria.getSuccess() != null && criteria.getSuccess() != log.isSuccess()) return false;

        LocalDateTime timestamp = log.getTimestamp();
        if (criteria.getFrom() != null && (timestamp == null || timestamp.isBefore(criteria.getFrom()))) return false;
        return criteria.getTo() == null || (timestamp != null && !timestamp.isAfter(criteria.getTo()));
    }

    private static boolean contains(String value, String query) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT));
    }
}