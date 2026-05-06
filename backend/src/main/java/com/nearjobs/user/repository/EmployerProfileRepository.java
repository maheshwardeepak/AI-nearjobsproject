package com.nearjobs.user.repository;

import com.nearjobs.user.domain.EmployerProfile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface EmployerProfileRepository extends JpaRepository<EmployerProfile, UUID> {
    Optional<EmployerProfile> findByUserId(UUID userId);
    boolean existsByUserId(UUID userId);
    Page<EmployerProfile> findByVerified(boolean verified, Pageable pageable);
    long countByVerified(boolean verified);
}
