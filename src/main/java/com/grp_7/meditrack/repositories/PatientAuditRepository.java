package com.grp_7.meditrack.repositories;

import com.grp_7.meditrack.entities.PatientAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PatientAuditRepository extends JpaRepository<PatientAudit, String> {
    List<PatientAudit> findByUserId(String userId);
    List<PatientAudit> findByPatientId(String patientId);
}
