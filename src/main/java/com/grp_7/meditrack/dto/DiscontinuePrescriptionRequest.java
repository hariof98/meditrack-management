package com.grp_7.meditrack.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DiscontinuePrescriptionRequest {

    @NotBlank(message = "Discontinue reason is required")
    private String reason;
}
