package com.measureguard.measureguard.entity;

import com.measureguard.measureguard.enums.ReportStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "citizen_reports")
@Getter
@Setter
@NoArgsConstructor
public class CitizenReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "machine_id", nullable = false)
    private Machine machine;

    private String reporterName;

    private String reporterContact;

    @Column(nullable = false, length = 1000)
    private String description;

    private LocalDateTime reportDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReportStatus status;

    @Column(length = 1000)
    private String adminNotes;

    private LocalDateTime reviewedAt;

    @PrePersist
    public void onCreate() {
        if (reportDate == null) {
            reportDate = LocalDateTime.now();
        }
        if (status == null) {
            status = ReportStatus.OPEN;
        }
    }
}