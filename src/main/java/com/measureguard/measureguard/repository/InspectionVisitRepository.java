package com.measureguard.measureguard.repository;

import com.measureguard.measureguard.entity.InspectionVisit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InspectionVisitRepository extends JpaRepository<InspectionVisit, Long> {

    Optional<InspectionVisit> findTopByInspectionIdOrderByIdDesc(Long inspectionId);

    @EntityGraph(attributePaths = {"inspection", "inspection.machine", "inspection.machine.shop", "inspection.machine.shop.owner", "inspector"})
    List<InspectionVisit> findAllByOrderByIdDesc();

    List<InspectionVisit> findByInspectorId(Long inspectorId);

    List<InspectionVisit> findByInspectionId(Long inspectionId);
}