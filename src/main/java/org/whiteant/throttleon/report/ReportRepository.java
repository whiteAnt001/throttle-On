package org.whiteant.throttleon.report;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReportRepository extends JpaRepository<Report, Long> {

    boolean existsByReporterIdAndTargetTypeAndTargetId(Long reporterId, ReportTarget targetType, Long targetId);

    List<Report> findByResolvedAtIsNullOrderById();

    List<Report> findByTargetTypeAndTargetIdAndResolvedAtIsNull(ReportTarget targetType, Long targetId);
}
