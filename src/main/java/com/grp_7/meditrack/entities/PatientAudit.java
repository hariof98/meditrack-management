package com.grp_7.meditrack.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "patient_audit")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PatientAudit {

    @Id
    @Column(name = "audit_id")
    private String auditId;

    @Column(name = "patient_id", nullable = false)
    private String patientId;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "user_type", nullable = false)
    private String userType;

    @Column(name = "action", nullable = false)
    private String action;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
