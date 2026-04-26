package com.grp_7.meditrack.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ScheduleVisitRequest {

    private String patientId;
    private String doctorId;
    private LocalDateTime visitDateTime;
    private String reasonForVisit;
    private String notes;
    private String createdBy;

}
