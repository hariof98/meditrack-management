package com.grp_7.meditrack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Visit {

    private String visitId;
    private String patientId;
    private String doctorId;
    private LocalDateTime visitDateTime;
    private String reasonForVisit;
    private String notes;
    private VisitStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;

}
