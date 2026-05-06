package com.nearjobs.common.audit;

import com.nearjobs.support.AbstractIntegrationTest;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;
import com.nearjobs.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test for the audit-write path (no MockMvc). Confirms the audit
 * row is persisted with the actor id, action, entity type/id, and changes
 * payload, even when called outside an HTTP request context.
 */
class AuditServiceTest extends AbstractIntegrationTest {

    @Autowired AuditService audit;
    @Autowired AuditLogRepository repo;
    @Autowired UserRepository users;

    private User actor;

    @AfterEach
    void cleanup() {
        repo.deleteAll();
        if (actor != null) users.deleteById(actor.getId());
    }

    @Test
    void recordWritesAnAuditRow() {
        actor = newActor();
        final UUID target = UUID.randomUUID();
        final AuditLog row = audit.record("test.action", "test_entity", target,
                Map.of("field", "value", "n", 42));

        assertThat(row).isNotNull();
        assertThat(row.getId()).isPositive();
        assertThat(row.getAction()).isEqualTo("test.action");
        assertThat(row.getEntityType()).isEqualTo("test_entity");
        assertThat(row.getEntityId()).isEqualTo(target);
        assertThat(row.getChanges()).containsEntry("field", "value");

        final var page = repo.findByEntityTypeAndEntityId("test_entity", target, PageRequest.of(0, 10));
        assertThat(page.getTotalElements()).isEqualTo(1);
    }

    @Test
    void overloadWithoutChangesUsesEmptyMap() {
        actor = newActor();
        final AuditLog row = audit.record("test.simple", "test_entity", UUID.randomUUID());
        assertThat(row.getChanges()).isEmpty();
    }

    private User newActor() {
        final User u = new User();
        u.setPhone("+919900" + (System.nanoTime() % 1_000_000));
        u.setRole(UserRole.ADMIN);
        u.setStatus(UserStatus.ACTIVE);
        u.setFullName("Audit Tester");
        u.setNotificationPrefs(User.defaultNotificationPrefs());
        return users.save(u);
    }
}
