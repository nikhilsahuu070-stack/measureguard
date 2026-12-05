package com.measureguard.measureguard.controller;

import com.measureguard.measureguard.entity.Certificate;
import com.measureguard.measureguard.entity.Inspection;
import com.measureguard.measureguard.entity.Machine;
import com.measureguard.measureguard.enums.CertificateStatus;
import com.measureguard.measureguard.repository.InspectionRepository;
import com.measureguard.measureguard.repository.MachineRepository;
import com.measureguard.measureguard.service.CertificateService;
import com.measureguard.measureguard.service.CitizenReportService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;

@Controller
@RequestMapping("/verify")
public class CustomerController {

    private final MachineRepository machineRepository;
    private final CertificateService certificateService;
    private final InspectionRepository inspectionRepository;
    private final CitizenReportService citizenReportService;

    public CustomerController(
            MachineRepository machineRepository,
            CertificateService certificateService,
            InspectionRepository inspectionRepository,
            CitizenReportService citizenReportService) {
        this.machineRepository = machineRepository;
        this.certificateService = certificateService;
        this.inspectionRepository = inspectionRepository;
        this.citizenReportService = citizenReportService;
    }

    @GetMapping
    public String searchPage(@RequestParam(required = false) String query) {
        if (query != null && !query.isBlank()) {
            String trimmed = query.trim();
            if (trimmed.toUpperCase().startsWith("CERT-")) {
                return "redirect:/verify/certificate/" + trimmed;
            }
            return "redirect:/verify/machine/" + trimmed;
        }
        return "public/verify-search";
    }

    @GetMapping("/machine/{machineCode}")
    public String verifyByMachine(@PathVariable String machineCode, Model model) {
        Machine machine = machineRepository.findByMachineCode(machineCode).orElse(null);
        if (machine == null) {
            model.addAttribute("notFoundMessage", "No instrument found with ID: " + machineCode);
            return "public/verify-result";
        }

        Certificate cert = certificateService.findLatestForMachine(machine.getId()).orElse(null);
        List<Inspection> inspections = inspectionRepository.findByMachineId(machine.getId());
        Inspection latestInspection = inspections.isEmpty() ? null : inspections.get(inspections.size() - 1);

        model.addAttribute("machine", machine);
        model.addAttribute("certificate", cert);
        model.addAttribute("latestInspection", latestInspection);
        model.addAttribute("isValidCertificate", isCertificateCurrentlyValid(cert));
        return "public/verify-result";
    }

    @GetMapping("/certificate/{certificateNumber}")
    public String verifyByCertificate(@PathVariable String certificateNumber, Model model) {
        Certificate cert = certificateService.findByCertificateNumber(certificateNumber).orElse(null);
        if (cert == null) {
            model.addAttribute("notFoundMessage", "No certificate found with number: " + certificateNumber);
            return "public/verify-result";
        }

        Machine machine = cert.getMachine() != null ? cert.getMachine() : cert.getInspection().getMachine();
        model.addAttribute("machine", machine);
        model.addAttribute("certificate", cert);
        model.addAttribute("latestInspection", cert.getInspection());
        model.addAttribute("isValidCertificate", isCertificateCurrentlyValid(cert));
        return "public/verify-result";
    }

    @GetMapping("/certificate/{certificateNumber}/print")
    public String printCertificate(@PathVariable String certificateNumber, Model model) {
        Certificate cert = certificateService.findByCertificateNumber(certificateNumber)
                .orElseThrow(() -> new IllegalArgumentException("Certificate not found."));
        Machine machine = cert.getMachine() != null ? cert.getMachine() : cert.getInspection().getMachine();
        model.addAttribute("certificate", cert);
        model.addAttribute("machine", machine);
        model.addAttribute("isValidCertificate", isCertificateCurrentlyValid(cert));
        return "public/certificate-print";
    }

    @GetMapping("/nearby")
    public String nearbyInstruments(@RequestParam(required = false) String district, Model model) {
        List<Machine> all = machineRepository.findAllByOrderByIdDesc();
        if (district != null && !district.isBlank()) {
            String d = district.trim().toLowerCase();
            all = all.stream()
                    .filter(m -> m.getShop() != null
                            && m.getShop().getDistrict() != null
                            && m.getShop().getDistrict().toLowerCase().contains(d))
                    .toList();
        }
        model.addAttribute("machines", all);
        model.addAttribute("district", district);
        return "public/nearby-machines";
    }

    @PostMapping("/machine/{machineCode}/report")
    public String submitCitizenReport(
            @PathVariable String machineCode,
            @RequestParam(required = false) String reporterName,
            @RequestParam(required = false) String reporterContact,
            @RequestParam String description,
            RedirectAttributes redirectAttributes) {
        String code = machineCode.trim();
        try {
            citizenReportService.submitReport(code, reporterName, reporterContact, description);
            redirectAttributes.addFlashAttribute("reportSuccess",
                    "Thank you! Your report has been flagged for Legal Metrology admin review.");
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("reportError", ex.getMessage());
        }
        return "redirect:/verify/machine/" + code;
    }

    private boolean isCertificateCurrentlyValid(Certificate cert) {
        if (cert == null) return false;
        if (cert.getStatus() != CertificateStatus.ACTIVE) return false;
        return cert.getExpiryDate() == null || !cert.getExpiryDate().isBefore(LocalDate.now());
    }
}