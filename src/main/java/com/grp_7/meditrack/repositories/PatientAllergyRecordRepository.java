package com.grp_7.meditrack.repositories;

import com.grp_7.meditrack.entities.PatientAllergyRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PatientAllergyRecordRepository extends JpaRepository<PatientAllergyRecord, Long> {

    List<PatientAllergyRecord> findByPatientIdOrderByRecordedAtDesc(String patientId);

    Optional<PatientAllergyRecord> findByIdAndPatientId(Long id, String patientId);
}
