package com.measureguard.measureguard.controller;

import com.measureguard.measureguard.entity.Certificate;
import com.measureguard.measureguard.entity.Inspection;
import com.measureguard.measureguard.entity.Machine;
import com.measureguard.measureguard.entity.User;
import com.measureguard.measureguard.entity.VerificationApplication;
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
@RequestMapping("/gatc")
public class GatcController {

    private final AuthService authService;
    private final VerificationApplicationRepository applicationRepository;
    private final InspectionRepository inspectionRepository;
    private final MachineRepository machineRepository;
    private final CertificateRepository certificateRepository;
    private final InspectionService inspectionService;
    private final VisitService visitService;
    private final InspectionChecklistRepository checklistRepository;

    public GatcController(
            AuthService authService,
            VerificationApplicationRepository applicationRepository,
            InspectionRepository inspectionRepository,
            MachineRepository machineRepository,
            CertificateRepository certificateRepository,
            InspectionService inspectionService,
            VisitService visitService,
            InspectionChecklistRepository checklistRepository) {
        this.authService = authService;
        this.applicationRepository = applicationRepository;
        this.inspectionRepository = inspectionRepository;
        this.machineRepository = machineRepository;
        this.certificateRepository = certificateRepository;
        this.inspectionService = inspectionService;
        this.visitService = visitService;
        this.checklistRepository = checklistRepository;
    }

    @GetMapping("/dashboard")
    public String showDashboard(
            Principal principal,
            @RequestParam(required = false) String statusFilter,
            @RequestParam(required = false) String lookupCode,
            Model model) {

        User gatcUser = authService.getUserByEmail(principal.getName());
        List<VerificationApplication> allAssigned =
                applicationRepository.findByAssignedOfficerIdOrderByIdDesc(gatcUser.getId());
        List<Inspection> history =
                inspectionRepository.findByInspectorIdOrderByIdDesc(gatcUser.getId());

        long pendingLabTests = allAssigned.stream()
                .filter(a -> a.getStatus() == ApplicationStatus.SCHEDULED
                        || a.getStatus() == ApplicationStatus.INSPECTION_IN_PROGRESS)
                .count();
        long passedCount = history.stream()
                .filter(i -> i.getStatus() == InspectionStatus.COMPLETED && i.getResult() == InspectionResult.PASS)
                .count();
        long failedCount = history.stream()
                .filter(i -> i.getStatus() == InspectionStatus.COMPLETED && i.getResult() == InspectionResult.FAIL)
                .count();
        long completedCount = passedCount + failedCount;
        String passRate = completedCount > 0 ? Math.round((passedCount * 100.0) / completedCount) + "%" : "—";

        List<VerificationApplication> filteredApps = allAssigned;
        if (statusFilter != null && !statusFilter.isBlank()) {
            filteredApps = allAssigned.stream()
                    .filter(a -> a.getStatus().name().equalsIgnoreCase(statusFilter.trim()))
                    .toList();
        }

        // Quick Instrument Lookup by Machine ID or Certificate No.
        if (lookupCode != null && !lookupCode.isBlank()) {
            String clean = lookupCode.trim();
            if (clean.contains("/")) {
                clean = clean.substring(clean.lastIndexOf('/') + 1);
            }
            Machine foundMachine = null;
            Certificate foundCert = null;
            if (clean.toUpperCase().startsWith("CERT-")) {
                foundCert = certificateRepository.findByCertificateNumber(clean).orElse(null);
                if (foundCert != null) {
                    foundMachine = foundCert.getMachine() != null
                            ? foundCert.getMachine()
                            : foundCert.getInspection().getMachine();
                    foundMachine = machineRepository.findByMachineCode(foundMachine.getMachineCode()).orElse(foundMachine);
                }
            } else {
                foundMachine = machineRepository.findByMachineCode(clean).orElse(null);
                if (foundMachine != null) {
                    foundCert = certificateRepository.findTopByMachineIdOrderByIdDesc(foundMachine.getId()).orElse(null);
                }
            }
            if (foundMachine == null) {
                model.addAttribute("lookupError", "No instrument found for code: " + clean);
            } else {
                model.addAttribute("lookedUpMachine", foundMachine);
                model.addAttribute("lookedUpCert", foundCert);
            }
        }

        model.addAttribute("currentUser", gatcUser);
        model.addAttribute("assignedApplications", filteredApps);
        model.addAttribute("inspectionHistory", history);
        model.addAttribute("assignedCount", allAssigned.size());
        model.addAttribute("pendingLabTests", pendingLabTests);
        model.addAttribute("passedCount", passedCount);
        model.addAttribute("failedCount", failedCount);
        model.addAttribute("completedCount", completedCount);
        model.addAttribute("passRate", passRate);
        model.addAttribute("statusFilter", statusFilter);
        model.addAttribute("lookupCode", lookupCode);

        return "gatc/dashboard";
    }

    @PostMapping("/applications/{appId}/start")
    public String startInspection(
            Principal principal,
            @PathVariable Long appId,
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude,
            RedirectAttributes redirectAttributes) {
        try {
            long inspectionId = inspectionService.startInspectionForApplication(
                    appId, principal.getName(), latitude, longitude);
            return "redirect:/gatc/inspection/" + inspectionId;
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/gatc/dashboard";
        }
    }

    @GetMapping("/inspection/{inspectionId}")
    public String showInspectionForm(@PathVariable Long inspectionId, Model model) {
        model.addAttribute("inspection", inspectionService.getInspectionById(inspectionId));
        model.addAttribute("visit", visitService.getVisitByInspectionId(inspectionId));
        model.addAttribute("checklistItems", checklistRepository.findByActiveTrueOrderByDisplayOrderAscIdAsc());
        model.addAttribute("submitUrl", "/gatc/inspection/" + inspectionId + "/submit");
        model.addAttribute("backUrl", "/gatc/dashboard");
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
            redirectAttributes.addFlashAttribute("successMessage", "GATC lab test completed and saved!");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/gatc/inspection/" + inspectionId;
        }
        return "redirect:/gatc/dashboard";
    }
}