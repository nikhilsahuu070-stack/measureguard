package com.measureguard.measureguard.config;

import com.measureguard.measureguard.entity.InspectionChecklist;
import com.measureguard.measureguard.repository.InspectionChecklistRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class ChecklistDataInitializer {

    @Bean
    public CommandLineRunner seedDefaultChecklist(InspectionChecklistRepository checklistRepository) {
        return args -> {
            if (checklistRepository.count() == 0) {
                checklistRepository.saveAll(List.of(
                        createItem("Verify serial number and manufacturer plate", 1),
                        createItem("Check tamper-evident seal and hardware integrity", 2),
                        createItem("Confirm zero-balance / tare reset before testing", 3),
                        createItem("Verify display is clearly visible to customers", 4)
                ));
            }
        };
    }

    private InspectionChecklist createItem(String title, int order) {
        InspectionChecklist item = new InspectionChecklist();
        item.setItemTitle(title);
        item.setApplicableMachineType("ALL");
        item.setMandatory(true);
        item.setActive(true);
        item.setDisplayOrder(order);
        return item;
    }
}