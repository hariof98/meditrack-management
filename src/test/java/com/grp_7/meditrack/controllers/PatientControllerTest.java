package com.grp_7.meditrack.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grp_7.meditrack.dto.BloodGroup;
import com.grp_7.meditrack.entities.Patient;
import com.grp_7.meditrack.exceptions.ApiExceptionHandler;
import com.grp_7.meditrack.repositories.PatientRepository;
import com.grp_7.meditrack.services.AuditService;
import com.grp_7.meditrack.services.PatientService;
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
class PatientControllerTest {

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private AuditService auditService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        PatientController controller = new PatientController(
                new PatientService(patientRepository, auditService)
        );
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator())
                .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    @DisplayName("create patient returns conflict when PPS number already exists")
    void createPatientReturnsConflictWhenPpsExists() throws Exception {
        Map<String, Object> request = validCreateRequest();
        when(patientRepository.existsByPpsNumber("1234567AA")).thenReturn(true);

        mockMvc.perform(postJson("/api/patients", request))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("A patient with this PPS number already exists."))
                .andExpect(jsonPath("$.path").value("/api/patients"));
    }

    @Test
    @DisplayName("create patient returns conflict when name and date of birth already exist")
    void createPatientReturnsConflictWhenNameAndDobMatch() throws Exception {
        Map<String, Object> request = validCreateRequest();
        when(patientRepository.existsByPpsNumber("1234567AA")).thenReturn(false);
        when(patientRepository.existsByFirstNameIgnoreCaseAndLastNameIgnoreCaseAndDateOfBirth(
                eq("John"),
                eq("Doe"),
                eq(LocalDate.of(1980, 5, 15))
        )).thenReturn(true);

        mockMvc.perform(postJson("/api/patients", request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("A patient with the same name and date of birth already exists."))
                .andExpect(jsonPath("$.path").value("/api/patients"));
    }

    @Test
    @DisplayName("create patient returns a structured success response")
    void createPatientReturnsStructuredSuccessResponse() throws Exception {
        Map<String, Object> request = Map.ofEntries(
                Map.entry("firstName", "John"),
                Map.entry("lastName", "Doe"),
                Map.entry("dateOfBirth", "1980-05-15"),
                Map.entry("gender", "M"),
                Map.entry("bloodGroup", "O_POSITIVE"),
                Map.entry("phoneNumber", "0871234567"),
                Map.entry("email", "john.doe@example.com"),
                Map.entry("address", "12 Main Street, Dublin"),
                Map.entry("ppsNumber", "1234567AA"),
                Map.entry("allergies", List.of("Penicillin")),
                Map.entry("currentMedicalIssues", List.of("Hypertension")),
                Map.entry("activeMedications", List.of("Amlodipine"))
        );

        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(postJson("/api/patients", request))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.message").value("Patient created successfully"))
                .andExpect(jsonPath("$.data.patientId").isString())
                .andExpect(jsonPath("$.data.firstName").value("John"))
                .andExpect(jsonPath("$.data.lastName").value("Doe"))
                .andExpect(jsonPath("$.data.dateOfBirth").value("1980-05-15"))
                .andExpect(jsonPath("$.data.bloodGroup").doesNotExist())
                .andExpect(jsonPath("$.data.phoneNumber").doesNotExist())
                .andExpect(jsonPath("$.data.address").doesNotExist());
    }

    @Test
    @DisplayName("create patient accepts current date of birth")
    void createPatientAcceptsCurrentDateOfBirth() throws Exception {
        Map<String, Object> request = validCreateRequest();
        request.put("dateOfBirth", LocalDate.now().toString());

        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(postJson("/api/patients", request))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(201))
                .andExpect(jsonPath("$.message").value("Patient created successfully"))
                .andExpect(jsonPath("$.data.dateOfBirth").value(LocalDate.now().toString()));
    }

    @Test
    @DisplayName("get patients returns the stored patient list")
    void getPatientsReturnsInMemoryPatientList() throws Exception {
        Patient patient = buildPatient(
                "1",
                "Jane",
                "Doe",
                LocalDate.of(1993, 8, 21),
                "F",
                BloodGroup.A_NEGATIVE,
                "+353861112223",
                "jane.doe@example.com",
                "45 River Road, Cork",
                "PPS000101A",
                List.of("Dust"),
                List.of("Asthma"),
                List.of("Inhaler")
        );
        when(patientRepository.findAll()).thenReturn(List.of(patient));

        mockMvc.perform(get("/api/patients"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Patients fetched successfully"))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].firstName").value("Jane"))
                .andExpect(jsonPath("$.data[0].bloodGroup").value("A_NEGATIVE"));
    }

    @Test
    @DisplayName("get patient by id returns the matching patient")
    void getPatientByIdReturnsMatchingPatient() throws Exception {
        when(patientRepository.findById("1")).thenReturn(Optional.of(buildPatient(
                "1",
                "Mary",
                "Smith",
                LocalDate.of(1996, 1, 9),
                "F",
                BloodGroup.B_POSITIVE,
                "+353851234999",
                "mary.smith@example.com",
                "8 Hill View, Galway",
                "PPS000102A",
                List.of("Peanuts"),
                List.of("Migraine"),
                List.of("Ibuprofen")
        )));

        mockMvc.perform(get("/api/patients/1"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.data.patientId").value("1"))
                .andExpect(jsonPath("$.data.firstName").value("Mary"))
                .andExpect(jsonPath("$.data.lastName").value("Smith"));
    }

    @Test
    @DisplayName("patch patient updates only the provided fields")
    void patchPatientUpdatesProvidedFields() throws Exception {
        Patient existingPatient = buildPatient(
                "1",
                "James",
                "Brown",
                LocalDate.of(1972, 11, 3),
                "M",
                BloodGroup.AB_POSITIVE,
                "+353858887777",
                "james.brown@example.com",
                "19 Oak Avenue, Limerick",
                "PPS000103A",
                List.of("Shellfish"),
                List.of("Arthritis"),
                List.of("Naproxen")
        );
        Patient updatedPatient = buildPatient(
                "1",
                "James",
                "Brown",
                LocalDate.of(1972, 11, 3),
                "M",
                BloodGroup.AB_POSITIVE,
                "+353858880000",
                "james.brown@example.com",
                "19 Oak Avenue, Limerick",
                "PPS000103A",
                List.of("Shellfish"),
                List.of("Arthritis", "Diabetes"),
                List.of("Naproxen")
        );

        when(patientRepository.findById("1")).thenReturn(Optional.of(existingPatient));
        when(patientRepository.save(any(Patient.class))).thenReturn(updatedPatient);

        Map<String, Object> updateRequest = Map.of(
                "phoneNumber", "0891234567",
                "currentMedicalIssues", List.of("Arthritis", "Diabetes")
        );

        mockMvc.perform(patchJson("/api/patients/1", updateRequest))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(200))
                .andExpect(jsonPath("$.message").value("Patient updated successfully"))
                .andExpect(jsonPath("$.data.patientId").value("1"))
                .andExpect(jsonPath("$.data.firstName").value("James"))
                .andExpect(jsonPath("$.data.phoneNumber").value("+353858880000"))
                .andExpect(jsonPath("$.data.currentMedicalIssues.length()").value(2));
    }

    @Test
    @DisplayName("get patient by id returns not found when the patient does not exist")
    void getPatientByIdReturnsNotFoundWhenMissing() throws Exception {
        when(patientRepository.findById("999")).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/patients/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Patient not found"))
                .andExpect(jsonPath("$.path").value("/api/patients/999"));
    }

    @Test
    @DisplayName("create patient rejects future date of birth")
    void createPatientRejectsFutureDateOfBirth() throws Exception {
        Map<String, Object> request = validCreateRequest();
        request = new java.util.LinkedHashMap<>(request);
        request.put("dateOfBirth", "2035-01-01");

        mockMvc.perform(postJson("/api/patients", request))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Date of birth must be today or a valid past date"))
                .andExpect(jsonPath("$.path").value("/api/patients"));
    }

    @Test
    @DisplayName("create patient rejects phone number shorter than 10 digits")
    void createPatientRejectsShortPhoneNumber() throws Exception {
        Map<String, Object> request = validCreateRequest();
        request = new java.util.LinkedHashMap<>(request);
        request.put("phoneNumber", "089282");

        mockMvc.perform(postJson("/api/patients", request))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Phone number must contain exactly 10 digits"))
                .andExpect(jsonPath("$.path").value("/api/patients"));
    }

    @Test
    @DisplayName("create patient rejects phone number longer than 10 digits")
    void createPatientRejectsLongPhoneNumber() throws Exception {
        Map<String, Object> request = validCreateRequest();
        request = new java.util.LinkedHashMap<>(request);
        request.put("phoneNumber", "089987654321");

        mockMvc.perform(postJson("/api/patients", request))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Phone number must contain exactly 10 digits"))
                .andExpect(jsonPath("$.path").value("/api/patients"));
    }

    @Test
    @DisplayName("create patient rejects phone number containing letters")
    void createPatientRejectsAlphabeticPhoneNumber() throws Exception {
        Map<String, Object> request = validCreateRequest();
        request = new java.util.LinkedHashMap<>(request);
        request.put("phoneNumber", "08712AB67");

        mockMvc.perform(postJson("/api/patients", request))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Phone number must contain exactly 10 digits"))
                .andExpect(jsonPath("$.path").value("/api/patients"));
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

    private Map<String, Object> validCreateRequest() {
        return new java.util.LinkedHashMap<>(Map.ofEntries(
                Map.entry("firstName", "John"),
                Map.entry("lastName", "Doe"),
                Map.entry("dateOfBirth", "1980-05-15"),
                Map.entry("gender", "M"),
                Map.entry("bloodGroup", "O_POSITIVE"),
                Map.entry("phoneNumber", "0871234567"),
                Map.entry("email", "john.doe@example.com"),
                Map.entry("address", "12 Main Street, Dublin"),
                Map.entry("ppsNumber", "1234567AA"),
                Map.entry("allergies", List.of("Penicillin")),
                Map.entry("currentMedicalIssues", List.of("Hypertension")),
                Map.entry("activeMedications", List.of("Amlodipine"))
        ));
    }

    private LocalValidatorFactoryBean validator() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        return validator;
    }

    private Patient buildPatient(
            String patientId,
            String firstName,
            String lastName,
            LocalDate dateOfBirth,
            String gender,
            BloodGroup bloodGroup,
            String phoneNumber,
            String email,
            String address,
            String ppsNumber,
            List<String> allergies,
            List<String> currentMedicalIssues,
            List<String> activeMedications
    ) {
        return new Patient(
                patientId,
                firstName,
                lastName,
                dateOfBirth,
                gender,
                bloodGroup,
                phoneNumber,
                email,
                address,
                ppsNumber,
                allergies,
                currentMedicalIssues,
                activeMedications
        );
    }
}
