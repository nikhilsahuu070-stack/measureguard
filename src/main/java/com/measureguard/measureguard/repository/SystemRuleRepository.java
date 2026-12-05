package com.measureguard.measureguard.repository;

import com.measureguard.measureguard.entity.SystemRule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SystemRuleRepository extends JpaRepository<SystemRule, Long> {

    Optional<SystemRule> findByRuleKey(String ruleKey);
}