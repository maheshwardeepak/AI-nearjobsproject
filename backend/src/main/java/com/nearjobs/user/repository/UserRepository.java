package com.nearjobs.user.repository;

import com.nearjobs.user.domain.User;
import com.nearjobs.user.domain.UserRole;
import com.nearjobs.user.domain.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByPhone(String phone);
    Optional<User> findByEmail(String email);

    boolean existsByPhone(String phone);
    boolean existsByEmail(String email);

    Page<User> findByRole(UserRole role, Pageable pageable);
    Page<User> findByStatus(UserStatus status, Pageable pageable);
    long countByRole(UserRole role);
    long countByStatus(UserStatus status);

    @Query("""
           select u from User u
           where (lower(u.fullName) like lower(concat('%', :q, '%'))
                  or u.phone like concat('%', :q, '%')
                  or lower(u.email) like lower(concat('%', :q, '%')))
           """)
    Page<User> search(@Param("q") String query, Pageable pageable);

    @Modifying
    @Query("update User u set u.lastLoginAt = :at where u.id = :id")
    int touchLastLogin(@Param("id") UUID id, @Param("at") OffsetDateTime at);

    @Modifying
    @Query("update User u set u.status = :status where u.id = :id")
    int updateStatus(@Param("id") UUID id, @Param("status") UserStatus status);
}
