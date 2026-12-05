package com.measureguard.measureguard.repository;

import com.measureguard.measureguard.entity.Certificate;
import com.measureguard.measureguard.enums.CertificateStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {

    @EntityGraph(attributePaths = {"machine", "machine.shop", "inspection", "inspection.machine", "inspection.machine.shop", "inspection.inspector"})
    Optional<Certificate> findByCertificateNumber(String certificateNumber);

    @EntityGraph(attributePaths = {"machine", "machine.shop", "inspection", "inspection.machine", "inspection.machine.shop", "inspection.inspector"})
    Optional<Certificate> findByInspectionId(Long inspectionId);

    @EntityGraph(attributePaths = {"machine", "machine.shop", "inspection", "inspection.inspector"})
    Optional<Certificate> findTopByMachineIdOrderByIdDesc(Long machineId);

    List<Certificate> findByStatusAndExpiryDateBefore(CertificateStatus status, LocalDate date);

    List<Certificate> findByStatusAndExpiryDateBetween(CertificateStatus status, LocalDate start, LocalDate end);

    long countByMachineShopOwnerIdAndStatus(Long ownerId, CertificateStatus status);

    long countByMachineShopOwnerIdAndStatusAndExpiryDateBetween(Long ownerId, CertificateStatus status, LocalDate start, LocalDate end);

    long countByStatus(CertificateStatus status);
}