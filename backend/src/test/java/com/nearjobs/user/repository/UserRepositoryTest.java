package com.nearjobs.user.repository;

import com.nearjobs.support.AbstractIntegrationTest;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end repository integration test against a real PostGIS container.
 * Validates Flyway migrations, JSONB binding, EnumType.STRING mapping, custom
 * queries, and update statements.
 */
class UserRepositoryTest extends AbstractIntegrationTest {

    @Autowired UserRepository users;

    @Test
    void persistAndFindUserByPhone() {
        final User u = newUser("+919900000001", "alice@nj.local", UserRole.JOBSEEKER);
        users.save(u);

        final var found = users.findByPhone("+919900000001");
        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("alice@nj.local");
        assertThat(found.get().getRole()).isEqualTo(UserRole.JOBSEEKER);
        assertThat(found.get().getStatus()).isEqualTo(UserStatus.ACTIVE);
        assertThat(found.get().getNotificationPrefs()).containsKey("email");
    }

    @Test
    void existsByPhoneAndEmail() {
        final User u = newUser("+919900000002", "bob@nj.local", UserRole.EMPLOYER);
        users.save(u);
        assertThat(users.existsByPhone("+919900000002")).isTrue();
        assertThat(users.existsByEmail("bob@nj.local")).isTrue();
        assertThat(users.existsByPhone("+919900000099")).isFalse();
    }

    @Test
    void findByRolePagedReturnsMatches() {
        users.save(newUser("+919900000010", "u1@nj.local", UserRole.JOBSEEKER));
        users.save(newUser("+919900000011", "u2@nj.local", UserRole.JOBSEEKER));
        users.save(newUser("+919900000012", "u3@nj.local", UserRole.EMPLOYER));

        final var seekers = users.findByRole(UserRole.JOBSEEKER, PageRequest.of(0, 10));
        assertThat(seekers.getContent()).extracting(User::getRole).containsOnly(UserRole.JOBSEEKER);
        assertThat(seekers.getTotalElements()).isGreaterThanOrEqualTo(2);
    }

    @Test
    void searchMatchesPartialEmailOrPhoneOrName() {
        final User u = newUser("+919900000020", "carol@nj.local", UserRole.JOBSEEKER);
        u.setFullName("Carol Singh");
        users.save(u);

        assertThat(users.search("carol", PageRequest.of(0, 5)).getContent()).isNotEmpty();
        assertThat(users.search("Singh", PageRequest.of(0, 5)).getContent()).isNotEmpty();
        assertThat(users.search("9900000020", PageRequest.of(0, 5)).getContent()).isNotEmpty();
        assertThat(users.search("zzznomatch", PageRequest.of(0, 5)).getContent()).isEmpty();
    }

    @Test
    void touchLastLoginUpdatesTimestamp() {
        final User u = users.save(newUser("+919900000030", "ts@nj.local", UserRole.JOBSEEKER));
        final OffsetDateTime now = OffsetDateTime.now();
        final int updated = users.touchLastLogin(u.getId(), now);
        assertThat(updated).isEqualTo(1);

        final User fresh = users.findById(u.getId()).orElseThrow();
        assertThat(fresh.getLastLoginAt()).isNotNull();
    }

    @Test
    void updateStatusModifiesRow() {
        final User u = users.save(newUser("+919900000040", "status@nj.local", UserRole.JOBSEEKER));
        users.updateStatus(u.getId(), UserStatus.SUSPENDED);
        final User fresh = users.findById(u.getId()).orElseThrow();
        assertThat(fresh.getStatus()).isEqualTo(UserStatus.SUSPENDED);
    }

    private static User newUser(final String phone, final String email, final UserRole role) {
        final User u = new User();
        u.setPhone(phone);
        u.setEmail(email);
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setFullName("Test " + UUID.randomUUID().toString().substring(0, 6));
        u.setLocale("en");
        u.setNotificationPrefs(User.defaultNotificationPrefs());
        return u;
    }
}
