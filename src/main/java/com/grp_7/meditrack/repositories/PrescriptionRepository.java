package com.grp_7.meditrack.repositories;

import com.grp_7.meditrack.entities.PrescriptionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PrescriptionRepository extends JpaRepository<PrescriptionEntity, Long> {

    List<PrescriptionEntity> findByPatientIdOrderByPrescribedAtAscPrescriptionIdAsc(String patientId);
}
