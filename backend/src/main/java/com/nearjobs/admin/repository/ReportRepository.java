package com.nearjobs.admin.repository;

import com.nearjobs.admin.domain.Report;
import com.nearjobs.admin.domain.ReportStatus;
import com.nearjobs.admin.domain.ReportTarget;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface ReportRepository extends JpaRepository<Report, UUID> {
    Page<Report> findByStatus(ReportStatus status, Pageable pageable);
    Page<Report> findByTargetTypeAndTargetId(ReportTarget type, UUID id, Pageable pageable);
    long countByStatus(ReportStatus status);
}
