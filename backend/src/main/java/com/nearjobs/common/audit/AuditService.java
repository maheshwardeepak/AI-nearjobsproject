package com.nearjobs.common.audit;

import com.nearjobs.common.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Writes append-only entries to {@code audit_logs}.
 *
 * <p>Each call runs in its own transaction (REQUIRES_NEW) so an audit write
 * never rolls back the privileged action it records, and conversely a
 * rollback of the privileged action does not erase the audit trail. The
 * caller is responsible for ordering: the privileged action's transaction
 * commits first; if it succeeds, the audit row is written.
 */
@Service
public class AuditService {

    private static final Logger LOG = LoggerFactory.getLogger(AuditService.class);

    private final AuditLogRepository repo;
    private final CurrentUser currentUser;

    public AuditService(final AuditLogRepository repo, final CurrentUser currentUser) {
        this.repo = repo;
        this.currentUser = currentUser;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AuditLog record(final String action,
                           final String entityType,
                           final UUID entityId,
                           final Map<String, Object> changes) {
        final AuditLog row = new AuditLog();
        row.setActorId(currentUser.get().map(u -> u.id()).orElse(null));
        row.setAction(action);
        row.setEntityType(entityType);
        row.setEntityId(entityId);
        row.setChanges(changes == null ? new HashMap<>() : new HashMap<>(changes));

        final HttpServletRequest req = currentRequest();
        if (req != null) {
            row.setIpAddress(req.getRemoteAddr());
            final String ua = req.getHeader("User-Agent");
            if (ua != null) row.setUserAgent(ua.length() > 500 ? ua.substring(0, 500) : ua);
        }
        try {
            return repo.save(row);
        } catch (final RuntimeException e) {
            // Audit must never bring down a request; log and swallow.
            LOG.warn("Audit write failed for action={} entity={}/{}: {}",
                    action, entityType, entityId, e.getMessage());
            return null;
        }
    }

    /** Convenience overload for entries that don't track a structured diff. */
    public AuditLog record(final String action, final String entityType, final UUID entityId) {
        return record(action, entityType, entityId, Map.of());
    }

    private static HttpServletRequest currentRequest() {
        final var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes sra) return sra.getRequest();
        return null;
    }
}
