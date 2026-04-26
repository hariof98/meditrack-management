package com.grp_7.meditrack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreatePatientResponse {

    private String patientId;
    private String firstName;
    private String lastName;
    private LocalDate dateOfBirth;
}
