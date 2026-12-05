package com.measureguard.measureguard.repository;

import com.measureguard.measureguard.entity.CitizenReport;
import com.measureguard.measureguard.enums.ReportStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CitizenReportRepository extends JpaRepository<CitizenReport, Long> {

    @EntityGraph(attributePaths = {"machine", "machine.shop"})
    List<CitizenReport> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {"machine", "machine.shop"})
    List<CitizenReport> findByStatusOrderByIdDesc(ReportStatus status);
}