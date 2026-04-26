package com.grp_7.meditrack.repositories;

import com.grp_7.meditrack.entities.VisitEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface VisitRepository extends JpaRepository<VisitEntity, String> {

    List<VisitEntity> findByPatientIdOrderByVisitDateTimeAscVisitIdAsc(String patientId);

    List<VisitEntity> findByPatientIdAndDoctorIdOrderByVisitDateTimeAscVisitIdAsc(String patientId, String doctorId);

    List<VisitEntity> findByDoctorIdOrderByVisitDateTimeAscVisitIdAsc(String doctorId);
}
