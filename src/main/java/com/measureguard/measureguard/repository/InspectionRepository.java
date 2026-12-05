package com.measureguard.measureguard.repository;

import com.measureguard.measureguard.entity.Inspection;
import com.measureguard.measureguard.enums.InspectionStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface InspectionRepository extends JpaRepository<Inspection, Long> {

    @EntityGraph(attributePaths = {"machine", "machine.shop", "machine.shop.owner", "inspector"})
    Optional<Inspection> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"machine", "machine.shop", "inspector"})
    List<Inspection> findByStatusOrderByIdDesc(InspectionStatus status);

    List<Inspection> findByStatus(InspectionStatus status);

    @EntityGraph(attributePaths = {"machine", "machine.shop"})
    List<Inspection> findByInspectorIdOrderByIdDesc(Long inspectorId);

    List<Inspection> findByInspectorId(Long inspectorId);

    List<Inspection> findByMachineId(Long machineId);
}