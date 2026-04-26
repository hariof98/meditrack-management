package com.grp_7.meditrack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class DoctorLookupResponse {

    private String userId;
    private String email;
    private String fullName;
}
