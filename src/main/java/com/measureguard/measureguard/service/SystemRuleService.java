package com.measureguard.measureguard.service;

import com.measureguard.measureguard.entity.SystemRule;
import com.measureguard.measureguard.repository.SystemRuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class SystemRuleService {

    public static final String DEFAULT_FEE_KEY = "DEFAULT_VERIFICATION_FEE";
    public static final String CERTIFICATE_VALIDITY_DAYS_KEY = "CERTIFICATE_VALIDITY_DAYS";
    public static final String REVERIFICATION_REMINDER_DAYS_KEY = "REVERIFICATION_REMINDER_DAYS";

    private final SystemRuleRepository ruleRepository;

    public SystemRuleService(SystemRuleRepository ruleRepository) {
        this.ruleRepository = ruleRepository;
    }

    public BigDecimal getDefaultVerificationFee() {
        return ruleRepository.findByRuleKey(DEFAULT_FEE_KEY)
                .filter(SystemRule::isActive)
                .map(r -> new BigDecimal(r.getRuleValue()))
                .orElse(new BigDecimal("500.00"));
    }

    public int getCertificateValidityDays() {
        return ruleRepository.findByRuleKey(CERTIFICATE_VALIDITY_DAYS_KEY)
                .filter(SystemRule::isActive)
                .map(r -> Integer.parseInt(r.getRuleValue()))
                .orElse(365);
    }

    public int getReverificationReminderDays() {
        return ruleRepository.findByRuleKey(REVERIFICATION_REMINDER_DAYS_KEY)
                .filter(SystemRule::isActive)
                .map(r -> Integer.parseInt(r.getRuleValue()))
                .orElse(30);
    }

    public List<SystemRule> getAllRules() {
        return ruleRepository.findAll();
    }

    @Transactional
    public void updateRule(Long id, String ruleValue, boolean active, String adminEmail, AuditLogService auditLogService) {
        if (ruleValue == null || ruleValue.isBlank()) {
            throw new IllegalArgumentException("Rule value cannot be blank.");
        }

        SystemRule rule = ruleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Rule not found."));

        rule.setRuleValue(ruleValue.trim());
        rule.setActive(active);
        ruleRepository.save(rule);

        auditLogService.log(
                adminEmail,
                "ADMIN",
                "UPDATE_RULE",
                "SystemRule",
                id,
                rule.getRuleKey() + " = " + rule.getRuleValue() + " (active=" + active + ")"
        );
    }
}