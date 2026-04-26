package com.grp_7.meditrack.repositories;

import com.grp_7.meditrack.entities.PrescriptionAudit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PrescriptionAuditRepository extends JpaRepository<PrescriptionAudit, String> {
    List<PrescriptionAudit> findByUserId(String userId);
    List<PrescriptionAudit> findByPrescriptionId(String prescriptionId);
}
