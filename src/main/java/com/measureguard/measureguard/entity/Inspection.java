package com.measureguard.measureguard.entity;

import com.measureguard.measureguard.enums.InspectionResult;
import com.measureguard.measureguard.enums.InspectionStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "inspections")
@Getter
@Setter
@NoArgsConstructor
public class Inspection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "machine_id", nullable = false)
    private Machine machine;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "application_id")
    private VerificationApplication application;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inspector_id", nullable = false)
    private User inspector;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_by")
    private User assignedBy;

    private BigDecimal testWeight;

    private BigDecimal observedWeight;

    private BigDecimal errorValue;

    private BigDecimal allowedError;

    private Boolean withinAllowedLimit;

    @Enumerated(EnumType.STRING)
    private InspectionResult result;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InspectionStatus status;

    private String stampNumber;

    @Column(length = 1000)
    private String checklistNotes;

    private String remarks;

    private LocalDateTime inspectionDate;

    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        createdAt = LocalDateTime.now();
    }
}