package com.grp_7.meditrack.controllers;

import com.grp_7.meditrack.dto.ApiSuccessResponse;
import com.grp_7.meditrack.dto.ErrorResponse;
import com.grp_7.meditrack.dto.RescheduleVisitRequest;
import com.grp_7.meditrack.dto.ScheduleVisitRequest;
import com.grp_7.meditrack.dto.UpdateVisitRequest;
import com.grp_7.meditrack.dto.Visit;
import com.grp_7.meditrack.services.VisitService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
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
public class VisitController {

    private final VisitService visitService;

    public VisitController(VisitService visitService) {
        this.visitService = visitService;
    }

    @PostMapping("/patients/{patientId}/visits")
    public ResponseEntity<?> scheduleVisit(@PathVariable String patientId, @RequestBody ScheduleVisitRequest request) {
        if (!visitService.patientExists(patientId)) {
            return buildValidationErrorResponse(
                    HttpStatus.BAD_REQUEST,
                    "Invalid patientId. Patient does not exist.",
                    "/api/patients/" + patientId + "/visits"
            );
        }
        if (!visitService.doctorExists(request.getDoctorId())) {
            return buildValidationErrorResponse(
                    HttpStatus.BAD_REQUEST,
                    "Invalid doctorId. Doctor does not exist.",
                    "/api/patients/" + patientId + "/visits"
            );
        }

        Visit visit = visitService.scheduleVisit(patientId, request);

        ApiSuccessResponse<Visit> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.CREATED.value(),
                "Visit scheduled successfully",
                visit
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/patients/{patientId}/visits")
    public ResponseEntity<?> getPatientVisits(@PathVariable String patientId, Authentication authentication) {
        if (!visitService.patientExists(patientId)) {
            return buildValidationErrorResponse(
                    HttpStatus.BAD_REQUEST,
                    "Invalid patientId. Patient does not exist.",
                    "/api/patients/" + patientId + "/visits"
            );
        }

        boolean doctorRequest = authentication != null && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_DOCTOR"::equals);
        List<Visit> patientVisits = doctorRequest
                ? visitService.getPatientVisitsForRequester(patientId, authentication.getName())
                : visitService.getPatientVisits(patientId);

        ApiSuccessResponse<List<Visit>> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Patient visits fetched successfully",
                patientVisits
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/visits/my")
    public ResponseEntity<?> getAuthenticatedDoctorVisits(Authentication authentication) {
        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            return buildValidationErrorResponse(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required.",
                    "/api/visits/my"
            );
        }

        List<Visit> doctorVisits = visitService.getAuthenticatedDoctorVisits(authentication.getName()).orElse(null);
        if (doctorVisits == null) {
            return buildValidationErrorResponse(
                    HttpStatus.FORBIDDEN,
                    "Authenticated user is not a doctor.",
                    "/api/visits/my"
            );
        }

        ApiSuccessResponse<List<Visit>> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Doctor visits fetched successfully",
                doctorVisits
        );
        return ResponseEntity.ok(response);
    }

    @GetMapping("/visits/{visitId}")
    public ResponseEntity<?> getVisit(@PathVariable String visitId, Authentication authentication) {
        boolean doctorRequest = authentication != null && authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_DOCTOR"::equals);
        Visit visit = doctorRequest
                ? visitService.getVisitForRequester(visitId, authentication.getName()).orElse(null)
                : visitService.getVisit(visitId).orElse(null);
        if (visit == null) {
            return buildNotFoundResponse("/api/visits/" + visitId);
        }

        ApiSuccessResponse<Visit> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Visit fetched successfully",
                visit
        );
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/visits/{visitId}")
    public ResponseEntity<?> updateVisit(@PathVariable String visitId, @RequestBody UpdateVisitRequest request) {
        if (request.getPatientId() != null && !visitService.patientExists(request.getPatientId())) {
            return buildValidationErrorResponse(
                    HttpStatus.BAD_REQUEST,
                    "Invalid patientId. Patient does not exist.",
                    "/api/visits/" + visitId
            );
        }
        if (request.getDoctorId() != null && !visitService.doctorExists(request.getDoctorId())) {
            return buildValidationErrorResponse(
                    HttpStatus.BAD_REQUEST,
                    "Invalid doctorId. Doctor does not exist.",
                    "/api/visits/" + visitId
            );
        }

        Visit visit = visitService.updateVisit(visitId, request).orElse(null);
        if (visit == null) {
            return buildNotFoundResponse("/api/visits/" + visitId);
        }

        ApiSuccessResponse<Visit> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Visit updated successfully",
                visit
        );
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/visits/{visitId}/complete")
    public ResponseEntity<?> completeVisit(@PathVariable String visitId, Authentication authentication) {
        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            return buildValidationErrorResponse(
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required.",
                    "/api/visits/" + visitId + "/complete"
            );
        }

        Visit visit = visitService.completeVisitForRequester(visitId, authentication.getName()).orElse(null);
        if (visit == null) {
            return buildNotFoundResponse("/api/visits/" + visitId + "/complete");
        }

        ApiSuccessResponse<Visit> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Visit completed successfully",
                visit
        );
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/visits/{visitId}/cancel")
    public ResponseEntity<?> cancelVisit(@PathVariable String visitId) {
        Visit visit = visitService.cancelVisit(visitId).orElse(null);
        if (visit == null) {
            return buildNotFoundResponse("/api/visits/" + visitId + "/cancel");
        }

        ApiSuccessResponse<Visit> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Visit cancelled successfully",
                visit
        );
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/visits/{visitId}/reschedule")
    public ResponseEntity<?> rescheduleVisit(@PathVariable String visitId, @RequestBody RescheduleVisitRequest request) {
        Visit visit = visitService.rescheduleVisit(visitId, request).orElse(null);
        if (visit == null) {
            return buildNotFoundResponse("/api/visits/" + visitId + "/reschedule");
        }

        ApiSuccessResponse<Visit> response = new ApiSuccessResponse<>(
                Instant.now().toString(),
                HttpStatus.OK.value(),
                "Visit rescheduled successfully",
                visit
        );
        return ResponseEntity.ok(response);
    }

    private ResponseEntity<ErrorResponse> buildNotFoundResponse(String path) {
        ErrorResponse error = new ErrorResponse(
                Instant.now().toString(),
                HttpStatus.NOT_FOUND.value(),
                HttpStatus.NOT_FOUND.getReasonPhrase(),
                "Visit not found",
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
}
