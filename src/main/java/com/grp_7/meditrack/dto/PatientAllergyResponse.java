package com.grp_7.meditrack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PatientAllergyResponse {

    private Long id;
    private String patientId;
    private String substance;
    private String reaction;
    private String severity;
    private String notes;
    private LocalDateTime recordedAt;
    private String recordedByName;
    private String recordedByUsername;
}
