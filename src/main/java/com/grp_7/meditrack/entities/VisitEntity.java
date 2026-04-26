package com.grp_7.meditrack.entities;

import com.grp_7.meditrack.dto.VisitStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.Check;

import java.time.LocalDateTime;

@Entity
@Table(name = "visits")
@Check(constraints = "status in ('SCHEDULED','RESCHEDULED','COMPLETED','CANCELLED')")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class VisitEntity {

    @Id
    @Column(name = "visit_id", nullable = false, updatable = false)
    private String visitId;

    @Column(name = "patient_id", nullable = false)
    private String patientId;

    @Column(name = "doctor_id", nullable = false)
    private String doctorId;

    @Column(name = "visit_date_time", nullable = false)
    private LocalDateTime visitDateTime;

    @Column(name = "reason_for_visit")
    private String reasonForVisit;

    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private VisitStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "created_by")
    private String createdBy;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "patient_id",
            referencedColumnName = "patient_id",
            insertable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_visits_patient")
    )
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "doctor_id",
            referencedColumnName = "user_id",
            insertable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_visits_doctor")
    )
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User doctor;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "created_by",
            referencedColumnName = "user_id",
            insertable = false,
            updatable = false,
            foreignKey = @ForeignKey(name = "fk_visits_created_by")
    )
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User createdByUser;

    public VisitEntity(
            String visitId,
            String patientId,
            String doctorId,
            LocalDateTime visitDateTime,
            String reasonForVisit,
            String notes,
            VisitStatus status,
            LocalDateTime createdAt,
            LocalDateTime updatedAt,
            String createdBy
    ) {
        this.visitId = visitId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.visitDateTime = visitDateTime;
        this.reasonForVisit = reasonForVisit;
        this.notes = notes;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.createdBy = createdBy;
    }

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
