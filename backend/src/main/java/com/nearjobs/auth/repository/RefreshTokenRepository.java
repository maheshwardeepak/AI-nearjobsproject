package com.nearjobs.auth.repository;

import com.nearjobs.auth.domain.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findByUserIdAndRevokedAtIsNull(UUID userId);

    @Modifying
    @Query("update RefreshToken r set r.revokedAt = :at where r.user.id = :userId and r.revokedAt is null")
    int revokeAllForUser(@Param("userId") UUID userId, @Param("at") OffsetDateTime at);

    @Modifying
    @Query("delete from RefreshToken r where r.expiresAt < :cutoff")
    int purgeExpired(@Param("cutoff") OffsetDateTime cutoff);
}
