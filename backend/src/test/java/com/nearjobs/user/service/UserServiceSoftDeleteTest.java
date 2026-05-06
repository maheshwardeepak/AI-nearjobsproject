package com.nearjobs.user.service;

import com.nearjobs.common.exception.NotFoundException;
import com.nearjobs.support.AbstractIntegrationTest;
import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;
import com.nearjobs.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserServiceSoftDeleteTest extends AbstractIntegrationTest {

    @Autowired UserService userService;
    @Autowired UserRepository users;

    @Test
    void deleteSelfAnonymisesPiiAndMarksDeleted() {
        final User u = new User();
        u.setPhone("+91990000" + (System.nanoTime() % 100_000));
        u.setEmail("delete-me-" + System.nanoTime() + "@nj.test");
        u.setFullName("Bye");
        u.setRole(UserRole.JOBSEEKER);
        u.setStatus(UserStatus.ACTIVE);
        u.setNotificationPrefs(User.defaultNotificationPrefs());
        final User saved = users.save(u);

        userService.deleteSelf(saved.getId());

        final User reloaded = users.findById(saved.getId()).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(UserStatus.DELETED);
        assertThat(reloaded.getEmail()).isNull();
        assertThat(reloaded.getFullName()).isNull();
        assertThat(reloaded.getProfilePictureUrl()).isNull();
        assertThat(reloaded.getPhone()).startsWith("deleted:");

        // Public projection lookup must now refuse.
        assertThatThrownBy(() -> userService.findById(saved.getId()))
                .isInstanceOf(NotFoundException.class);

        users.deleteById(saved.getId());
    }
}
