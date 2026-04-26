package com.grp_7.meditrack.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grp_7.meditrack.dto.VisitStatus;
import com.grp_7.meditrack.entities.User;
import com.grp_7.meditrack.entities.VisitEntity;
import com.grp_7.meditrack.exceptions.ApiExceptionHandler;
import com.grp_7.meditrack.repositories.PatientRepository;
import com.grp_7.meditrack.repositories.UserRepository;
import com.grp_7.meditrack.repositories.VisitRepository;
import com.grp_7.meditrack.services.AuditService;
import com.grp_7.meditrack.services.VisitService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class VisitControllerTest {
    @Mock
    private VisitRepository visitRepository;
    @Mock
    private PatientRepository patientRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditService auditService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        VisitController controller = new VisitController(
                new VisitService(visitRepository, patientRepository, userRepository, auditService)
        );
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    @DisplayName("schedule visit creates a visit when patient and doctor ids are valid")
    void scheduleVisitCreatesVisitForValidPatientAndDoctor() throws Exception {
        when(patientRepository.existsById("P000001")).thenReturn(true);
        when(userRepository.findByUserId("D000002")).thenReturn(Optional.of(buildDoctor("D000002")));
        when(visitRepository.existsById(any(String.class))).thenReturn(false);
        when(visitRepository.save(any(VisitEntity.class))).thenAnswer(invocation -> {
            VisitEntity visit = invocation.getArgument(0);
            visit.setVisitId("V123456");
            visit.setCreatedAt(LocalDateTime.of(2026, 4, 1, 8, 0));
            visit.setUpdatedAt(LocalDateTime.of(2026, 4, 1, 8, 0));
            return visit;
        });

        Map<String, Object> request = Map.of(
                "doctorId", "D000002",
                "visitDateTime", "2026-04-02T09:15:00",
                "reasonForVisit", "Quarterly review",
                "notes", "Scheduled from controller test",
                "createdBy", "N000001"
        );

        mockMvc.perform(postJson("/api/patients/P000001/visits", request))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.message").value("Visit scheduled successfully"))
                .andExpect(jsonPath("$.data.visitId").value("V123456"))
                .andExpect(jsonPath("$.data.patientId").value("P000001"))
                .andExpect(jsonPath("$.data.doctorId").value("D000002"))
                .andExpect(jsonPath("$.data.visitDateTime").value("2026-04-02T09:15:00"))
                .andExpect(jsonPath("$.data.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.data.createdBy").value("N000001"));
    }

    @Test
    @DisplayName("schedule visit returns bad request when patient id is invalid")
    void scheduleVisitReturnsBadRequestForInvalidPatientId() throws Exception {
        when(patientRepository.existsById("P999999")).thenReturn(false);

        Map<String, Object> request = Map.of(
                "doctorId", "D000001",
                "visitDateTime", "2026-04-02T09:15:00",
                "reasonForVisit", "Quarterly review",
                "notes", "Scheduled from controller test",
                "createdBy", "N000001"
        );

        mockMvc.perform(postJson("/api/patients/P999999/visits", request))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Invalid patientId. Patient does not exist."))
                .andExpect(jsonPath("$.path").value("/api/patients/P999999/visits"));
    }

    @Test
    @DisplayName("get patient visits returns visits for the requested patient")
    void getPatientVisitsReturnsVisitsForRequestedPatient() throws Exception {
        when(patientRepository.existsById("P000001")).thenReturn(true);
        when(visitRepository.findByPatientIdOrderByVisitDateTimeAscVisitIdAsc("P000001"))
                .thenReturn(List.of(
                        buildVisit(
                                "V000001",
                                "P000001",
                                "D000001",
                                LocalDateTime.of(2026, 3, 24, 9, 0),
                                "Review",
                                "Initial visit",
                                VisitStatus.SCHEDULED,
                                "N000001"
                        ),
                        buildVisit(
                                "V000002",
                                "P000001",
                                "D000003",
                                LocalDateTime.of(2026, 3, 26, 15, 30),
                                "Follow up",
                                "Second visit",
                                VisitStatus.RESCHEDULED,
                                "N000002"
                        )
                ));

        mockMvc.perform(get("/api/patients/P000001/visits"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Patient visits fetched successfully"))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].visitId").value("V000001"))
                .andExpect(jsonPath("$.data[0].patientId").value("P000001"));
    }

    @Test
    @DisplayName("get authenticated doctor visits returns visits for the logged in doctor")
    void getAuthenticatedDoctorVisitsReturnsDoctorDashboardVisits() throws Exception {
        when(userRepository.findById("doctor1@meditrack.com")).thenReturn(Optional.of(
                new User("Doctor", "One", "ACTIVE", "pw", "doctor1@meditrack.com", "D000001", List.of("DOCTOR"))
        ));
        when(visitRepository.findByDoctorIdOrderByVisitDateTimeAscVisitIdAsc("D000001"))
                .thenReturn(List.of(
                        buildVisit(
                                "V000001",
                                "P000001",
                                "D000001",
                                LocalDateTime.of(2026, 3, 24, 9, 0),
                                "Review",
                                "Initial visit",
                                VisitStatus.SCHEDULED,
                                "N000001"
                        ),
                        buildVisit(
                                "V000003",
                                "P000003",
                                "D000001",
                                LocalDateTime.of(2026, 3, 25, 11, 15),
                                "Follow up",
                                "Dashboard visit",
                                VisitStatus.RESCHEDULED,
                                "N000003"
                        )
                ));

        mockMvc.perform(get("/api/visits/my")
                        .principal(new UsernamePasswordAuthenticationToken("doctor1@meditrack.com", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Doctor visits fetched successfully"))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].doctorId").value("D000001"))
                .andExpect(jsonPath("$.data[1].doctorId").value("D000001"));
    }

    @Test
    @DisplayName("get authenticated doctor visits returns forbidden for a non doctor user")
    void getAuthenticatedDoctorVisitsReturnsForbiddenForNonDoctor() throws Exception {
        when(userRepository.findById("nurse1@meditrack.com")).thenReturn(Optional.of(
                new User("Nurse", "One", "ACTIVE", "pw", "nurse1@meditrack.com", "N000001", List.of("NURSE"))
        ));

        mockMvc.perform(get("/api/visits/my")
                        .principal(new UsernamePasswordAuthenticationToken("nurse1@meditrack.com", null, List.of())))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.message").value("Authenticated user is not a doctor."))
                .andExpect(jsonPath("$.path").value("/api/visits/my"));
    }

    @Test
    @DisplayName("get visit returns the stored visit")
    void getVisitReturnsStoredVisit() throws Exception {
        when(visitRepository.findById("V000001")).thenReturn(Optional.of(buildVisit(
                "V000001",
                "P000001",
                "D000001",
                LocalDateTime.of(2026, 3, 24, 9, 0),
                "Review",
                "Initial visit",
                VisitStatus.SCHEDULED,
                "N000001"
        )));

        mockMvc.perform(get("/api/visits/V000001"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Visit fetched successfully"))
                .andExpect(jsonPath("$.data.visitId").value("V000001"))
                .andExpect(jsonPath("$.data.patientId").value("P000001"))
                .andExpect(jsonPath("$.data.doctorId").value("D000001"))
                .andExpect(jsonPath("$.data.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.data.createdBy").value("N000001"));
    }

    @Test
    @DisplayName("patch visit updates the provided fields")
    void patchVisitUpdatesProvidedFields() throws Exception {
        VisitEntity existingVisit = buildVisit(
                "V000001",
                "P000001",
                "D000001",
                LocalDateTime.of(2026, 3, 24, 9, 0),
                "Review",
                "Initial visit",
                VisitStatus.SCHEDULED,
                "N000001"
        );
        VisitEntity updatedVisit = buildVisit(
                "V000001",
                "P000001",
                "D000004",
                LocalDateTime.of(2026, 3, 24, 9, 0),
                "Updated consultation",
                "Updated from test",
                VisitStatus.COMPLETED,
                "N000001"
        );

        when(userRepository.findByUserId("D000004")).thenReturn(Optional.of(buildDoctor("D000004")));
        when(visitRepository.findById("V000001")).thenReturn(Optional.of(existingVisit));
        when(visitRepository.save(any(VisitEntity.class))).thenReturn(updatedVisit);

        Map<String, Object> request = Map.of(
                "doctorId", "D000004",
                "reasonForVisit", "Updated consultation",
                "notes", "Updated from test",
                "status", VisitStatus.COMPLETED.name()
        );

        mockMvc.perform(patchJson("/api/visits/V000001", request))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Visit updated successfully"))
                .andExpect(jsonPath("$.data.visitId").value("V000001"))
                .andExpect(jsonPath("$.data.doctorId").value("D000004"))
                .andExpect(jsonPath("$.data.reasonForVisit").value("Updated consultation"))
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));
    }

    @Test
    @DisplayName("cancel visit marks the visit as cancelled")
    void cancelVisitMarksVisitAsCancelled() throws Exception {
        VisitEntity existingVisit = buildVisit(
                "V000001",
                "P000001",
                "D000001",
                LocalDateTime.of(2026, 3, 24, 9, 0),
                "Review",
                "Initial visit",
                VisitStatus.SCHEDULED,
                "N000001"
        );
        VisitEntity cancelledVisit = buildVisit(
                "V000001",
                "P000001",
                "D000001",
                LocalDateTime.of(2026, 3, 24, 9, 0),
                "Review",
                "Initial visit",
                VisitStatus.CANCELLED,
                "N000001"
        );

        when(visitRepository.findById("V000001")).thenReturn(Optional.of(existingVisit));
        when(visitRepository.save(any(VisitEntity.class))).thenReturn(cancelledVisit);

        mockMvc.perform(patch("/api/visits/V000001/cancel"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Visit cancelled successfully"))
                .andExpect(jsonPath("$.data.visitId").value("V000001"))
                .andExpect(jsonPath("$.data.status").value("CANCELLED"));
    }

    @Test
    @DisplayName("reschedule visit updates the visit time and status")
    void rescheduleVisitUpdatesTimeAndStatus() throws Exception {
        VisitEntity existingVisit = buildVisit(
                "V000001",
                "P000001",
                "D000001",
                LocalDateTime.of(2026, 3, 24, 9, 0),
                "Review",
                "Initial visit",
                VisitStatus.SCHEDULED,
                "N000001"
        );
        VisitEntity rescheduledVisit = buildVisit(
                "V000001",
                "P000001",
                "D000001",
                LocalDateTime.of(2026, 3, 25, 15, 45),
                "Review",
                "Moved due to doctor availability",
                VisitStatus.RESCHEDULED,
                "N000001"
        );

        when(visitRepository.findById("V000001")).thenReturn(Optional.of(existingVisit));
        when(visitRepository.save(any(VisitEntity.class))).thenReturn(rescheduledVisit);

        Map<String, Object> request = Map.of(
                "visitDateTime", "2026-03-25T15:45:00",
                "notes", "Moved due to doctor availability"
        );

        mockMvc.perform(patchJson("/api/visits/V000001/reschedule", request))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Visit rescheduled successfully"))
                .andExpect(jsonPath("$.data.visitId").value("V000001"))
                .andExpect(jsonPath("$.data.visitDateTime").value("2026-03-25T15:45:00"))
                .andExpect(jsonPath("$.data.notes").value("Moved due to doctor availability"))
                .andExpect(jsonPath("$.data.status").value("RESCHEDULED"));
    }

    @Test
    @DisplayName("complete visit marks the authenticated doctor's visit as completed")
    void completeVisitMarksDoctorsVisitAsCompleted() throws Exception {
        VisitEntity scheduledVisit = buildVisit(
                "V000001",
                "P000001",
                "D000001",
                LocalDateTime.of(2026, 3, 24, 9, 0),
                "Review",
                "Initial visit",
                VisitStatus.SCHEDULED,
                "N000001"
        );
        VisitEntity completedVisit = buildVisit(
                "V000001",
                "P000001",
                "D000001",
                LocalDateTime.of(2026, 3, 24, 9, 0),
                "Review",
                "Initial visit",
                VisitStatus.COMPLETED,
                "N000001"
        );

        when(userRepository.findById("doctor1@meditrack.com")).thenReturn(Optional.of(
                new User("Doctor", "One", "ACTIVE", "pw", "doctor1@meditrack.com", "D000001", List.of("DOCTOR"))
        ));
        when(visitRepository.findById("V000001")).thenReturn(Optional.of(scheduledVisit));
        when(visitRepository.save(any(VisitEntity.class))).thenReturn(completedVisit);

        mockMvc.perform(patch("/api/visits/V000001/complete")
                        .principal(new UsernamePasswordAuthenticationToken("doctor1@meditrack.com", null, List.of())))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Visit completed successfully"))
                .andExpect(jsonPath("$.data.visitId").value("V000001"))
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));
    }

    @Test
    @DisplayName("get visit returns not found when the visit does not exist")
    void getVisitReturnsNotFoundWhenMissing() throws Exception {
        when(visitRepository.findById("V999999")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/visits/V999999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Visit not found"))
                .andExpect(jsonPath("$.path").value("/api/visits/V999999"));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder patchJson(
            String url,
            Object body
    ) throws Exception {
        return patch(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder postJson(
            String url,
            Object body
    ) throws Exception {
        return post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    private User buildDoctor(String doctorId) {
        return new User("Doctor", "User", "ACTIVE", "pw", doctorId.toLowerCase() + "@meditrack.com", doctorId, List.of("DOCTOR"));
    }

    private VisitEntity buildVisit(String visitId, String patientId, String doctorId, LocalDateTime visitDateTime, String reasonForVisit, String notes, VisitStatus status, String createdBy) {
        return new VisitEntity(visitId,patientId,doctorId,visitDateTime,reasonForVisit,notes,status,LocalDateTime.of(2026, 3, 20, 10, 0),LocalDateTime.of(2026, 3, 20, 10, 0), createdBy);
    }
}
