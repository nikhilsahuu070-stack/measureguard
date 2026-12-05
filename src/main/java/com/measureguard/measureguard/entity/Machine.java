package com.measureguard.measureguard.entity;

import com.measureguard.measureguard.enums.MachineStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "machines")
@Getter
@Setter
@NoArgsConstructor
public class Machine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String machineCode;

    @Column(nullable = false)
    private String serialNumber;

    @Column(nullable = false)
    private String manufacturer;

    private String model;

    @Column(nullable = false)
    private String machineType;

    private String capacity;

    private String accuracyDivision;

    private LocalDate purchaseDate;

    private String purchaseDetails;

    private String photoPath;

    private Double latitude;

    private Double longitude;

    private LocalDateTime registrationDate;

    private Integer trustScore = 100;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MachineStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shop_id", nullable = false)
    private Shop shop;

    @PrePersist
    public void onCreate() {
        if (registrationDate == null) {
            registrationDate = LocalDateTime.now();
        }
        if (trustScore == null) {
            trustScore = 100;
        }
    }
}