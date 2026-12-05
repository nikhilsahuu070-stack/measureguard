package com.measureguard.measureguard.controller;

import com.measureguard.measureguard.dto.OwnerRegistrationDto;
import com.measureguard.measureguard.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/role-select")
    public String roleSelectionPage() {
        return "role-select";
    }

    @GetMapping("/login")
    public String loginPage(@RequestParam(required = false) String role, Model model) {
        String normalized = role != null ? role.trim().toUpperCase() : "";
        String roleTitle;
        String roleSubtitle;
        String roleIcon;

        switch (normalized) {
            case "SHOPKEEPER" -> {
                roleTitle = "Shopkeeper Login";
                roleSubtitle = "Manage your shops, instruments, verification applications, and certificates.";
                roleIcon = "fa-store";
            }
            case "ADMIN" -> {
                roleTitle = "Administrator Login";
                roleSubtitle = "Review applications, allocate officers, monitor visits, and configure rules.";
                roleIcon = "fa-user-shield";
            }
            case "INSPECTOR" -> {
                roleTitle = "LMO Inspector Login";
                roleSubtitle = "Perform physical inspections, scan instrument QR codes, and submit readings.";
                roleIcon = "fa-clipboard-check";
            }
            case "GATC" -> {
                roleTitle = "GATC Testing Center Login";
                roleSubtitle = "Access assigned lab verifications and submit instrument test results.";
                roleIcon = "fa-flask";
            }
            default -> {
                roleTitle = "MeasureGuard Sign In";
                roleSubtitle = "Sign in with your registered email and password to open your dashboard.";
                roleIcon = "fa-right-to-bracket";
            }
        }

        model.addAttribute("selectedRole", normalized);
        model.addAttribute("roleTitle", roleTitle);
        model.addAttribute("roleSubtitle", roleSubtitle);
        model.addAttribute("roleIcon", roleIcon);
        return "login";
    }

    @GetMapping("/register")
    public String showRegisterPage(Model model) {
        if (!model.containsAttribute("ownerForm")) {
            model.addAttribute("ownerForm", new OwnerRegistrationDto());
        }
        return "register";
    }

    @PostMapping("/register")
    public String processRegistration(
            @Valid @ModelAttribute("ownerForm") OwnerRegistrationDto ownerForm,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "register";
        }

        try {
            authService.registerBusinessOwner(ownerForm);
            redirectAttributes.addFlashAttribute("successMessage", "Registration successful! Please sign in.");
            return "redirect:/login?role=SHOPKEEPER";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            redirectAttributes.addFlashAttribute("ownerForm", ownerForm);
            return "redirect:/register";
        }
    }

    @GetMapping("/access-denied")
    public String accessDenied() {
        return "access-denied";
    }
}