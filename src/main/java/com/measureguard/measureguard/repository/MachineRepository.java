package com.measureguard.measureguard.repository;

import com.measureguard.measureguard.entity.Machine;
import com.measureguard.measureguard.enums.MachineStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MachineRepository extends JpaRepository<Machine, Long> {

    @EntityGraph(attributePaths = {"shop", "shop.owner"})
    Optional<Machine> findWithDetailsById(Long id);

    @EntityGraph(attributePaths = {"shop", "shop.owner"})
    Optional<Machine> findByMachineCode(String machineCode);

    @EntityGraph(attributePaths = {"shop", "shop.owner"})
    List<Machine> findByStatus(MachineStatus status);

    @EntityGraph(attributePaths = {"shop", "shop.owner"})
    List<Machine> findByShopOwnerId(Long ownerId);

    @EntityGraph(attributePaths = {"shop", "shop.owner"})
    List<Machine> findByShopOwnerEmailOrderByIdDesc(String email);

    @EntityGraph(attributePaths = {"shop", "shop.owner"})
    List<Machine> findAllByOrderByIdDesc();

    long countByShopOwnerId(Long ownerId);
}