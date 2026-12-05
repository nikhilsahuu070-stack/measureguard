package com.measureguard.measureguard.repository;

import com.measureguard.measureguard.entity.InspectionChecklist;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InspectionChecklistRepository extends JpaRepository<InspectionChecklist, Long> {

    List<InspectionChecklist> findByActiveTrueOrderByDisplayOrderAscIdAsc();
}