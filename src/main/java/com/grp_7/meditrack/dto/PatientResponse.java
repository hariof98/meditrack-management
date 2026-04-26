package com.grp_7.meditrack.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PatientResponse {

    private String patientId;
    private String firstName;
    private String lastName;
    private LocalDate dateOfBirth;
    private String gender;
    private BloodGroup bloodGroup;
    private String phoneNumber;
    private String email;
    private String address;
    private String ppsNumber;
    private List<String> allergies;
    private List<String> currentMedicalIssues;
    private List<String> activeMedications;

}
