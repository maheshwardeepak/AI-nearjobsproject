package com.nearjobs.job.repository;

import com.nearjobs.job.domain.Job;
import com.nearjobs.job.domain.JobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface JobRepository extends JpaRepository<Job, UUID>, JobSearchRepository {

    Optional<Job> findBySlug(String slug);

    boolean existsBySlug(String slug);

    Page<Job> findByEmployerIdAndStatus(UUID employerId, JobStatus status, Pageable pageable);

    Page<Job> findByEmployerId(UUID employerId, Pageable pageable);

    Page<Job> findByStatus(JobStatus status, Pageable pageable);

    long countByEmployerIdAndStatus(UUID employerId, JobStatus status);

    long countByStatus(JobStatus status);

    @Modifying
    @Query("update Job j set j.viewCount = j.viewCount + 1 where j.id = :id")
    int incrementViewCount(@Param("id") UUID id);

    @Modifying
    @Query("update Job j set j.status = :status where j.id = :id")
    int updateStatus(@Param("id") UUID id, @Param("status") JobStatus status);
}
