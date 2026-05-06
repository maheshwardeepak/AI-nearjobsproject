package com.nearjobs.auth.repository;

import com.nearjobs.auth.domain.OtpPurpose;
import com.nearjobs.auth.domain.OtpToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.UUID;

@Repository
public interface OtpTokenRepository extends JpaRepository<OtpToken, UUID> {

    /**
     * Count OTPs of a given purpose issued for a phone since a cutoff. Used by
     * the rate-limiter to enforce {@code OTP_SEND_RATE_PER_HOUR}.
     */
    long countByPhoneAndPurposeAndCreatedAtAfter(String phone, OtpPurpose purpose, OffsetDateTime since);

    long countByEmailAndPurposeAndCreatedAtAfter(String email, OtpPurpose purpose, OffsetDateTime since);

    @Modifying
    @Query("delete from OtpToken o where o.expiresAt < :cutoff")
    int purgeExpired(@Param("cutoff") OffsetDateTime cutoff);
}
