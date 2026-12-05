package com.measureguard.measureguard.service;

import com.measureguard.measureguard.entity.Machine;
import com.measureguard.measureguard.entity.User;
import com.measureguard.measureguard.entity.VerificationApplication;
import com.measureguard.measureguard.enums.ApplicationStatus;
import com.measureguard.measureguard.enums.Role;
import com.measureguard.measureguard.enums.VerificationType;
import com.measureguard.measureguard.repository.MachineRepository;
import com.measureguard.measureguard.repository.UserRepository;
import com.measureguard.measureguard.repository.VerificationApplicationRepository;
import com.measureguard.measureguard.util.FileUploadUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class VerificationApplicationService {

    private final VerificationApplicationRepository applicationRepository;
    private final MachineRepository machineRepository;
    private final UserRepository userRepository;
    private final FileUploadUtil fileUploadUtil;

    public VerificationApplicationService(
            VerificationApplicationRepository applicationRepository,
            MachineRepository machineRepository,
            UserRepository userRepository,
            FileUploadUtil fileUploadUtil) {
        this.applicationRepository = applicationRepository;
        this.machineRepository = machineRepository;
        this.userRepository = userRepository;
        this.fileUploadUtil = fileUploadUtil;
    }

    @Transactional
    public VerificationApplication submitApplication(
            Long machineId,
            VerificationType verificationType,
            LocalDate preferredDate,
            MultipartFile document,
            MultipartFile ownershipProof,
            User applicant) {

        Machine machine = machineRepository.findWithDetailsById(machineId)
                .orElseThrow(() -> new IllegalArgumentException("Instrument not found."));

        if (!machine.getShop().getOwner().getId().equals(applicant.getId())) {
            throw new IllegalArgumentException("You can only apply for your own instruments.");
        }

        String docPath = fileUploadUtil.saveDocument(document, "applications", "doc");
        String proofPath = fileUploadUtil.saveDocument(ownershipProof, "applications", "proof");

        VerificationApplication app = new VerificationApplication();
        app.setApplicationNumber("APP-" + Year.now().getValue() + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        app.setMachine(machine);
        app.setApplicant(applicant);
        app.setVerificationType(verificationType);
        app.setPreferredDate(preferredDate);
        app.setDocumentPath(docPath);
        app.setOwnershipProofPath(proofPath);
        app.setStatus(ApplicationStatus.SUBMITTED);

        return applicationRepository.save(app);
    }

    public List<VerificationApplication> getAllApplications(ApplicationStatus status) {
        if (status != null) {
            return applicationRepository.findAllByOrderByIdDesc().stream()
                    .filter(a -> a.getStatus() == status)
                    .toList();
        }
        return applicationRepository.findAllByOrderByIdDesc();
    }

    public VerificationApplication getById(Long id) {
        return applicationRepository.findWithDetailsById(id)
                .orElseThrow(() -> new IllegalArgumentException("Application not found."));
    }

    @Transactional
    public void scrutinize(Long id, boolean approve, BigDecimal feeAmount, String remarks, User admin) {
        VerificationApplication app = getById(id);

        if (app.getStatus() != ApplicationStatus.SUBMITTED && app.getStatus() != ApplicationStatus.UNDER_SCRUTINY) {
            throw new IllegalArgumentException("This application has already been scrutinized.");
        }

        app.setReviewedBy(admin);
        app.setScrutinyRemarks(remarks);

        if (approve) {
            if (feeAmount == null || feeAmount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("Fee amount must be greater than zero.");
            }
            app.setFeeAmount(feeAmount);
            app.setStatus(ApplicationStatus.FEE_PENDING);
        } else {
            if (remarks == null || remarks.isBlank()) {
                throw new IllegalArgumentException("Please enter rejection remarks.");
            }
            app.setStatus(ApplicationStatus.REJECTED);
        }

        applicationRepository.save(app);
    }

    public List<User> getAssignableOfficers() {
        List<User> officers = new ArrayList<>();
        officers.addAll(userRepository.findByRole(Role.INSPECTOR));
        officers.addAll(userRepository.findByRole(Role.GATC));
        return officers;
    }

    @Transactional
    public void assignOfficerOrGatc(
            Long applicationId,
            Long officerId,
            LocalDate scheduledDate,
            LocalTime scheduledTime,
            String instructions) {

        VerificationApplication app = getById(applicationId);
        if (app.getStatus() != ApplicationStatus.PAID) {
            throw new IllegalArgumentException("Application must be PAID before officer allocation.");
        }

        User officer = userRepository.findById(officerId)
                .orElseThrow(() -> new IllegalArgumentException("Selected officer/GATC not found."));

        if (officer.getRole() != Role.INSPECTOR && officer.getRole() != Role.GATC) {
            throw new IllegalArgumentException("Assigned user must be an Inspector or GATC.");
        }

        app.setAssignedOfficer(officer);
        app.setScheduledDate(scheduledDate);
        app.setScheduledTime(scheduledTime);
        app.setAssignmentInstructions(instructions);
        app.setStatus(ApplicationStatus.SCHEDULED);
        applicationRepository.save(app);
    }
}