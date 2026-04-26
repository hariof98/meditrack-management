package com.grp_7.meditrack.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class CreatePrescriptionRequest {

    @NotBlank(message = "Drug name is required")
    private String drugName;

    @NotBlank(message = "Dosage is required")
    @Pattern(regexp = "^[1-9]\\d*(\\s*mg)?$", message = "Dosage must be a positive value, for example 1 or 1mg")
    private String dosage;

    @NotBlank(message = "Frequency is required")
    @Pattern(regexp = "^[1-9]\\d*$", message = "Frequency must be a positive whole number")
    private String frequency;

    @Positive(message = "Duration must be greater than 0 days")
    private Integer durationDays;
    private String instructions;
    private String overrideReason;
}
