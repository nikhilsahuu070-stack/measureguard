package com.measureguard.measureguard.controller;

import com.measureguard.measureguard.dto.MachineRegistrationDto;
import com.measureguard.measureguard.entity.Machine;
import com.measureguard.measureguard.entity.Payment;
import com.measureguard.measureguard.entity.User;
import com.measureguard.measureguard.entity.VerificationApplication;
import com.measureguard.measureguard.enums.ApplicationStatus;
import com.measureguard.measureguard.enums.CertificateStatus;
import com.measureguard.measureguard.enums.MachineStatus;
import com.measureguard.measureguard.enums.VerificationType;
import com.measureguard.measureguard.repository.CertificateRepository;
import com.measureguard.measureguard.repository.ShopRepository;
import com.measureguard.measureguard.repository.VerificationApplicationRepository;
import com.measureguard.measureguard.service.AuthService;
import com.measureguard.measureguard.service.MachineService;
import com.measureguard.measureguard.service.NotificationService;
import com.measureguard.measureguard.service.PaymentService;
import com.measureguard.measureguard.service.VerificationApplicationService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/shopkeeper")
public class ShopkeeperController {

    private final AuthService authService;
    private final MachineService machineService;
    private final ShopRepository shopRepository;
    private final VerificationApplicationRepository applicationRepository;
    private final CertificateRepository certificateRepository;
    private final VerificationApplicationService applicationService;
    private final PaymentService paymentService;
    private final NotificationService notificationService;

    public ShopkeeperController(
            AuthService authService,
            MachineService machineService,
            ShopRepository shopRepository,
            VerificationApplicationRepository applicationRepository,
            CertificateRepository certificateRepository,
            VerificationApplicationService applicationService,
            PaymentService paymentService,
            NotificationService notificationService) {
        this.authService = authService;
        this.machineService = machineService;
        this.shopRepository = shopRepository;
        this.applicationRepository = applicationRepository;
        this.certificateRepository = certificateRepository;
        this.applicationService = applicationService;
        this.paymentService = paymentService;
        this.notificationService = notificationService;
    }

    @GetMapping("/dashboard")
    public String showDashboard(Principal principal, Model model) {
        User owner = authService.getUserByEmail(principal.getName());
        List<Machine> machines = machineService.getMachinesByOwnerEmail(owner.getEmail());
        List<VerificationApplication> applications = applicationRepository.findByApplicantIdOrderByIdDesc(owner.getId());

        long verifiedMachines = machines.stream()
                .filter(m -> m.getStatus() == MachineStatus.VERIFIED)
                .count();
        long pendingApplications = applications.stream()
                .filter(a -> a.getStatus() == ApplicationStatus.SUBMITTED
                        || a.getStatus() == ApplicationStatus.UNDER_SCRUTINY
                        || a.getStatus() == ApplicationStatus.FEE_PENDING
                        || a.getStatus() == ApplicationStatus.PAID
                        || a.getStatus() == ApplicationStatus.SCHEDULED
                        || a.getStatus() == ApplicationStatus.INSPECTION_IN_PROGRESS)
                .count();
        long rejectedApplications = applications.stream()
                .filter(a -> a.getStatus() == ApplicationStatus.REJECTED)
                .count();
        long appsInProgress = applications.stream()
                .filter(a -> a.getStatus() != ApplicationStatus.REJECTED && a.getStatus() != ApplicationStatus.CLOSED)
                .count();
        long pendingPayments = applications.stream()
                .filter(a -> a.getStatus() == ApplicationStatus.FEE_PENDING)
                .count();
        long activeCertificates = certificateRepository
                .countByMachineShopOwnerIdAndStatus(owner.getId(), CertificateStatus.ACTIVE);
        long expiringCertificates = certificateRepository
                .countByMachineShopOwnerIdAndStatusAndExpiryDateBetween(
                        owner.getId(), CertificateStatus.ACTIVE, LocalDate.now(), LocalDate.now().plusDays(30));

        model.addAttribute("currentUser", owner);
        model.addAttribute("totalMachines", machines.size());
        model.addAttribute("verifiedMachines", verifiedMachines);
        model.addAttribute("pendingApplications", pendingApplications);
        model.addAttribute("rejectedApplications", rejectedApplications);
        model.addAttribute("appsInProgress", appsInProgress);
        model.addAttribute("activeCertificates", activeCertificates);
        model.addAttribute("expiringCertificates", expiringCertificates);
        model.addAttribute("pendingPayments", pendingPayments);
        model.addAttribute("machines", machines);
        model.addAttribute("applications", applications);
        model.addAttribute("notifications", notificationService.getForUser(owner.getId()));
        model.addAttribute("unreadCount", notificationService.getUnreadCount(owner.getId()));

        return "shopkeeper/dashboard";
    }

    @GetMapping("/machines/register")
    public String showRegistrationForm(Principal principal, Model model) {
        User owner = authService.getUserByEmail(principal.getName());
        if (!model.containsAttribute("machineForm")) {
            model.addAttribute("machineForm", new MachineRegistrationDto());
        }
        model.addAttribute("shops", shopRepository.findByOwnerId(owner.getId()));
        return "shopkeeper/register-machine";
    }

    @PostMapping("/machines/register")
    public String registerMachine(
            Principal principal,
            @Valid @ModelAttribute("machineForm") MachineRegistrationDto machineForm,
            BindingResult bindingResult,
            @RequestParam(value = "photo", required = false) MultipartFile photo,
            Model model,
            RedirectAttributes redirectAttributes) {

        User owner = authService.getUserByEmail(principal.getName());
        if (bindingResult.hasErrors()) {
            model.addAttribute("shops", shopRepository.findByOwnerId(owner.getId()));
            return "shopkeeper/register-machine";
        }

        try {
            Machine machine = machineService.registerMachine(machineForm, photo, owner);
            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Instrument registered! Unique ID: " + machine.getMachineCode()
            );
            return "redirect:/shopkeeper/machines/" + machine.getId();
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/shopkeeper/machines/register";
        }
    }

    @GetMapping("/machines/{id}")
    public String showMachineDetails(Principal principal, @PathVariable Long id, Model model) {
        User owner = authService.getUserByEmail(principal.getName());
        Machine machine = machineService.getMachineForOwner(id, owner.getId());
        model.addAttribute("machine", machine);
        return "shopkeeper/machine-details";
    }

    @GetMapping("/applications/new")
    public String showApplicationForm(
            Principal principal,
            @RequestParam(required = false) Long machineId,
            Model model) {
        User owner = authService.getUserByEmail(principal.getName());
        model.addAttribute("machines", machineService.getMachinesByOwnerEmail(owner.getEmail()));
        model.addAttribute("verificationTypes", VerificationType.values());
        model.addAttribute("selectedMachineId", machineId);
        return "shopkeeper/apply-verification";
    }

    @PostMapping("/applications/new")
    public String submitApplication(
            Principal principal,
            @RequestParam Long machineId,
            @RequestParam VerificationType verificationType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate preferredDate,
            @RequestParam(value = "document", required = false) MultipartFile document,
            @RequestParam(value = "ownershipProof", required = false) MultipartFile ownershipProof,
            RedirectAttributes redirectAttributes) {

        User owner = authService.getUserByEmail(principal.getName());
        try {
            VerificationApplication saved = applicationService.submitApplication(
                    machineId, verificationType, preferredDate, document, ownershipProof, owner
            );
            redirectAttributes.addFlashAttribute("successMessage",
                    "Application submitted! Number: " + saved.getApplicationNumber());
            return "redirect:/shopkeeper/dashboard";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/shopkeeper/applications/new";
        }
    }

    @GetMapping("/applications/{id}/pay")
    public String showPaymentPage(Principal principal, @PathVariable Long id, Model model) {
        User owner = authService.getUserByEmail(principal.getName());
        model.addAttribute("app", paymentService.getPayableApplication(id, owner.getId()));
        return "shopkeeper/pay-fee";
    }

    @PostMapping("/applications/{id}/pay")
    public String completeMockPayment(
            Principal principal,
            @PathVariable Long id,
            @RequestParam(defaultValue = "MOCK_UPI") String paymentMethod,
            RedirectAttributes redirectAttributes) {
        User owner = authService.getUserByEmail(principal.getName());
        try {
            Payment payment = paymentService.processMockPayment(id, paymentMethod, owner);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Payment successful! Reference: " + payment.getPaymentReference());
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/shopkeeper/dashboard";
    }

    @PostMapping("/notifications/mark-read")
    public String markNotificationsRead(Principal principal) {
        User owner = authService.getUserByEmail(principal.getName());
        notificationService.markAllRead(owner.getId());
        return "redirect:/shopkeeper/dashboard";
    }
}