package com.measureguard.measureguard.service;

import com.measureguard.measureguard.entity.Certificate;
import com.measureguard.measureguard.entity.CertificateHistory;
import com.measureguard.measureguard.entity.Machine;
import com.measureguard.measureguard.entity.User;
import com.measureguard.measureguard.enums.CertificateStatus;
import com.measureguard.measureguard.enums.MachineStatus;
import com.measureguard.measureguard.repository.CertificateHistoryRepository;
import com.measureguard.measureguard.repository.CertificateRepository;
import com.measureguard.measureguard.repository.MachineRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ExpiryTrackingService {

    private final CertificateRepository certificateRepository;
    private final CertificateHistoryRepository historyRepository;
    private final MachineRepository machineRepository;
    private final NotificationService notificationService;
    private final SystemRuleService systemRuleService;

    public ExpiryTrackingService(
            CertificateRepository certificateRepository,
            CertificateHistoryRepository historyRepository,
            MachineRepository machineRepository,
            NotificationService notificationService,
            SystemRuleService systemRuleService) {
        this.certificateRepository = certificateRepository;
        this.historyRepository = historyRepository;
        this.machineRepository = machineRepository;
        this.notificationService = notificationService;
        this.systemRuleService = systemRuleService;
    }

    @Scheduled(cron = "0 0 8 * * *")
    @Transactional
    public String runExpiryCheckNow() {
        LocalDate today = LocalDate.now();
        int reminderDays = systemRuleService.getReverificationReminderDays();

        // 1. Mark expired certificates
        List<Certificate> expiredCerts = certificateRepository
                .findByStatusAndExpiryDateBefore(CertificateStatus.ACTIVE, today);

        for (Certificate cert : expiredCerts) {
            cert.setStatus(CertificateStatus.EXPIRED);
            certificateRepository.save(cert);

            Machine machine = cert.getMachine() != null ? cert.getMachine() : cert.getInspection().getMachine();
            machine.setStatus(MachineStatus.EXPIRED);
            machineRepository.save(machine);

            CertificateHistory history = new CertificateHistory();
            history.setCertificate(cert);
            history.setMachine(machine);
            history.setCertificateNumber(cert.getCertificateNumber());
            history.setStatusAtRecord(CertificateStatus.EXPIRED);
            history.setAction("EXPIRED");
            history.setNotes("Certificate expired on " + cert.getExpiryDate());
            history.setRecordedBy("SYSTEM_SCHEDULER");
            historyRepository.save(history);

            User owner = machine.getShop().getOwner();
            notificationService.notify(
                    owner,
                    "Certificate Expired: " + machine.getMachineCode(),
                    "Certificate " + cert.getCertificateNumber() + " expired on " + cert.getExpiryDate()
                            + ". Please apply for reverification.",
                    "/shopkeeper/applications/new?machineId=" + machine.getId()
            );
        }

        // 2. Send reminders for certificates expiring soon
        List<Certificate> expiringSoon = certificateRepository
                .findByStatusAndExpiryDateBetween(CertificateStatus.ACTIVE, today, today.plusDays(reminderDays));

        for (Certificate cert : expiringSoon) {
            Machine machine = cert.getMachine() != null ? cert.getMachine() : cert.getInspection().getMachine();
            User owner = machine.getShop().getOwner();
            notificationService.notify(
                    owner,
                    "Certificate Expiring Soon: " + machine.getMachineCode(),
                    "Certificate " + cert.getCertificateNumber() + " expires on " + cert.getExpiryDate() + ".",
                    "/shopkeeper/applications/new?machineId=" + machine.getId()
            );
        }

        return "Expiry check complete: " + expiredCerts.size() + " expired, "
                + expiringSoon.size() + " expiring within " + reminderDays + " days.";
    }
}