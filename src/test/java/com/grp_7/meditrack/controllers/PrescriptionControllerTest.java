package com.grp_7.meditrack.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grp_7.meditrack.dto.CreatePrescriptionRequest;
import com.grp_7.meditrack.dto.DiscontinuePrescriptionRequest;
import com.grp_7.meditrack.dto.Prescription;
import com.grp_7.meditrack.dto.PrescriptionStatus;
import com.grp_7.meditrack.dto.UpdatePrescriptionRequest;
import com.grp_7.meditrack.dto.Visit;
import com.grp_7.meditrack.dto.VisitStatus;
import com.grp_7.meditrack.entities.Patient;
import com.grp_7.meditrack.exceptions.ApiExceptionHandler;
import com.grp_7.meditrack.repositories.PatientRepository;
import com.grp_7.meditrack.services.AuditService;
import com.grp_7.meditrack.services.PrescriptionSafetyService;
import com.grp_7.meditrack.services.PrescriptionService;
import com.grp_7.meditrack.services.VisitService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PrescriptionControllerTest {

    @Mock
    private VisitService visitService;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private PrescriptionService prescriptionService;

    @Mock
    private AuditService auditService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        PrescriptionController controller = new PrescriptionController(
                visitService,
                patientRepository,
                prescriptionService,
                new PrescriptionSafetyService(),
                auditService
        );

        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator)
                .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    @DisplayName("TC1 no interaction no allergy no duplicate saves prescription")
    void createPrescriptionAllowsWhenNoIssuesDetected() throws Exception {
        stubVisit("V000010", "1");
        when(patientRepository.findById("1")).thenReturn(Optional.of(buildPatient("1", List.of(), List.of())));
        when(prescriptionService.getPrescriptionsForPatient("1")).thenReturn(List.of());
        when(prescriptionService.createPrescription(any(), any(), anyString(), anyString())).thenReturn(
                buildPrescription(3L, "V000010", "1", "D000001", "Amoxicillin", "500mg", "1", 7, "Take with food", PrescriptionStatus.ACTIVE)
        );

        CreatePrescriptionRequest request = buildCreateRequest("Amoxicillin");

        mockMvc.perform(postJson("/api/visits/V000010/prescriptions", request))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.message").value("Prescription created successfully"))
                .andExpect(jsonPath("$.data.drugName").value("Amoxicillin"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }

    @Test
    @DisplayName("TC2 mild interaction requires override before saving")
    void createPrescriptionWarnsForMildInteractionWithoutOverride() throws Exception {
        stubVisit("V000011", "1");
        when(patientRepository.findById("1")).thenReturn(Optional.of(buildPatient("1", List.of(), List.of("Lisinopril"))));
        when(prescriptionService.getPrescriptionsForPatient("1")).thenReturn(List.of());

        CreatePrescriptionRequest request = buildCreateRequest("Spironolactone");

        mockMvc.perform(postJson("/api/visits/V000011/prescriptions", request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Warning: mild drug interaction detected with Lisinopril. Provide an override reason to continue."));

        verify(auditService).recordPrescriptionAudit("PENDING-V000011-SPIRONOLACTONE", "WARN MILD DRUG INTERACTION - OVERRIDE REQUIRED");
    }

    @Test
    @DisplayName("TC2 override reason allows mild interaction prescription to save")
    void createPrescriptionAllowsMildInteractionWithOverride() throws Exception {
        stubVisit("V000012", "1");
        when(patientRepository.findById("1")).thenReturn(Optional.of(buildPatient("1", List.of(), List.of("Lisinopril"))));
        when(prescriptionService.getPrescriptionsForPatient("1")).thenReturn(List.of());
        when(prescriptionService.createPrescription(any(), any(), anyString(), anyString())).thenReturn(
                buildPrescription(
                        3L,
                        "V000012",
                        "1",
                        "D000001",
                        "Spironolactone",
                        "500mg",
                        "1",
                        7,
                        "Take with food\n\nOverride reason: Benefits outweigh the risk and monitoring is planned.",
                        PrescriptionStatus.ACTIVE
                )
        );

        CreatePrescriptionRequest request = buildCreateRequest("Spironolactone");
        request.setOverrideReason("Benefits outweigh the risk and monitoring is planned.");

        mockMvc.perform(postJson("/api/visits/V000012/prescriptions", request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.message").value("Prescription created successfully after override."))
                .andExpect(jsonPath("$.data.instructions").value("Take with food\n\nOverride reason: Benefits outweigh the risk and monitoring is planned."));
    }

    @Test
    @DisplayName("TC3 severe interaction blocks prescription")
    void createPrescriptionBlocksHighSeverityInteraction() throws Exception {
        stubVisit("V000013", "1");
        when(patientRepository.findById("1")).thenReturn(Optional.of(buildPatient("1", List.of(), List.of("Warfarin"))));
        when(prescriptionService.getPrescriptionsForPatient("1")).thenReturn(List.of());

        CreatePrescriptionRequest request = buildCreateRequest("Aspirin");

        mockMvc.perform(postJson("/api/visits/V000013/prescriptions", request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Prescription blocked: high-severity drug interaction detected with Warfarin."));

        verify(auditService).recordPrescriptionAudit("PENDING-V000013-ASPIRIN", "BLOCK PRESCRIPTION DUE TO HIGH-SEVERITY INTERACTION");
    }

    @Test
    @DisplayName("TC4 patient allergy blocks prescription")
    void createPrescriptionBlocksAllergyConflict() throws Exception {
        stubVisit("V000014", "1");
        when(patientRepository.findById("1")).thenReturn(Optional.of(buildPatient("1", List.of("Aspirin"), List.of())));
        when(prescriptionService.getPrescriptionsForPatient("1")).thenReturn(List.of());

        CreatePrescriptionRequest request = buildCreateRequest("Aspirin");

        mockMvc.perform(postJson("/api/visits/V000014/prescriptions", request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Prescription blocked: patient has a recorded allergy to this medication."));

        verify(auditService).recordPrescriptionAudit("PENDING-V000014-ASPIRIN", "BLOCK PRESCRIPTION DUE TO ALLERGY");
    }

    @Test
    @DisplayName("TC5 combined allergy and interaction blocks prescription")
    void createPrescriptionBlocksCombinedAllergyAndInteraction() throws Exception {
        stubVisit("V000015", "1");
        when(patientRepository.findById("1")).thenReturn(Optional.of(buildPatient("1", List.of("Aspirin"), List.of("Warfarin"))));
        when(prescriptionService.getPrescriptionsForPatient("1")).thenReturn(List.of());

        CreatePrescriptionRequest request = buildCreateRequest("Aspirin");

        mockMvc.perform(postJson("/api/visits/V000015/prescriptions", request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Prescription blocked: patient allergy and drug interaction detected."));

        verify(auditService).recordPrescriptionAudit("PENDING-V000015-ASPIRIN", "BLOCK PRESCRIPTION DUE TO ALLERGY AND INTERACTION");
    }

    @Test
    @DisplayName("TC6 duplicate active medication blocks prescription")
    void createPrescriptionBlocksDuplicateMedication() throws Exception {
        stubVisit("V000016", "1");
        when(patientRepository.findById("1")).thenReturn(Optional.of(buildPatient("1", List.of(), List.of())));
        when(prescriptionService.getPrescriptionsForPatient("1")).thenReturn(List.of(
                buildPrescription(1L, "V000001", "1", "D000001", "Metformin", "500mg", "2", 30, "Take after meals", PrescriptionStatus.ACTIVE)
        ));

        CreatePrescriptionRequest request = buildCreateRequest("Metformin");

        mockMvc.perform(postJson("/api/visits/V000016/prescriptions", request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Prescription blocked: the same medication is already active for this patient."));

        verify(auditService).recordPrescriptionAudit("PENDING-V000016-METFORMIN", "BLOCK DUPLICATE PRESCRIPTION");
    }

    @Test
    @DisplayName("create prescription returns 404 when visit does not exist")
    void createPrescriptionReturnsNotFoundWhenVisitMissing() throws Exception {
        when(visitService.getVisit("V999999")).thenReturn(Optional.empty());

        mockMvc.perform(postJson("/api/visits/V999999/prescriptions", buildCreateRequest("Aspirin")))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Visit not found"))
                .andExpect(jsonPath("$.path").value("/api/visits/V999999/prescriptions"));
    }

    @Test
    @DisplayName("create prescription returns 400 when dosage format is invalid")
    void createPrescriptionRejectsInvalidDosage() throws Exception {
        CreatePrescriptionRequest request = buildCreateRequest("Amoxicillin");
        request.setDosage("0 mg");

        mockMvc.perform(postJson("/api/visits/V000017/prescriptions", request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Dosage must be a positive value, for example 1 or 1mg"));
    }

    @Test
    @DisplayName("create prescription returns 400 when frequency is zero")
    void createPrescriptionRejectsZeroFrequency() throws Exception {
        CreatePrescriptionRequest request = buildCreateRequest("Amoxicillin");
        request.setFrequency("0");

        mockMvc.perform(postJson("/api/visits/V000017/prescriptions", request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Frequency must be a positive whole number"));
    }

    @Test
    @DisplayName("create prescription returns 400 when duration is zero")
    void createPrescriptionRejectsZeroDuration() throws Exception {
        CreatePrescriptionRequest request = buildCreateRequest("Amoxicillin");
        request.setDurationDays(0);

        mockMvc.perform(postJson("/api/visits/V000018/prescriptions", request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Duration must be greater than 0 days"));
    }

    @Test
    @DisplayName("get patient prescriptions returns list when patient exists")
    void getPatientPrescriptionsReturnsListWhenPatientExists() throws Exception {
        when(patientRepository.existsById("1")).thenReturn(true);
        when(prescriptionService.getPrescriptionsForPatient("1")).thenReturn(List.of(
                buildPrescription(1L, "V000001", "1", "D000001", "Metformin", "500mg", "2", 30, "Take after meals", PrescriptionStatus.ACTIVE)
        ));

        mockMvc.perform(get("/api/patients/1/prescriptions"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Patient prescriptions fetched successfully"))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].prescriptionId").value(1))
                .andExpect(jsonPath("$.data[0].drugName").value("Metformin"));
    }

    @Test
    @DisplayName("get patient prescriptions returns 400 when patient does not exist")
    void getPatientPrescriptionsReturnsBadRequestWhenPatientMissing() throws Exception {
        when(patientRepository.existsById("P999")).thenReturn(false);

        mockMvc.perform(get("/api/patients/P999/prescriptions"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Invalid patientId. Patient does not exist."))
                .andExpect(jsonPath("$.path").value("/api/patients/P999/prescriptions"));
    }

    @Test
    @DisplayName("get prescription returns 200 when prescription exists")
    void getPrescriptionReturnsOkWhenFound() throws Exception {
        when(prescriptionService.getPrescription(1L)).thenReturn(Optional.of(
                buildPrescription(1L, "V000001", "1", "D000001", "Metformin", "500mg", "2", 30, "Take after meals", PrescriptionStatus.ACTIVE)
        ));

        mockMvc.perform(get("/api/prescriptions/1"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Prescription fetched successfully"))
                .andExpect(jsonPath("$.data.prescriptionId").value(1))
                .andExpect(jsonPath("$.data.drugName").value("Metformin"));
    }

    @Test
    @DisplayName("get prescription returns 404 when prescription does not exist")
    void getPrescriptionReturnsNotFoundWhenMissing() throws Exception {
        when(prescriptionService.getPrescription(99999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/prescriptions/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Prescription not found"))
                .andExpect(jsonPath("$.path").value("/api/prescriptions/99999"));
    }

    @Test
    @DisplayName("update prescription patches fields when prescription exists")
    void updatePrescriptionPatchesFieldsWhenFound() throws Exception {
        UpdatePrescriptionRequest request = new UpdatePrescriptionRequest();
        request.setDosage("750mg");
        request.setFrequency("3");
        when(prescriptionService.updatePrescription(eq(1L), eq(request), anyString())).thenReturn(Optional.of(
                buildPrescription(1L, "V000001", "1", "D000001", "Metformin", "750mg", "3", 30, "Take after meals", PrescriptionStatus.ACTIVE)
        ));

        mockMvc.perform(patchJson("/api/prescriptions/1", request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Prescription updated successfully"))
                .andExpect(jsonPath("$.data.prescriptionId").value(1))
                .andExpect(jsonPath("$.data.dosage").value("750mg"))
                .andExpect(jsonPath("$.data.frequency").value("3"));
    }

    @Test
    @DisplayName("update prescription returns 404 when prescription does not exist")
    void updatePrescriptionReturnsNotFoundWhenMissing() throws Exception {
        UpdatePrescriptionRequest request = new UpdatePrescriptionRequest();
        request.setDosage("750mg");
        when(prescriptionService.updatePrescription(eq(99999L), eq(request), anyString())).thenReturn(Optional.empty());

        mockMvc.perform(patchJson("/api/prescriptions/99999", request))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Prescription not found"))
                .andExpect(jsonPath("$.path").value("/api/prescriptions/99999"));
    }

    @Test
    @DisplayName("discontinue prescription sets status to discontinued")
    void discontinuePrescriptionSetsStatus() throws Exception {
        when(prescriptionService.discontinuePrescription(eq(1L), eq("Side effects"), anyString())).thenReturn(Optional.of(
                buildPrescription(1L, "V000001", "1", "D000001", "Metformin", "500mg", "2", 30, "Take after meals", PrescriptionStatus.DISCONTINUED, LocalDateTime.of(2026, 3, 20, 11, 0), "Side effects")
        ));
        DiscontinuePrescriptionRequest request = new DiscontinuePrescriptionRequest();
        request.setReason("Side effects");

        mockMvc.perform(patchJson("/api/prescriptions/1/discontinue", request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Prescription discontinued successfully"))
                .andExpect(jsonPath("$.data.prescriptionId").value(1))
                .andExpect(jsonPath("$.data.status").value("DISCONTINUED"))
                .andExpect(jsonPath("$.data.discontinueReason").value("Side effects"));
    }

    @Test
    @DisplayName("discontinue prescription returns 404 when prescription does not exist")
    void discontinuePrescriptionReturnsNotFoundWhenMissing() throws Exception {
        when(prescriptionService.discontinuePrescription(eq(99999L), eq("Other"), anyString())).thenReturn(Optional.empty());
        DiscontinuePrescriptionRequest request = new DiscontinuePrescriptionRequest();
        request.setReason("Other");

        mockMvc.perform(patchJson("/api/prescriptions/99999/discontinue", request))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Prescription not found"))
                .andExpect(jsonPath("$.path").value("/api/prescriptions/99999/discontinue"));
    }

    private void stubVisit(String visitId, String patientId) {
        Visit visit = new Visit(
                visitId,
                patientId,
                "D000001",
                LocalDateTime.of(2026, 3, 20, 10, 30),
                "Routine follow-up",
                "Notes",
                VisitStatus.SCHEDULED,
                LocalDateTime.of(2026, 3, 12, 9, 0),
                LocalDateTime.of(2026, 3, 12, 9, 0),
                "N000001"
        );
        when(visitService.getVisit(visitId)).thenReturn(Optional.of(visit));
    }

    private CreatePrescriptionRequest buildCreateRequest(String drugName) {
        CreatePrescriptionRequest request = new CreatePrescriptionRequest();
        request.setDrugName(drugName);
        request.setDosage("500mg");
        request.setFrequency("1");
        request.setDurationDays(7);
        request.setInstructions("Take with food");
        return request;
    }

    private Patient buildPatient(String patientId, List<String> allergies, List<String> activeMedications) {
        return new Patient(
                patientId,
                "John",
                "Doe",
                LocalDate.of(1990, 5, 10),
                "M",
                null,
                "0871234567",
                "john.doe@example.com",
                "12 Main Street, Dublin",
                "1234567A",
                allergies,
                List.of(),
                activeMedications
        );
    }

    private Prescription buildPrescription(
            Long prescriptionId,
            String visitId,
            String patientId,
            String doctorId,
            String drugName,
            String dosage,
            String frequency,
            Integer durationDays,
            String instructions,
            PrescriptionStatus status
    ) {
        return buildPrescription(
                prescriptionId,
                visitId,
                patientId,
                doctorId,
                drugName,
                dosage,
                frequency,
                durationDays,
                instructions,
                status,
                null,
                null
        );
    }

    private Prescription buildPrescription(
            Long prescriptionId,
            String visitId,
            String patientId,
            String doctorId,
            String drugName,
            String dosage,
            String frequency,
            Integer durationDays,
            String instructions,
            PrescriptionStatus status,
            LocalDateTime discontinuedAt,
            String discontinueReason
    ) {
        return new Prescription(
                prescriptionId,
                visitId,
                patientId,
                doctorId,
                drugName,
                dosage,
                frequency,
                durationDays,
                instructions,
                status,
                LocalDateTime.of(2026, 3, 12, 10, 0),
                LocalDateTime.of(2026, 3, 12, 10, 0),
                discontinuedAt,
                discontinueReason
        );
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder postJson(
            String url,
            Object body
    ) throws Exception {
        return post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder patchJson(
            String url,
            Object body
    ) throws Exception {
        return patch(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }
}
