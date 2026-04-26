package com.grp_7.meditrack.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RescheduleVisitRequest {

    private LocalDateTime visitDateTime;
    private String notes;

}
