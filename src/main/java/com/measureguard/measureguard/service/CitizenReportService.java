package com.measureguard.measureguard.service;

import com.measureguard.measureguard.entity.CitizenReport;
import com.measureguard.measureguard.entity.Machine;
import com.measureguard.measureguard.enums.MachineStatus;
import com.measureguard.measureguard.enums.ReportStatus;
import com.measureguard.measureguard.repository.CitizenReportRepository;
import com.measureguard.measureguard.repository.MachineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CitizenReportService {

    private final CitizenReportRepository reportRepository;
    private final MachineRepository machineRepository;
    private final NotificationService notificationService;

    public CitizenReportService(
            CitizenReportRepository reportRepository,
            MachineRepository machineRepository,
            NotificationService notificationService) {
        this.reportRepository = reportRepository;
        this.machineRepository = machineRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public CitizenReport submitReport(String machineCode, String reporterName, String reporterContact, String description) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Please describe the suspected problem.");
        }

        Machine machine = machineRepository.findByMachineCode(machineCode)
                .orElseThrow(() -> new IllegalArgumentException("Instrument not found: " + machineCode));

        CitizenReport report = new CitizenReport();
        report.setMachine(machine);
        report.setReporterName(reporterName != null && !reporterName.isBlank() ? reporterName.trim() : "Anonymous Citizen");
        report.setReporterContact(reporterContact != null ? reporterContact.trim() : null);
        report.setDescription(description.trim());
        report.setStatus(ReportStatus.OPEN);
        report = reportRepository.save(report);

        // Decrease trust score without automatically revoking certificate
        int currentScore = machine.getTrustScore() != null ? machine.getTrustScore() : 100;
        machine.setTrustScore(Math.max(0, currentScore - 10));
        machineRepository.save(machine);

        return report;
    }

    public List<CitizenReport> getAllReports() {
        return reportRepository.findAllByOrderByIdDesc();
    }

    @Transactional
    public void reviewReport(Long reportId, ReportStatus newStatus, String adminNotes) {
        CitizenReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new IllegalArgumentException("Report not found."));

        report.setStatus(newStatus);
        report.setAdminNotes(adminNotes);
        report.setReviewedAt(LocalDateTime.now());
        reportRepository.save(report);

        if (newStatus == ReportStatus.REVERIFICATION_ORDERED) {
            Machine machine = report.getMachine();
            machine.setStatus(MachineStatus.REVERIFICATION_REQUIRED);
            machineRepository.save(machine);

            notificationService.notify(
                    machine.getShop().getOwner(),
                    "Reverification Ordered: " + machine.getMachineCode(),
                    "Admin ordered reverification following a citizen review. Notes: "
                            + (adminNotes != null ? adminNotes : "Please apply for reverification."),
                    "/shopkeeper/applications/new?machineId=" + machine.getId()
            );
        }
    }
}