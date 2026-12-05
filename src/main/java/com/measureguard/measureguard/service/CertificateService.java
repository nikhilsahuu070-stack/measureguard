package com.measureguard.measureguard.service;

import com.measureguard.measureguard.entity.Certificate;
import com.measureguard.measureguard.entity.CertificateHistory;
import com.measureguard.measureguard.entity.Inspection;
import com.measureguard.measureguard.entity.Machine;
import com.measureguard.measureguard.entity.VerificationApplication;
import com.measureguard.measureguard.enums.ApplicationStatus;
import com.measureguard.measureguard.enums.CertificateStatus;
import com.measureguard.measureguard.enums.InspectionResult;
import com.measureguard.measureguard.enums.MachineStatus;
import com.measureguard.measureguard.enums.Role;
import com.measureguard.measureguard.repository.CertificateHistoryRepository;
import com.measureguard.measureguard.repository.CertificateRepository;
import com.measureguard.measureguard.repository.MachineRepository;
import com.measureguard.measureguard.repository.VerificationApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDate;
import java.time.Year;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class CertificateService {

    private final CertificateRepository certificateRepository;
    private final CertificateHistoryRepository historyRepository;
    private final MachineRepository machineRepository;
    private final VerificationApplicationRepository applicationRepository;
    private final SystemRuleService systemRuleService;

    public CertificateService(
            CertificateRepository certificateRepository,
            CertificateHistoryRepository historyRepository,
            MachineRepository machineRepository,
            VerificationApplicationRepository applicationRepository,
            SystemRuleService systemRuleService) {
        this.certificateRepository = certificateRepository;
        this.historyRepository = historyRepository;
        this.machineRepository = machineRepository;
        this.applicationRepository = applicationRepository;
        this.systemRuleService = systemRuleService;
    }

    @Transactional
    public Certificate issueCertificateForInspection(Inspection inspection) {
        if (inspection.getResult() != InspectionResult.PASS) {
            throw new IllegalArgumentException("Certificates can only be issued for PASSED inspections.");
        }

        Optional<Certificate> existing = certificateRepository.findByInspectionId(inspection.getId());
        if (existing.isPresent()) {
            return existing.get();
        }

        Machine machine = inspection.getMachine();
        LocalDate issueDate = LocalDate.now();
        int validityDays = systemRuleService.getCertificateValidityDays();
        LocalDate expiryDate = issueDate.plusDays(validityDays);

        String certNumber = "CERT-" + Year.now().getValue() + "-"
                + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        Certificate cert = new Certificate();
        cert.setCertificateNumber(certNumber);
        cert.setInspection(inspection);
        cert.setMachine(machine);
        if (inspection.getInspector().getRole() == Role.GATC) {
            cert.setTestingCenter(inspection.getInspector());
        }
        cert.setIssueDate(issueDate);
        cert.setExpiryDate(expiryDate);
        cert.setStatus(CertificateStatus.ACTIVE);
        cert.setQrCodePath("/public/qr/certificate/" + certNumber);
        cert.setVerificationHash(computeHash(certNumber, machine.getMachineCode(), machine.getSerialNumber(), issueDate));
        cert = certificateRepository.save(cert);

        recordHistory(cert, machine, "ISSUED", "Certificate issued after passed inspection",
                inspection.getInspector().getEmail());

        if (inspection.getApplication() != null) {
            VerificationApplication app = inspection.getApplication();
            app.setStatus(ApplicationStatus.CERTIFICATE_ISSUED);
            applicationRepository.save(app);
        }

        return cert;
    }

    public Optional<Certificate> findByCertificateNumber(String certNumber) {
        return certificateRepository.findByCertificateNumber(certNumber);
    }

    public Optional<Certificate> findLatestForMachine(Long machineId) {
        return certificateRepository.findTopByMachineIdOrderByIdDesc(machineId);
    }

    @Transactional
    public void revokeCertificate(Long certificateId, String reason, String adminEmail) {
        Certificate cert = certificateRepository.findById(certificateId)
                .orElseThrow(() -> new IllegalArgumentException("Certificate not found."));
        cert.setStatus(CertificateStatus.REVOKED);
        certificateRepository.save(cert);

        if (cert.getMachine() != null) {
            Machine m = cert.getMachine();
            m.setStatus(MachineStatus.REVOKED);
            machineRepository.save(m);
            recordHistory(cert, m, "REVOKED", reason, adminEmail);
        }
    }

    private void recordHistory(Certificate cert, Machine machine, String action, String notes, String actor) {
        CertificateHistory h = new CertificateHistory();
        h.setCertificate(cert);
        h.setMachine(machine);
        h.setCertificateNumber(cert.getCertificateNumber());
        h.setStatusAtRecord(cert.getStatus());
        h.setAction(action);
        h.setNotes(notes);
        h.setRecordedBy(actor);
        historyRepository.save(h);
    }

    private String computeHash(String certNo, String machineCode, String serial, LocalDate issueDate) {
        try {
            String raw = certNo + "|" + machineCode + "|" + serial + "|" + issueDate;
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest).substring(0, 16).toUpperCase();
        } catch (Exception e) {
            return UUID.randomUUID().toString().substring(0, 16).toUpperCase();
        }
    }
}