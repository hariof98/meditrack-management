package com.grp_7.meditrack.controllers;

import com.grp_7.meditrack.dto.ApiSuccessResponse;
import com.grp_7.meditrack.dto.ErrorResponse;
import com.grp_7.meditrack.dto.PatientAllergyRequest;
import com.grp_7.meditrack.dto.PatientAllergyResponse;
import com.grp_7.meditrack.services.PatientAllergyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/patients/{patientId}/allergies")
public class PatientAllergyController {

    private final PatientAllergyService patientAllergyService;

    public PatientAllergyController(PatientAllergyService patientAllergyService) {
        this.patientAllergyService = patientAllergyService;
    }

    @GetMapping
    public ResponseEntity<?> getPatientAllergies(@PathVariable String patientId) {
        List<PatientAllergyResponse> allergies = patientAllergyService.getPatientAllergies(patientId).orElse(null);
        if (allergies == null) {
            return buildNotFoundResponse("Patient not found", "/api/patients/" + patientId + "/allergies");
        }

        ApiSuccessResponse<List<PatientAllergyResponse>> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Patient allergies fetched successfully",
                allergies
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping
    public ResponseEntity<?> addPatientAllergy(@PathVariable String patientId, @Valid @RequestBody PatientAllergyRequest request) {
        PatientAllergyResponse allergy = patientAllergyService.addPatientAllergy(patientId, request).orElse(null);
        if (allergy == null) {
            return buildNotFoundResponse("Patient not found", "/api/patients/" + patientId + "/allergies");
        }

        ApiSuccessResponse<PatientAllergyResponse> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.CREATED.value(),
                "Patient allergy added successfully",
                allergy
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @DeleteMapping("/{allergyId}")
    public ResponseEntity<?> deletePatientAllergy(@PathVariable String patientId, @PathVariable Long allergyId) {
        boolean deleted = patientAllergyService.deletePatientAllergy(patientId, allergyId);
        if (!deleted) {
            return buildNotFoundResponse(
                    "Allergy not found",
                    "/api/patients/" + patientId + "/allergies/" + allergyId
            );
        }

        ApiSuccessResponse<Void> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Patient allergy removed successfully",
                null
        );
        return ResponseEntity.ok(response);
    }

    private ResponseEntity<ErrorResponse> buildNotFoundResponse(String message, String path) {
        ErrorResponse error = new ErrorResponse(
                Instant.now().toString(),
                HttpStatus.NOT_FOUND.value(),
                HttpStatus.NOT_FOUND.getReasonPhrase(),
                message,
                path
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
}
