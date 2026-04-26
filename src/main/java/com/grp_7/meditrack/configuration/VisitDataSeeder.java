package com.grp_7.meditrack.configuration;

import com.grp_7.meditrack.entities.VisitEntity;
import com.grp_7.meditrack.mock.MockClinicalDataStore;
import com.grp_7.meditrack.repositories.VisitRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(3)
public class VisitDataSeeder implements ApplicationRunner {

    private final VisitRepository visitRepository;
    private final MockClinicalDataStore mockClinicalDataStore;

    public VisitDataSeeder(
            VisitRepository visitRepository,
            MockClinicalDataStore mockClinicalDataStore
    ) {
        this.visitRepository = visitRepository;
        this.mockClinicalDataStore = mockClinicalDataStore;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (visitRepository.count() > 0) {
            return;
        }

        mockClinicalDataStore.getVisits().values().stream()
                .map(visit -> new VisitEntity(
                        visit.getVisitId(),
                        visit.getPatientId(),
                        visit.getDoctorId(),
                        visit.getVisitDateTime(),
                        visit.getReasonForVisit(),
                        visit.getNotes(),
                        visit.getStatus(),
                        visit.getCreatedAt(),
                        visit.getUpdatedAt(),
                        visit.getCreatedBy()
                ))
                .forEach(visitRepository::save);
    }
}
