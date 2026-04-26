package com.grp_7.meditrack.entities;

import com.grp_7.meditrack.dto.BloodGroup;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "patients",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_patients_pps_number", columnNames = "pps_number")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Patient {

    @Id
    @Column(name = "patient_id", nullable = false, updatable = false)
    private String patientId;

    private String firstName;
    private String lastName;
    private LocalDate dateOfBirth;
    private String gender;

    @Enumerated(EnumType.STRING)
    private BloodGroup bloodGroup;

    private String phoneNumber;
    private String email;
    private String address;
    @Column(name = "pps_number")
    private String ppsNumber;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "patient_allergies", joinColumns = @JoinColumn(name = "patient_id"))
    @Column(name = "allergy")
    private List<String> allergies = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "patient_medical_issues", joinColumns = @JoinColumn(name = "patient_id"))
    @Column(name = "medical_issue")
    private List<String> currentMedicalIssues = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "patient_active_medications", joinColumns = @JoinColumn(name = "patient_id"))
    @Column(name = "medication")
    private List<String> activeMedications = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    public Patient(
            String patientId,
            String firstName,
            String lastName,
            LocalDate dateOfBirth,
            String gender,
            BloodGroup bloodGroup,
            String phoneNumber,
            String email,
            String address,
            String ppsNumber,
            List<String> allergies,
            List<String> currentMedicalIssues,
            List<String> activeMedications
    ) {
        this.patientId = patientId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.dateOfBirth = dateOfBirth;
        this.gender = gender;
        this.bloodGroup = bloodGroup;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.address = address;
        this.ppsNumber = ppsNumber;
        this.allergies = allergies;
        this.currentMedicalIssues = currentMedicalIssues;
        this.activeMedications = activeMedications;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
