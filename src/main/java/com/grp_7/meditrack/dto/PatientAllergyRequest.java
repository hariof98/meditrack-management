package com.grp_7.meditrack.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class PatientAllergyRequest {

    @NotBlank(message = "Substance or drug name is required")
    private String substance;

    private String reaction;
    private String severity;
    private String notes;
    private String recordedByName;
    private String recordedByUsername;
}
