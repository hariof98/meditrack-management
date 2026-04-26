package com.grp_7.meditrack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Prescription {

    private Long prescriptionId;
    private String visitId;
    private String patientId;
    private String doctorId;
    private String drugName;
    private String dosage;
    private String frequency;
    private Integer durationDays;
    private String instructions;
    private PrescriptionStatus status;
    private LocalDateTime prescribedAt;
    private LocalDateTime updatedAt;
    private LocalDateTime discontinuedAt;
    private String discontinueReason;
}
