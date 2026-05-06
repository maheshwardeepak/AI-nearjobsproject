package com.nearjobs.user.repository;

import com.nearjobs.user.domain.JobseekerProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface JobseekerProfileRepository extends JpaRepository<JobseekerProfile, UUID> {
    Optional<JobseekerProfile> findByUserId(UUID userId);
    boolean existsByUserId(UUID userId);
}
