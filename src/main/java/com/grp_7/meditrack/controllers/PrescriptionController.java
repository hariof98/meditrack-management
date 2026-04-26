package com.grp_7.meditrack.controllers;

import com.grp_7.meditrack.dto.ApiSuccessResponse;
import com.grp_7.meditrack.dto.CreatePrescriptionRequest;
import com.grp_7.meditrack.dto.DiscontinuePrescriptionRequest;
import com.grp_7.meditrack.dto.ErrorResponse;
import com.grp_7.meditrack.dto.Prescription;
import com.grp_7.meditrack.dto.UpdatePrescriptionRequest;
import com.grp_7.meditrack.dto.Visit;
import com.grp_7.meditrack.entities.Patient;
import com.grp_7.meditrack.repositories.PatientRepository;
import com.grp_7.meditrack.services.AuditService;
import com.grp_7.meditrack.services.PrescriptionService;
import com.grp_7.meditrack.services.PrescriptionSafetyService;
import com.grp_7.meditrack.services.VisitService;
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

@RestController
@RequestMapping("/api")
public class PrescriptionController {

    private final VisitService visitService;
    private final PatientRepository patientRepository;
    private final PrescriptionService prescriptionService;
    private final PrescriptionSafetyService prescriptionSafetyService;
    private final AuditService auditService;

    public PrescriptionController(
            VisitService visitService,
            PatientRepository patientRepository,
            PrescriptionService prescriptionService,
            PrescriptionSafetyService prescriptionSafetyService,
            AuditService auditService
    ) {
        this.visitService = visitService;
        this.patientRepository = patientRepository;
        this.prescriptionService = prescriptionService;
        this.prescriptionSafetyService = prescriptionSafetyService;
        this.auditService = auditService;
    }

    @PostMapping("/visits/{visitId}/prescriptions")
    public ResponseEntity<?> createPrescription(@PathVariable String visitId, @Valid @RequestBody CreatePrescriptionRequest request) {
        Visit visit = visitService.getVisit(visitId).orElse(null);
        if (visit == null) {
            return buildNotFoundResponse("Visit not found", "/api/visits/" + visitId + "/prescriptions");
        }

        Patient patient = patientRepository.findById(visit.getPatientId()).orElse(null);
        if (patient == null) {
            return buildValidationErrorResponse(
                    HttpStatus.BAD_REQUEST,
                    "Invalid patientId. Patient does not exist.",
                    "/api/visits/" + visitId + "/prescriptions"
            );
        }

        PrescriptionSafetyService.PrescriptionSafetyDecision decision = prescriptionSafetyService.evaluate(
                patient,
                prescriptionService.getPrescriptionsForPatient(visit.getPatientId()),
                request.getDrugName(),
                request.getOverrideReason()
        );

        if (!decision.allowSave()) {
            auditService.recordPrescriptionAudit(buildPendingAuditId(visitId, request.getDrugName()), decision.auditAction());
            return buildConflictResponse(decision.message(), "/api/visits/" + visitId + "/prescriptions");
        }

        Prescription prescription = prescriptionService.createPrescription(
                visit,
                request,
                buildInstructions(request.getInstructions(), request.getOverrideReason()),
                decision.auditAction()
        );

        ApiSuccessResponse<Prescription> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.CREATED.value(),
                decision.message(),
                prescription
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/patients/{patientId}/prescriptions")
    public ResponseEntity<?> getPatientPrescriptions(@PathVariable String patientId) {
        if (!patientRepository.existsById(patientId)) {
            return buildValidationErrorResponse(
                    HttpStatus.BAD_REQUEST,
                    "Invalid patientId. Patient does not exist.",
                    "/api/patients/" + patientId + "/prescriptions"
            );
        }

        List<Prescription> prescriptions = prescriptionService.getPrescriptionsForPatient(patientId);
        ApiSuccessResponse<List<Prescription>> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Patient prescriptions fetched successfully",
                prescriptions
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/prescriptions/{prescriptionId}")
    public ResponseEntity<?> getPrescription(@PathVariable Long prescriptionId) {
        Prescription prescription = prescriptionService.getPrescription(prescriptionId).orElse(null);
        if (prescription == null) {
            return buildNotFoundResponse("Prescription not found", "/api/prescriptions/" + prescriptionId);
        }

        ApiSuccessResponse<Prescription> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Prescription fetched successfully",
                prescription
        );
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/prescriptions/{prescriptionId}")
    public ResponseEntity<?> updatePrescription(@PathVariable Long prescriptionId, @Valid @RequestBody UpdatePrescriptionRequest request) {
        Prescription prescription = prescriptionService.updatePrescription(
                prescriptionId,
                request,
                "UPDATE PRESCRIPTION RECORD"
        ).orElse(null);
        if (prescription == null) {
            return buildNotFoundResponse("Prescription not found", "/api/prescriptions/" + prescriptionId);
        }

        ApiSuccessResponse<Prescription> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Prescription updated successfully",
                prescription
        );
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/prescriptions/{prescriptionId}/discontinue")
    public ResponseEntity<?> discontinuePrescription(@PathVariable Long prescriptionId, @Valid @RequestBody DiscontinuePrescriptionRequest request) {
        Prescription prescription = prescriptionService.discontinuePrescription(
                prescriptionId,
                request.getReason(),
                "DISCONTINUE PRESCRIPTION [" + request.getReason().trim() + "]"
        ).orElse(null);
        if (prescription == null) {
            return buildNotFoundResponse(
                    "Prescription not found",
                    "/api/prescriptions/" + prescriptionId + "/discontinue"
            );
        }
        ApiSuccessResponse<Prescription> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Prescription discontinued successfully",
                prescription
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

    private ResponseEntity<ErrorResponse> buildValidationErrorResponse(
            HttpStatus status,
            String message,
            String path
    ) {
        ErrorResponse error = new ErrorResponse(
                Instant.now().toString(),
                status.value(),
                status.getReasonPhrase(),
                message,
                path
        );
        return ResponseEntity.status(status).body(error);
    }

    private ResponseEntity<ErrorResponse> buildConflictResponse(String message, String path) {
        return buildValidationErrorResponse(HttpStatus.CONFLICT, message, path);
    }

    private String buildInstructions(String instructions, String overrideReason) {
        String trimmedInstructions = instructions == null ? "" : instructions.trim();
        String trimmedOverrideReason = overrideReason == null ? "" : overrideReason.trim();

        if (trimmedOverrideReason.isEmpty()) {
            return trimmedInstructions;
        }

        if (trimmedInstructions.isEmpty()) {
            return "Override reason: " + trimmedOverrideReason;
        }

        return trimmedInstructions + "\n\nOverride reason: " + trimmedOverrideReason;
    }

    private String buildPendingAuditId(String visitId, String drugName) {
        String normalizedDrug = drugName == null ? "unknown" : drugName.trim().toUpperCase().replaceAll("[^A-Z0-9]+", "_");
        return "PENDING-" + visitId + "-" + normalizedDrug;
    }
}
