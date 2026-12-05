package com.measureguard.measureguard.service;

import com.measureguard.measureguard.entity.Inspection;
import com.measureguard.measureguard.entity.Machine;
import com.measureguard.measureguard.entity.User;
import com.measureguard.measureguard.entity.VerificationApplication;
import com.measureguard.measureguard.enums.ApplicationStatus;
import com.measureguard.measureguard.enums.InspectionResult;
import com.measureguard.measureguard.enums.InspectionStatus;
import com.measureguard.measureguard.enums.MachineStatus;
import com.measureguard.measureguard.enums.Role;
import com.measureguard.measureguard.repository.InspectionRepository;
import com.measureguard.measureguard.repository.MachineRepository;
import com.measureguard.measureguard.repository.UserRepository;
import com.measureguard.measureguard.repository.VerificationApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class InspectionService {

    private final MachineRepository machineRepository;
    private final InspectionRepository inspectionRepository;
    private final UserRepository userRepository;
    private final VerificationApplicationRepository applicationRepository;
    private final VisitService visitService;
    private final CertificateService certificateService;

    public InspectionService(
            MachineRepository machineRepository,
            InspectionRepository inspectionRepository,
            UserRepository userRepository,
            VerificationApplicationRepository applicationRepository,
            VisitService visitService,
            CertificateService certificateService) {
        this.machineRepository = machineRepository;
        this.inspectionRepository = inspectionRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.visitService = visitService;
        this.certificateService = certificateService;
    }

    public List<Machine> getMachinesWaitingForInspection() {
        return machineRepository.findByStatus(MachineStatus.REGISTERED);
    }

    public List<Inspection> getInProgressInspections() {
        return inspectionRepository.findByStatusOrderByIdDesc(InspectionStatus.IN_PROGRESS);
    }

    public Inspection getInspectionById(Long inspectionId) {
        return inspectionRepository.findWithDetailsById(inspectionId)
                .orElseThrow(() -> new IllegalArgumentException("Inspection record not found."));
    }

    @Transactional
    public long startInspection(Long machineId, String inspectorEmail, Double latitude, Double longitude) {
        Machine machine = machineRepository.findById(machineId)
                .orElseThrow(() -> new IllegalArgumentException("Machine not found."));

        if (machine.getStatus() != MachineStatus.REGISTERED) {
            throw new IllegalArgumentException("This machine is not waiting for inspection.");
        }

        User inspector = userRepository.findByEmail(inspectorEmail)
                .orElseThrow(() -> new IllegalArgumentException("Inspector account not found."));

        if (inspector.getRole() != Role.INSPECTOR && inspector.getRole() != Role.GATC) {
            throw new IllegalArgumentException("This user is not an inspector or GATC.");
        }

        Inspection inspection = new Inspection();
        inspection.setMachine(machine);
        inspection.setInspector(inspector);
        inspection.setStatus(InspectionStatus.IN_PROGRESS);
        inspection.setInspectionDate(LocalDateTime.now());
        Inspection savedInspection = inspectionRepository.save(inspection);

        visitService.startVisit(savedInspection, inspector, latitude, longitude);

        machine.setStatus(MachineStatus.INSPECTION_PENDING);
        machineRepository.save(machine);

        return savedInspection.getId();
    }

    @Transactional
    public long startInspectionForApplication(Long applicationId, String officerEmail, Double latitude, Double longitude) {
        VerificationApplication app = applicationRepository.findWithDetailsById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found."));

        User officer = userRepository.findByEmail(officerEmail)
                .orElseThrow(() -> new IllegalArgumentException("Officer account not found."));

        if (app.getAssignedOfficer() == null || !app.getAssignedOfficer().getId().equals(officer.getId())) {
            throw new IllegalArgumentException("This application is not assigned to you.");
        }

        if (app.getStatus() == ApplicationStatus.INSPECTION_IN_PROGRESS) {
            return inspectionRepository.findByMachineId(app.getMachine().getId()).stream()
                    .filter(i -> i.getStatus() == InspectionStatus.IN_PROGRESS)
                    .map(Inspection::getId)
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("In-progress inspection not found."));
        }

        if (app.getStatus() != ApplicationStatus.SCHEDULED) {
            throw new IllegalArgumentException("Application must be SCHEDULED before starting inspection.");
        }

        Inspection inspection = new Inspection();
        inspection.setMachine(app.getMachine());
        inspection.setApplication(app);
        inspection.setInspector(officer);
        inspection.setStatus(InspectionStatus.IN_PROGRESS);
        inspection.setInspectionDate(LocalDateTime.now());
        Inspection saved = inspectionRepository.save(inspection);

        visitService.startVisit(saved, officer, latitude, longitude);

        app.setStatus(ApplicationStatus.INSPECTION_IN_PROGRESS);
        applicationRepository.save(app);

        Machine machine = app.getMachine();
        machine.setStatus(MachineStatus.INSPECTION_PENDING);
        machineRepository.save(machine);

        return saved.getId();
    }

    @Transactional
    public void completeInspection(
            Long inspectionId,
            BigDecimal testWeight,
            BigDecimal observedWeight,
            BigDecimal allowedError,
            InspectionResult result,
            String stampNumber,
            List<String> checkedItems,
            String remarks,
            MultipartFile photo) {

        Inspection inspection = inspectionRepository.findWithDetailsById(inspectionId)
                .orElseThrow(() -> new IllegalArgumentException("Inspection record not found."));

        if (inspection.getStatus() != InspectionStatus.IN_PROGRESS) {
            throw new IllegalArgumentException("This inspection is not currently in progress.");
        }
        if (testWeight == null || testWeight.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Reference weight must be greater than zero.");
        }
        if (observedWeight == null || observedWeight.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Measured weight must be greater than zero.");
        }
        if (result == null) {
            throw new IllegalArgumentException("Please select PASS or FAIL.");
        }
        if (result == InspectionResult.FAIL && (remarks == null || remarks.isBlank())) {
            throw new IllegalArgumentException("Remarks are required when inspection result is FAIL.");
        }

        BigDecimal effectiveAllowed = (allowedError != null && allowedError.compareTo(BigDecimal.ZERO) >= 0)
                ? allowedError
                : new BigDecimal("0.010");

        BigDecimal errorValue = observedWeight.subtract(testWeight);
        boolean withinLimit = errorValue.abs().compareTo(effectiveAllowed) <= 0;

        inspection.setTestWeight(testWeight);
        inspection.setObservedWeight(observedWeight);
        inspection.setErrorValue(errorValue);
        inspection.setAllowedError(effectiveAllowed);
        inspection.setWithinAllowedLimit(withinLimit);
        inspection.setResult(result);
        inspection.setStampNumber(stampNumber != null ? stampNumber.trim() : null);
        inspection.setChecklistNotes(checkedItems != null && !checkedItems.isEmpty()
                ? String.join("; ", checkedItems)
                : "No checklist items selected");
        inspection.setRemarks(remarks != null ? remarks.trim() : null);
        inspection.setStatus(InspectionStatus.COMPLETED);
        inspection.setInspectionDate(LocalDateTime.now());
        inspectionRepository.save(inspection);

        Machine machine = inspection.getMachine();
        machine.setStatus(result == InspectionResult.PASS ? MachineStatus.VERIFIED : MachineStatus.FAILED);
        machineRepository.save(machine);

        if (inspection.getApplication() != null) {
            VerificationApplication app = inspection.getApplication();
            app.setStatus(result == InspectionResult.PASS ? ApplicationStatus.VERIFIED : ApplicationStatus.FAILED);
            applicationRepository.save(app);
        }

        visitService.completeVisit(inspectionId, photo);

        if (result == InspectionResult.PASS) {
            certificateService.issueCertificateForInspection(inspection);
        }
    }
}