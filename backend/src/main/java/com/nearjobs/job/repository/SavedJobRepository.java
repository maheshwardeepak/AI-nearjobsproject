package com.nearjobs.job.repository;

import com.nearjobs.job.domain.SavedJob;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface SavedJobRepository extends JpaRepository<SavedJob, UUID> {
    Optional<SavedJob> findByJobseekerIdAndJobId(UUID jobseekerId, UUID jobId);
    boolean existsByJobseekerIdAndJobId(UUID jobseekerId, UUID jobId);
    void deleteByJobseekerIdAndJobId(UUID jobseekerId, UUID jobId);
    Page<SavedJob> findByJobseekerId(UUID jobseekerId, Pageable pageable);
    long countByJobseekerId(UUID jobseekerId);
}
