
package com.measureguard.measureguard.entity;

import com.measureguard.measureguard.enums.VisitStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "inspection_visits")
@Getter
@Setter
@NoArgsConstructor
public class InspectionVisit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inspection_id", nullable = false)
    private Inspection inspection;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inspector_id", nullable = false)
    private User inspector;

    private LocalDateTime startTime;

    private LocalDateTime endTime;

    private Double visitLatitude;

    private Double visitLongitude;

    private String photoPath;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VisitStatus visitStatus;
}
