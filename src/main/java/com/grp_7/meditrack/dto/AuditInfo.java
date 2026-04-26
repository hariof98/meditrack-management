package com.grp_7.meditrack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditInfo {

    private String auditId;
    private String patientId;
    private String prescriptionId;
    private String userId;
    private String userType;
    private String action;
    private LocalDateTime updatedAt;
}
