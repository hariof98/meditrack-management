package com.grp_7.meditrack.controllers;

import com.grp_7.meditrack.dto.ApiSuccessResponse;
import com.grp_7.meditrack.dto.CreatePatientRequest;
import com.grp_7.meditrack.dto.CreatePatientResponse;
import com.grp_7.meditrack.dto.ErrorResponse;
import com.grp_7.meditrack.dto.PatientResponse;
import com.grp_7.meditrack.dto.UpdatePatientRequest;
import com.grp_7.meditrack.services.PatientService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Random;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @PostMapping
    public ResponseEntity<ApiSuccessResponse<CreatePatientResponse>> createPatient(@Valid @RequestBody CreatePatientRequest request) {
        CreatePatientResponse  createdPatient = patientService.createPatient(request);


        ApiSuccessResponse<CreatePatientResponse> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.CREATED.value(),
                "Patient created successfully",
                createdPatient
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<ApiSuccessResponse<List<PatientResponse>>> getPatients() {
        List<PatientResponse> patientList = patientService.getPatients();

        ApiSuccessResponse<List<PatientResponse>> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Patients fetched successfully",
                patientList
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{patientId}")
    public ResponseEntity<?> getPatient(@PathVariable String patientId) {
        PatientResponse patient = patientService.getPatient(patientId).orElse(null);
        if (patient == null) {
            return buildNotFoundResponse("/api/patients/" + patientId);
        }

        ApiSuccessResponse<PatientResponse> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Patient fetched successfully",
                patient
        );
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{patientId}")
    public ResponseEntity<?> updatePatient(@PathVariable String patientId, @Valid @RequestBody UpdatePatientRequest request) {
        PatientResponse patient = patientService.updatePatient(patientId, request).orElse(null);
        if (patient == null) {
            return buildNotFoundResponse("/api/patients/" + patientId);
        }

        ApiSuccessResponse<PatientResponse> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Patient updated successfully",
                patient
        );
        return ResponseEntity.ok(response);
    }

    private ResponseEntity<ErrorResponse> buildNotFoundResponse(String path) {
        ErrorResponse error = new ErrorResponse(
                Instant.now().toString(),
                HttpStatus.NOT_FOUND.value(),
                HttpStatus.NOT_FOUND.getReasonPhrase(),
                "Patient not found",
                path
        );
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }


}
