package com.grp_7.meditrack.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class CreatePatientRequest {

    @NotBlank(message = "First name is required")
    private String firstName;

    @NotBlank(message = "Last name is required")
    private String lastName;

    @NotNull(message = "Date of birth is required")
    @PastOrPresent(message = "Date of birth must be today or a valid past date")
    private LocalDate dateOfBirth;
    private String gender;
    private BloodGroup bloodGroup;

    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "\\d{10}", message = "Phone number must contain exactly 10 digits")
    private String phoneNumber;
    private String email;

    @NotBlank(message = "Address is required")
    private String address;
    private String ppsNumber;
    private List<String> allergies;
    private List<String> currentMedicalIssues;
    private List<String> activeMedications;

}
