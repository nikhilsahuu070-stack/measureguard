package com.measureguard.measureguard.repository;

import com.measureguard.measureguard.entity.Payment;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @EntityGraph(attributePaths = {"application", "application.machine", "paidBy"})
    Optional<Payment> findTopByApplicationIdOrderByIdDesc(Long applicationId);

    List<Payment> findByPaidByIdOrderByIdDesc(Long userId);
}