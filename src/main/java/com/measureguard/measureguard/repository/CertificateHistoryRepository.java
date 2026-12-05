package com.measureguard.measureguard.repository;

import com.measureguard.measureguard.entity.CertificateHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CertificateHistoryRepository extends JpaRepository<CertificateHistory, Long> {

    List<CertificateHistory> findByMachineIdOrderByRecordedAtDesc(Long machineId);
}