package com.grp_7.meditrack.configuration;

import com.grp_7.meditrack.dto.Prescription;
import com.grp_7.meditrack.entities.PrescriptionEntity;
import com.grp_7.meditrack.mock.MockClinicalDataStore;
import com.grp_7.meditrack.repositories.PrescriptionRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(4)
public class PrescriptionDataSeeder implements ApplicationRunner {

    private final PrescriptionRepository prescriptionRepository;
    private final MockClinicalDataStore mockClinicalDataStore;

    public PrescriptionDataSeeder(
            PrescriptionRepository prescriptionRepository,
            MockClinicalDataStore mockClinicalDataStore
    ) {
        this.prescriptionRepository = prescriptionRepository;
        this.mockClinicalDataStore = mockClinicalDataStore;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (prescriptionRepository.count() > 0) {
            return;
        }

        mockClinicalDataStore.getPrescriptions().values().stream()
                .map(this::toEntity)
                .forEach(prescriptionRepository::save);
    }

    private PrescriptionEntity toEntity(Prescription prescription) {
        PrescriptionEntity entity = new PrescriptionEntity();
        entity.setVisitId(prescription.getVisitId());
        entity.setPatientId(prescription.getPatientId());
        entity.setDoctorId(prescription.getDoctorId());
        entity.setDrugName(prescription.getDrugName());
        entity.setDosage(prescription.getDosage());
        entity.setFrequency(prescription.getFrequency());
        entity.setDurationDays(prescription.getDurationDays());
        entity.setInstructions(prescription.getInstructions());
        entity.setStatus(prescription.getStatus());
        entity.setPrescribedAt(prescription.getPrescribedAt());
        entity.setUpdatedAt(prescription.getUpdatedAt());
        entity.setDiscontinuedAt(prescription.getDiscontinuedAt());
        entity.setDiscontinueReason(prescription.getDiscontinueReason());
        return entity;
    }
}
