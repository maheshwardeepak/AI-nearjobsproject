package com.nearjobs.application.repository;

import com.nearjobs.application.domain.Application;
import com.nearjobs.application.domain.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    Optional<Application> findByJobIdAndJobseekerId(UUID jobId, UUID jobseekerId);
    boolean existsByJobIdAndJobseekerId(UUID jobId, UUID jobseekerId);

    Page<Application> findByJobseekerId(UUID jobseekerId, Pageable pageable);
    Page<Application> findByJobseekerIdAndStatus(UUID jobseekerId, ApplicationStatus status, Pageable pageable);

    Page<Application> findByJobId(UUID jobId, Pageable pageable);
    Page<Application> findByJobIdAndStatus(UUID jobId, ApplicationStatus status, Pageable pageable);

    Page<Application> findByJob_Employer_Id(UUID employerId, Pageable pageable);

    long countByJobId(UUID jobId);
    long countByJobseekerId(UUID jobseekerId);
    long countByStatus(ApplicationStatus status);
}
