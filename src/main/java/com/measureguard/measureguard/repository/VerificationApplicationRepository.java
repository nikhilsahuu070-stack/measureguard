package com.measureguard.measureguard.repository;

import com.measureguard.measureguard.entity.VerificationApplication;
import com.measureguard.measureguard.enums.ApplicationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VerificationApplicationRepository extends JpaRepository<VerificationApplication, Long> {

    @EntityGraph(attributePaths = {"machine", "machine.shop", "applicant", "assignedOfficer"})
    Optional<VerificationApplication> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"machine", "machine.shop", "applicant", "assignedOfficer"})
    Optional<VerificationApplication> findByApplicationNumber(String applicationNumber);

    @EntityGraph(attributePaths = {"machine", "machine.shop", "assignedOfficer"})
    List<VerificationApplication> findByApplicantIdOrderByIdDesc(Long applicantId);

    @EntityGraph(attributePaths = {"machine", "machine.shop", "applicant", "assignedOfficer"})
    List<VerificationApplication> findByAssignedOfficerIdOrderByIdDesc(Long officerId);

    @EntityGraph(attributePaths = {"machine", "machine.shop", "applicant", "assignedOfficer"})
    List<VerificationApplication> findAllByOrderByIdDesc();

    List<VerificationApplication> findByStatusOrderByIdDesc(ApplicationStatus status);
}