package com.grp_7.meditrack.repositories;

import com.grp_7.meditrack.entities.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;

@Repository
public interface PatientRepository extends JpaRepository<Patient, String> {

    boolean existsByPpsNumber(String ppsNumber);

    boolean existsByFirstNameIgnoreCaseAndLastNameIgnoreCaseAndDateOfBirth(
            String firstName,
            String lastName,
            LocalDate dateOfBirth
    );
}
