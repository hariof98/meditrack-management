package com.grp_7.meditrack.services;

import com.grp_7.meditrack.dto.RescheduleVisitRequest;
import com.grp_7.meditrack.dto.ScheduleVisitRequest;
import com.grp_7.meditrack.dto.UpdateVisitRequest;
import com.grp_7.meditrack.dto.Visit;
import com.grp_7.meditrack.dto.VisitStatus;
import com.grp_7.meditrack.entities.User;
import com.grp_7.meditrack.entities.VisitEntity;
import com.grp_7.meditrack.repositories.PatientRepository;
import com.grp_7.meditrack.repositories.UserRepository;
import com.grp_7.meditrack.repositories.VisitRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VisitServiceTest {

    @Mock
    private VisitRepository visitRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditService auditService;

    @InjectMocks
    private VisitService visitService;


    // Test case 1: check if the doctor id exists in the system
    @Test
    @DisplayName("Doctor exists returns true when user id given is belongs to a doctor")
    void doctorExistsReturnsTrueForDoctorUserId() {
        when(userRepository.findByUserId("D000001"))
                .thenReturn(Optional.of(new User("Doctor", "doc", "ACTIVE", "pw", "doctor1@meditrack.com", "D000001", List.of("DOCTOR"))));

        boolean result = visitService.doctorExists("D000001");

        assertTrue(result);
    }

    // Test case 2: check if the doctor id exists in the system and return valid error
    @Test
    @DisplayName("Doctor not exists returns error when invalid user id given")
    void doctorNotExistsReturnsErrorForDoctorUserId() {
        when(userRepository.findByUserId("D000002"))
                .thenReturn(Optional.of(new User("Nurse1", "Nurse", "ACTIVE", "pw", "nurse1@meditrack.com", "D000001", List.of("NURSE"))));


        boolean result = visitService.doctorExists("D000002");

        assertFalse(result);
    }

    // Test case 3: Schedule a new visit
    @Test
    @DisplayName("schedule visit persists a scheduled visit")
    void scheduleVisitPersistsScheduledVisit() {
        ScheduleVisitRequest request = new ScheduleVisitRequest();
        request.setDoctorId("D000002");
        request.setVisitDateTime(LocalDateTime.of(2026, 4, 2, 9, 15));
        request.setReasonForVisit("Regular Checkup");
        request.setNotes("Note 1");
        request.setCreatedBy("N000001");

        when(visitRepository.existsById(any(String.class))).thenReturn(false);
        when(visitRepository.save(any(VisitEntity.class))).thenAnswer(invocation -> {
            VisitEntity visit = invocation.getArgument(0);
            visit.setCreatedAt(LocalDateTime.of(2026, 4, 1, 8, 0));
            visit.setUpdatedAt(LocalDateTime.of(2026, 4, 1, 8, 0));
            return visit;
        });

        Visit result = visitService.scheduleVisit("P000001", request);

        assertTrue(result.getVisitId().matches("V\\d{6}"));
        assertEquals("P000001", result.getPatientId());
        assertEquals("D000002", result.getDoctorId());
        assertEquals(VisitStatus.SCHEDULED, result.getStatus());
        assertEquals("N000001", result.getCreatedBy());
    }

    // Test case 4: Get visits for authenticated doctors
    @Test
    @DisplayName("get authenticated doctor visits returns only logged in doctor visits")
    void getAuthenticatedDoctorVisitsReturnsDoctorVisits() {
        when(userRepository.findById("doctor1@meditrack.com"))
                .thenReturn(Optional.of(new User("Doctor", "One", "ACTIVE", "pw", "doctor1@meditrack.com", "D000001", List.of("DOCTOR"))));
        when(visitRepository.findByDoctorIdOrderByVisitDateTimeAscVisitIdAsc("D000001"))
                .thenReturn(List.of(
                        buildVisit("V000001", "P000001", "D000001", VisitStatus.SCHEDULED),
                        buildVisit("V000002", "P000002", "D000001", VisitStatus.RESCHEDULED)
                ));

        Optional<List<Visit>> result = visitService.getAuthenticatedDoctorVisits("doctor1@meditrack.com");

        assertTrue(result.isPresent());
        assertEquals(2, result.get().size());
        assertEquals("D000001", result.get().get(0).getDoctorId());
        assertEquals("D000001", result.get().get(1).getDoctorId());
    }

    @Test
    @DisplayName("complete visit updates an assigned doctor's actionable visit")
    void completeVisitForRequesterMarksVisitCompleted() {
        VisitEntity scheduledVisit = buildVisit("V000001", "P000001", "D000001", VisitStatus.SCHEDULED);

        when(userRepository.findById("doctor1@meditrack.com"))
                .thenReturn(Optional.of(new User("Doctor", "One", "ACTIVE", "pw", "doctor1@meditrack.com", "D000001", List.of("DOCTOR"))));
        when(visitRepository.findById("V000001")).thenReturn(Optional.of(scheduledVisit));
        when(visitRepository.save(any(VisitEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Optional<Visit> result = visitService.completeVisitForRequester("V000001", "doctor1@meditrack.com");

        assertTrue(result.isPresent());
        assertEquals(VisitStatus.COMPLETED, result.get().getStatus());
    }

    @Test
    @DisplayName("cancel visit rejects completed visit status")
    void cancelVisitRejectsCompletedStatus() {
        VisitEntity completedVisit = buildVisit("V000001", "P000001", "D000001", VisitStatus.COMPLETED);

        when(visitRepository.findById("V000001")).thenReturn(Optional.of(completedVisit));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> visitService.cancelVisit("V000001"));

        assertEquals("Only scheduled or rescheduled visits can be cancelled.", error.getMessage());
    }

    private VisitEntity buildVisit(String visitId, String patientId, String doctorId, VisitStatus status) {
        return new VisitEntity(visitId, patientId, doctorId, LocalDateTime.of(2026, 3, 24, 9, 0), "Review", "Initial visit", status, LocalDateTime.of(2026, 3, 20, 10, 0), LocalDateTime.of(2026, 3, 20, 10, 0), "N000001");
    }

}
