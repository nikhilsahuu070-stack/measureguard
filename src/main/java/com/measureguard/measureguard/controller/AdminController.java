package com.measureguard.measureguard.controller;

import com.measureguard.measureguard.entity.InspectionChecklist;
import com.measureguard.measureguard.entity.Machine;
import com.measureguard.measureguard.entity.User;
import com.measureguard.measureguard.entity.VerificationApplication;
import com.measureguard.measureguard.enums.ApplicationStatus;
import com.measureguard.measureguard.enums.CertificateStatus;
import com.measureguard.measureguard.enums.MachineStatus;
import com.measureguard.measureguard.enums.ReportStatus;
import com.measureguard.measureguard.enums.Role;
import com.measureguard.measureguard.repository.CertificateRepository;
import com.measureguard.measureguard.repository.InspectionChecklistRepository;
import com.measureguard.measureguard.repository.InspectionVisitRepository;
import com.measureguard.measureguard.repository.MachineRepository;
import com.measureguard.measureguard.repository.ShopRepository;
import com.measureguard.measureguard.repository.UserRepository;
import com.measureguard.measureguard.repository.VerificationApplicationRepository;
import com.measureguard.measureguard.service.AuditLogService;
import com.measureguard.measureguard.service.AuthService;
import com.measureguard.measureguard.service.CertificateService;
import com.measureguard.measureguard.service.CitizenReportService;
import com.measureguard.measureguard.service.ExpiryTrackingService;
import com.measureguard.measureguard.service.SystemRuleService;
import com.measureguard.measureguard.service.VerificationApplicationService;
import com.measureguard.measureguard.service.VisitService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final AuthService authService;
    private final MachineRepository machineRepository;
    private final ShopRepository shopRepository;
    private final VerificationApplicationRepository applicationRepository;
    private final CertificateRepository certificateRepository;
    private final UserRepository userRepository;
    private final InspectionVisitRepository visitRepository;
    private final InspectionChecklistRepository checklistRepository;
    private final VerificationApplicationService applicationService;
    private final SystemRuleService systemRuleService;
    private final ExpiryTrackingService expiryTrackingService;
    private final CitizenReportService citizenReportService;
    private final AuditLogService auditLogService;
    private final CertificateService certificateService;
    private final VisitService visitService;

    public AdminController(
            AuthService authService,
            MachineRepository machineRepository,
            ShopRepository shopRepository,
            VerificationApplicationRepository applicationRepository,
            CertificateRepository certificateRepository,
            UserRepository userRepository,
            InspectionVisitRepository visitRepository,
            InspectionChecklistRepository checklistRepository,
            VerificationApplicationService applicationService,
            SystemRuleService systemRuleService,
            ExpiryTrackingService expiryTrackingService,
            CitizenReportService citizenReportService,
            AuditLogService auditLogService,
            CertificateService certificateService,
            VisitService visitService) {
        this.authService = authService;
        this.machineRepository = machineRepository;
        this.shopRepository = shopRepository;
        this.applicationRepository = applicationRepository;
        this.certificateRepository = certificateRepository;
        this.userRepository = userRepository;
        this.visitRepository = visitRepository;
        this.checklistRepository = checklistRepository;
        this.applicationService = applicationService;
        this.systemRuleService = systemRuleService;
        this.expiryTrackingService = expiryTrackingService;
        this.citizenReportService = citizenReportService;
        this.auditLogService = auditLogService;
        this.certificateService = certificateService;
        this.visitService = visitService;
    }

    @GetMapping("/dashboard")
    public String showDashboard(Principal principal, Model model) {
        LocalDate today = LocalDate.now();
        model.addAttribute("currentUser", authService.getUserByEmail(principal.getName()));
        model.addAttribute("totalShops", shopRepository.count());
        model.addAttribute("totalMachines", machineRepository.count());
        model.addAttribute("pendingRegistrations", machineRepository.findByStatus(MachineStatus.REGISTERED).size());
        model.addAttribute("verifiedInstruments", machineRepository.findByStatus(MachineStatus.VERIFIED).size());
        model.addAttribute("totalApplications", applicationRepository.count());
        model.addAttribute("pendingApplications",
                applicationRepository.findByStatusOrderByIdDesc(ApplicationStatus.SUBMITTED).size());
        model.addAttribute("rejectedApplications",
                applicationRepository.findByStatusOrderByIdDesc(ApplicationStatus.REJECTED).size());
        model.addAttribute("issuedCertificates",
                certificateRepository.countByStatus(CertificateStatus.ACTIVE));
        model.addAttribute("totalUsers", userRepository.count());
        model.addAttribute("visits", visitRepository.findAllByOrderByIdDesc());
        model.addAttribute("visitService", visitService);
        model.addAttribute("expiringCertificates",
                certificateRepository.findByStatusAndExpiryDateBetween(
                        CertificateStatus.ACTIVE, today, today.plusDays(30)));
        model.addAttribute("expiredCertificates",
                certificateRepository.findByStatusAndExpiryDateBefore(
                        CertificateStatus.ACTIVE, today));
        return "admin/dashboard";
    }

    @GetMapping("/shopkeepers")
    public String listShopkeepers(Model model) {
        model.addAttribute("shopkeepers", userRepository.findByRole(Role.SHOPKEEPER));
        model.addAttribute("shops", shopRepository.findAll());
        return "admin/shopkeepers";
    }

    @GetMapping("/instruments")
    public String listInstruments(Model model) {
        model.addAttribute("machines", machineRepository.findAllByOrderByIdDesc());
        return "admin/instruments";
    }

    @GetMapping("/applications")
    public String listApplications(
            @RequestParam(required = false) ApplicationStatus status,
            Model model) {
        model.addAttribute("applications", applicationService.getAllApplications(status));
        model.addAttribute("selectedStatus", status);
        model.addAttribute("statuses", ApplicationStatus.values());
        return "admin/applications";
    }

    @GetMapping("/applications/{id}")
    public String viewApplication(@PathVariable Long id, Model model) {
        VerificationApplication app = applicationService.getById(id);
        model.addAttribute("app", app);
        model.addAttribute("defaultFee",
                app.getFeeAmount() != null ? app.getFeeAmount() : systemRuleService.getDefaultVerificationFee());
        model.addAttribute("officers", applicationService.getAssignableOfficers());
        return "admin/application-detail";
    }

    @PostMapping("/applications/{id}/scrutinize")
    public String scrutinizeApplication(
            Principal principal,
            @PathVariable Long id,
            @RequestParam boolean approve,
            @RequestParam(required = false) BigDecimal feeAmount,
            @RequestParam(required = false) String remarks,
            RedirectAttributes redirectAttributes) {

        User admin = authService.getUserByEmail(principal.getName());
        try {
            applicationService.scrutinize(id, approve, feeAmount, remarks, admin);
            redirectAttributes.addFlashAttribute("successMessage",
                    approve ? "Application approved and sent for fee payment." : "Application rejected.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/admin/applications/" + id;
        }
        return "redirect:/admin/applications";
    }

    @PostMapping("/applications/{id}/assign")
    public String assignApplication(
            @PathVariable Long id,
            @RequestParam Long officerId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate scheduledDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime scheduledTime,
            @RequestParam(required = false) String instructions,
            RedirectAttributes redirectAttributes) {
        try {
            applicationService.assignOfficerOrGatc(id, officerId, scheduledDate, scheduledTime, instructions);
            redirectAttributes.addFlashAttribute("successMessage", "Officer/GATC assigned and visit scheduled!");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/admin/applications/" + id;
        }
        return "redirect:/admin/applications";
    }

    @PostMapping("/run-expiry-check")
    public String runExpiryCheck(RedirectAttributes redirectAttributes) {
        String summary = expiryTrackingService.runExpiryCheckNow();
        redirectAttributes.addFlashAttribute("successMessage", summary);
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/reports")
    public String listCitizenReports(Model model) {
        model.addAttribute("reports", citizenReportService.getAllReports());
        model.addAttribute("reportStatuses", ReportStatus.values());
        return "admin/reports";
    }

    @PostMapping("/reports/{id}/review")
    public String reviewCitizenReport(
            @PathVariable Long id,
            @RequestParam ReportStatus status,
            @RequestParam(required = false) String adminNotes,
            RedirectAttributes redirectAttributes) {
        try {
            citizenReportService.reviewReport(id, status, adminNotes);
            redirectAttributes.addFlashAttribute("successMessage", "Citizen report updated.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/reports";
    }

    @GetMapping("/rules")
    public String rulesPage(Model model) {
        model.addAttribute("rules", systemRuleService.getAllRules());
        model.addAttribute("checklistItems", checklistRepository.findAll());
        return "admin/rules";
    }

    @PostMapping("/rules/{id}")
    public String updateRule(
            Principal principal,
            @PathVariable Long id,
            @RequestParam String ruleValue,
            @RequestParam(defaultValue = "false") boolean active,
            RedirectAttributes redirectAttributes) {
        try {
            systemRuleService.updateRule(id, ruleValue, active, principal.getName(), auditLogService);
            redirectAttributes.addFlashAttribute("successMessage", "Rule updated.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/rules";
    }

    @PostMapping("/checklist/add")
    public String addChecklistItem(
            Principal principal,
            @RequestParam String itemTitle,
            @RequestParam(defaultValue = "ALL") String machineType,
            RedirectAttributes redirectAttributes) {
        InspectionChecklist item = new InspectionChecklist();
        item.setItemTitle(itemTitle.trim());
        item.setApplicableMachineType(machineType.trim());
        item.setActive(true);
        checklistRepository.save(item);
        auditLogService.log(principal.getName(), "ADMIN", "ADD_CHECKLIST", "InspectionChecklist", item.getId(), itemTitle);
        redirectAttributes.addFlashAttribute("successMessage", "Checklist item added.");
        return "redirect:/admin/rules";
    }

    @GetMapping("/analytics")
    public String analyticsPage(Model model) {
        List<Machine> machines = machineRepository.findAllByOrderByIdDesc();
        Map<String, Long> districtCounts = machines.stream()
                .collect(Collectors.groupingBy(
                        m -> (m.getShop() != null && m.getShop().getDistrict() != null)
                                ? m.getShop().getDistrict()
                                : "Unknown",
                        Collectors.counting()));
        Map<Object, Long> typeCounts = machines.stream()
                .collect(Collectors.groupingBy(
                        Machine::getMachineType,
                        Collectors.counting()));
        model.addAttribute("districtCounts", districtCounts);
        model.addAttribute("typeCounts", typeCounts);
        model.addAttribute("certificates", certificateRepository.findAll());
        return "admin/analytics";
    }

    @PostMapping("/certificates/{id}/revoke")
    public String revokeCertificate(
            Principal principal,
            @PathVariable Long id,
            @RequestParam String reason,
            RedirectAttributes redirectAttributes) {
        try {
            certificateService.revokeCertificate(id, reason, principal.getName());
            auditLogService.log(principal.getName(), "ADMIN", "REVOKE_CERTIFICATE", "Certificate", id, reason);
            redirectAttributes.addFlashAttribute("successMessage", "Certificate revoked.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/analytics";
    }

    @GetMapping("/audit-logs")
    public String auditLogsPage(Model model) {
        model.addAttribute("logs", auditLogService.getRecentLogs());
        return "admin/audit-logs";
    }
}