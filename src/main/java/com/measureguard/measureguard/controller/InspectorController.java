package com.measureguard.measureguard.controller;

import com.measureguard.measureguard.entity.Certificate;
import com.measureguard.measureguard.entity.Machine;
import com.measureguard.measureguard.entity.User;
import com.measureguard.measureguard.enums.ApplicationStatus;
import com.measureguard.measureguard.enums.InspectionResult;
import com.measureguard.measureguard.enums.InspectionStatus;
import com.measureguard.measureguard.repository.CertificateRepository;
import com.measureguard.measureguard.repository.InspectionChecklistRepository;
import com.measureguard.measureguard.repository.InspectionRepository;
import com.measureguard.measureguard.repository.MachineRepository;
import com.measureguard.measureguard.repository.VerificationApplicationRepository;
import com.measureguard.measureguard.service.AuthService;
import com.measureguard.measureguard.service.InspectionService;
import com.measureguard.measureguard.service.VisitService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/inspector")
public class InspectorController {

    private final InspectionService inspectionService;
    private final VisitService visitService;
    private final AuthService authService;
    private final VerificationApplicationRepository applicationRepository;
    private final InspectionChecklistRepository checklistRepository;
    private final InspectionRepository inspectionRepository;
    private final MachineRepository machineRepository;
    private final CertificateRepository certificateRepository;

    public InspectorController(
            InspectionService inspectionService,
            VisitService visitService,
            AuthService authService,
            VerificationApplicationRepository applicationRepository,
            InspectionChecklistRepository checklistRepository,
            InspectionRepository inspectionRepository,
            MachineRepository machineRepository,
            CertificateRepository certificateRepository) {
        this.inspectionService = inspectionService;
        this.visitService = visitService;
        this.authService = authService;
        this.applicationRepository = applicationRepository;
        this.checklistRepository = checklistRepository;
        this.inspectionRepository = inspectionRepository;
        this.machineRepository = machineRepository;
        this.certificateRepository = certificateRepository;
    }

    @GetMapping("/dashboard")
    public String showDashboard(Principal principal, Model model) {
        User inspector = authService.getUserByEmail(principal.getName());
        var assigned = applicationRepository.findByAssignedOfficerIdOrderByIdDesc(inspector.getId());
        var waitingMachines = inspectionService.getMachinesWaitingForInspection();
        var inProgress = inspectionService.getInProgressInspections();
        var history = inspectionRepository.findByInspectorIdOrderByIdDesc(inspector.getId());

        model.addAttribute("currentUser", inspector);
        model.addAttribute("assignedApplications", assigned);
        model.addAttribute("machines", waitingMachines);
        model.addAttribute("inProgressInspections", inProgress);
        model.addAttribute("inspectionHistory", history);
        model.addAttribute("assignedCount", assigned.size());
        model.addAttribute("waitingCount", waitingMachines.size());
        model.addAttribute("inProgressCount", inProgress.size());
        model.addAttribute("completedCount", history.stream()
                .filter(i -> i.getStatus() == InspectionStatus.COMPLETED)
                .count());
        return "inspector/dashboard";
    }

    @GetMapping("/scan")
    public String scanQrPage(
            Principal principal,
            @RequestParam(required = false) String code,
            Model model) {

        User inspector = authService.getUserByEmail(principal.getName());
        model.addAttribute("currentUser", inspector);
        model.addAttribute("rawCode", code);

        if (code != null && !code.isBlank()) {
            String extracted = extractCode(code.trim());
            Machine machine = null;
            Certificate cert = null;

            if (extracted.toUpperCase().startsWith("CERT-")) {
                cert = certificateRepository.findByCertificateNumber(extracted).orElse(null);
                if (cert != null) {
                    machine = cert.getMachine() != null ? cert.getMachine() : cert.getInspection().getMachine();
                    machine = machineRepository.findByMachineCode(machine.getMachineCode()).orElse(machine);
                }
            } else {
                machine = machineRepository.findByMachineCode(extracted).orElse(null);
                if (machine != null) {
                    cert = certificateRepository.findTopByMachineIdOrderByIdDesc(machine.getId()).orElse(null);
                }
            }

            if (machine == null) {
                model.addAttribute("lookupError", "No instrument found for code: " + extracted);
            } else {
                final Long machineId = machine.getId();
                var assignedApp = applicationRepository.findByAssignedOfficerIdOrderByIdDesc(inspector.getId())
                        .stream()
                        .filter(a -> a.getMachine().getId().equals(machineId)
                                && (a.getStatus() == ApplicationStatus.SCHEDULED
                                || a.getStatus() == ApplicationStatus.INSPECTION_IN_PROGRESS))
                        .findFirst()
                        .orElse(null);

                var activeInspection = inspectionRepository.findByMachineId(machineId)
                        .stream()
                        .filter(i -> i.getStatus() == InspectionStatus.IN_PROGRESS)
                        .findFirst()
                        .orElse(null);

                model.addAttribute("scannedMachine", machine);
                model.addAttribute("scannedCertificate", cert);
                model.addAttribute("assignedApplication", assignedApp);
                model.addAttribute("activeInspection", activeInspection);
            }
        }
        return "inspector/qr-scanner";
    }

    private String extractCode(String input) {
        if (input.contains("/")) {
            String cleaned = input.endsWith("/") ? input.substring(0, input.length() - 1) : input;
            return cleaned.substring(cleaned.lastIndexOf('/') + 1);
        }
        return input;
    }

    @PostMapping("/applications/{appId}/start")
    public String startAssignedInspection(
            Principal principal,
            @PathVariable Long appId,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            RedirectAttributes redirectAttributes) {
        try {
            long inspectionId = inspectionService.startInspectionForApplication(
                    appId, principal.getName(), latitude, longitude);
            return "redirect:/inspector/inspection/" + inspectionId;
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/inspector/dashboard";
        }
    }

    @PostMapping("/start-inspection/{machineId}")
    public String startInspection(
            Principal principal,
            @PathVariable Long machineId,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            RedirectAttributes redirectAttributes) {
        try {
            long inspectionId = inspectionService.startInspection(machineId, principal.getName(), latitude, longitude);
            return "redirect:/inspector/inspection/" + inspectionId;
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
            return "redirect:/inspector/dashboard";
        }
    }

    @GetMapping("/inspection/{inspectionId}")
    public String showInspectionForm(@PathVariable Long inspectionId, Model model) {
        model.addAttribute("inspection", inspectionService.getInspectionById(inspectionId));
        model.addAttribute("visit", visitService.getVisitByInspectionId(inspectionId));
        model.addAttribute("checklistItems", checklistRepository.findByActiveTrueOrderByDisplayOrderAscIdAsc());
        model.addAttribute("submitUrl", "/inspector/inspection/" + inspectionId + "/submit");
        model.addAttribute("backUrl", "/inspector/dashboard");
        return "inspector/inspection-form";
    }

    @PostMapping("/inspection/{inspectionId}/submit")
    public String submitInspection(
            @PathVariable Long inspectionId,
            @RequestParam BigDecimal testWeight,
            @RequestParam BigDecimal observedWeight,
            @RequestParam(required = false) BigDecimal allowedError,
            @RequestParam InspectionResult result,
            @RequestParam(required = false) String stampNumber,
            @RequestParam(value = "checkedItems", required = false) List<String> checkedItems,
            @RequestParam(required = false) String remarks,
            @RequestParam(value = "photo", required = false) MultipartFile photo,
            RedirectAttributes redirectAttributes) {
        try {
            inspectionService.completeInspection(
                    inspectionId, testWeight, observedWeight, allowedError,
                    result, stampNumber, checkedItems, remarks, photo);
            redirectAttributes.addFlashAttribute("successMessage", "Inspection completed and visit evidence saved!");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
            return "redirect:/inspector/inspection/" + inspectionId;
        }
        return "redirect:/inspector/dashboard";
    }
}