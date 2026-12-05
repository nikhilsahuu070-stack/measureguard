package com.measureguard.measureguard.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "inspection_checklists")
@Getter
@Setter
@NoArgsConstructor
public class InspectionChecklist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String itemTitle;

    @Column(length = 500)
    private String description;

    private String applicableMachineType = "ALL";

    private boolean mandatory = true;

    private boolean active = true;

    private Integer displayOrder = 0;
}