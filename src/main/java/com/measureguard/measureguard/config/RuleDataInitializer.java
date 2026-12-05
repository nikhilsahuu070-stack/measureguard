package com.measureguard.measureguard.config;

import com.measureguard.measureguard.entity.SystemRule;
import com.measureguard.measureguard.repository.SystemRuleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RuleDataInitializer {

    @Bean
    public CommandLineRunner seedSystemRules(SystemRuleRepository ruleRepository) {
        return args -> {
            seed(ruleRepository, "DEFAULT_VERIFICATION_FEE", "500.00", "Default application fee (INR)");
            seed(ruleRepository, "CERTIFICATE_VALIDITY_DAYS", "365", "Certificate validity period in days");
            seed(ruleRepository, "REVERIFICATION_REMINDER_DAYS", "30", "Days before expiry to send alerts");
            seed(ruleRepository, "ALLOWED_ERROR_KG", "0.010", "Default allowed measurement error (kg)");
            seed(ruleRepository, "ESCALATION_HOURS", "48", "Pending application escalation threshold (hours)");
        };
    }

    private void seed(SystemRuleRepository repo, String key, String value, String desc) {
        if (repo.findByRuleKey(key).isEmpty()) {
            SystemRule r = new SystemRule();
            r.setRuleKey(key);
            r.setRuleValue(value);
            r.setDescription(desc);
            r.setActive(true);
            repo.save(r);
        }
    }
}