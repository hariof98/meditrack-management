package com.grp_7.meditrack.configuration;

import com.grp_7.meditrack.entities.Patient;
import com.grp_7.meditrack.mock.MockClinicalDataStore;
import com.grp_7.meditrack.repositories.PatientRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class PatientDataSeeder implements ApplicationRunner {

    private final PatientRepository patientRepository;
    private final MockClinicalDataStore mockClinicalDataStore;

    public PatientDataSeeder(
            PatientRepository patientRepository,
            MockClinicalDataStore mockClinicalDataStore
    ) {
        this.patientRepository = patientRepository;
        this.mockClinicalDataStore = mockClinicalDataStore;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (patientRepository.count() > 0) {
            return;
        }

        mockClinicalDataStore.getPatients().values().stream()
                .map(patient -> new Patient(
                        patient.getPatientId(),
                        patient.getFirstName(),
                        patient.getLastName(),
                        patient.getDateOfBirth(),
                        patient.getGender(),
                        patient.getBloodGroup(),
                        patient.getPhoneNumber(),
                        patient.getEmail(),
                        patient.getAddress(),
                        patient.getPpsNumber(),
                        patient.getAllergies(),
                        patient.getCurrentMedicalIssues(),
                        patient.getActiveMedications()
                ))
                .forEach(patientRepository::save);
    }
}
