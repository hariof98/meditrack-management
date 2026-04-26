package com.grp_7.meditrack.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grp_7.meditrack.dto.PatientAllergyRequest;
import com.grp_7.meditrack.dto.PatientAllergyResponse;
import com.grp_7.meditrack.exceptions.ApiExceptionHandler;
import com.grp_7.meditrack.services.PatientAllergyService;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PatientAllergyControllerTest {

    @Mock
    private PatientAllergyService patientAllergyService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        PatientAllergyController controller = new PatientAllergyController(patientAllergyService);

        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator)
                .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    @DisplayName("get patient allergies returns list when patient exists")
    void getPatientAllergiesReturnsList() throws Exception {
        when(patientAllergyService.getPatientAllergies("P000001")).thenReturn(Optional.of(List.of(
                buildAllergy(1L, "P000001", "Aspirin")
        )));

        mockMvc.perform(get("/api/patients/P000001/allergies"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("Patient allergies fetched successfully"))
                .andExpect(jsonPath("$.data[0].substance").value("Aspirin"));
    }

    @Test
    @DisplayName("add patient allergy accepts structured payload")
    void addPatientAllergyCreatesRecord() throws Exception {
        PatientAllergyRequest request = new PatientAllergyRequest();
        request.setSubstance("Aspirin");
        request.setReaction("Rash");
        request.setSeverity("moderate");
        request.setNotes("Observed during prior treatment");
        request.setRecordedByName("Doctor One");
        request.setRecordedByUsername("doctor1");

        when(patientAllergyService.addPatientAllergy("P000001", request)).thenReturn(Optional.of(
                buildAllergy(1L, "P000001", "Aspirin")
        ));

        mockMvc.perform(post("/api/patients/P000001/allergies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Patient allergy added successfully"))
                .andExpect(jsonPath("$.data.patientId").value("P000001"))
                .andExpect(jsonPath("$.data.substance").value("Aspirin"));
    }

    @Test
    @DisplayName("add patient allergy validates missing substance")
    void addPatientAllergyRejectsBlankSubstance() throws Exception {
        PatientAllergyRequest request = new PatientAllergyRequest();
        request.setSubstance(" ");

        mockMvc.perform(post("/api/patients/P000001/allergies")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Substance or drug name is required"));
    }

    @Test
    @DisplayName("delete patient allergy returns 200 when record exists")
    void deletePatientAllergyRemovesRecord() throws Exception {
        when(patientAllergyService.deletePatientAllergy("P000001", 1L)).thenReturn(true);

        mockMvc.perform(delete("/api/patients/P000001/allergies/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Patient allergy removed successfully"));
    }

    private PatientAllergyResponse buildAllergy(Long id, String patientId, String substance) {
        return new PatientAllergyResponse(
                id,
                patientId,
                substance,
                "Rash",
                "moderate",
                "Observed during prior treatment",
                LocalDateTime.of(2026, 3, 20, 10, 0),
                "Doctor One",
                "doctor1"
        );
    }
}
