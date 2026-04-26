package com.grp_7.meditrack.services;

import com.grp_7.meditrack.dto.CreatePatientRequest;
import com.grp_7.meditrack.dto.CreatePatientResponse;
import com.grp_7.meditrack.dto.PatientResponse;
import com.grp_7.meditrack.dto.UpdatePatientRequest;
import com.grp_7.meditrack.entities.Patient;
import com.grp_7.meditrack.exceptions.DuplicatePatientException;
import com.grp_7.meditrack.repositories.PatientAllergyRecordRepository;
import com.grp_7.meditrack.repositories.PatientRepository;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final AuditService auditService;
    private final PatientAllergyRecordRepository patientAllergyRecordRepository;

    public PatientService(PatientRepository patientRepository, AuditService auditService) {
        this(patientRepository, auditService, null);
    }

    @Autowired
    public PatientService(
            PatientRepository patientRepository,
            AuditService auditService,
            PatientAllergyRecordRepository patientAllergyRecordRepository
    ) {
        this.patientRepository = patientRepository;
        this.auditService = auditService;
        this.patientAllergyRecordRepository = patientAllergyRecordRepository;
    }

    @Transactional
    public CreatePatientResponse createPatient(CreatePatientRequest request) {
        assertNoDuplicatePatient(request);
        Patient patient = convertToEntity(request);
        Patient savedPatient = patientRepository.save(patient);
        auditService.recordPatientAudit(savedPatient.getPatientId(), "CREATE PATIENT RECORD");
        return new CreatePatientResponse(
                savedPatient.getPatientId(),
                savedPatient.getFirstName(),
                savedPatient.getLastName(),
                savedPatient.getDateOfBirth()
        );
    }

    public List<PatientResponse> getPatients() {
        return patientRepository.findAll().stream()
                .sorted(Comparator.comparing(Patient::getPatientId))
                .map(this::convertToDto)
                .toList();
    }

    public Optional<PatientResponse> getPatient(String patientId) {
        return patientRepository.findById(patientId)
                .map(this::convertToDto);
    }

    @Transactional
    public Optional<PatientResponse> updatePatient(String patientId, UpdatePatientRequest request) {
        Optional<Patient> patientOptional = patientRepository.findById(patientId);
        if (patientOptional.isEmpty()) {
            return Optional.empty();
        }

        Patient patient = patientOptional.get();
        if (request.getFirstName() != null) {
            patient.setFirstName(request.getFirstName());
        }
        if (request.getLastName() != null) {
            patient.setLastName(request.getLastName());
        }
        if (request.getDateOfBirth() != null) {
            patient.setDateOfBirth(request.getDateOfBirth());
        }
        if (request.getGender() != null) {
            patient.setGender(normalizeText(request.getGender()));
        }
        if (request.getBloodGroup() != null) {
            patient.setBloodGroup(request.getBloodGroup());
        }
        if (request.getPhoneNumber() != null) {
            patient.setPhoneNumber(normalizeText(request.getPhoneNumber()));
        }
        if (request.getEmail() != null) {
            patient.setEmail(normalizeEmail(request.getEmail()));
        }
        if (request.getAddress() != null) {
            patient.setAddress(normalizeText(request.getAddress()));
        }
        if (request.getPpsNumber() != null) {
            patient.setPpsNumber(normalizeUpperText(request.getPpsNumber()));
        }
        if (request.getAllergies() != null) {
            patient.setAllergies(normalizeList(request.getAllergies()));
        }
        if (request.getCurrentMedicalIssues() != null) {
            patient.setCurrentMedicalIssues(normalizeList(request.getCurrentMedicalIssues()));
        }
        if (request.getActiveMedications() != null) {
            patient.setActiveMedications(normalizeList(request.getActiveMedications()));
        }

        Patient savedPatient = patientRepository.save(patient);
        auditService.recordPatientAudit(savedPatient.getPatientId(), "UPDATE PATIENT RECORD");
        return Optional.of(convertToDto(savedPatient));
    }

    private PatientResponse convertToDto(Patient patient) {
        return new PatientResponse(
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
                mergeLegacyAndStructuredAllergies(patient),
                normalizeList(patient.getCurrentMedicalIssues()),
                normalizeList(patient.getActiveMedications())
        );
    }

    private List<String> mergeLegacyAndStructuredAllergies(Patient patient) {
        LinkedHashSet<String> merged = new LinkedHashSet<>(normalizeList(patient.getAllergies()));

        if (patientAllergyRecordRepository != null) {
            patientAllergyRecordRepository.findByPatientIdOrderByRecordedAtDesc(patient.getPatientId()).stream()
                    .map(record -> normalizeText(record.getSubstance()))
                    .filter(Objects::nonNull)
                    .forEach(merged::add);
        }

        return new ArrayList<>(merged);
    }

    private void assertNoDuplicatePatient(CreatePatientRequest request) {
        String pps = normalizeUpperText(request.getPpsNumber());
        if (pps != null && patientRepository.existsByPpsNumber(pps)) {
            throw new DuplicatePatientException("A patient with this PPS number already exists.");
        }

        String firstName = normalizeText(request.getFirstName());
        String lastName = normalizeText(request.getLastName());
        if (firstName != null
                && lastName != null
                && request.getDateOfBirth() != null
                && patientRepository.existsByFirstNameIgnoreCaseAndLastNameIgnoreCaseAndDateOfBirth(
                        firstName,
                        lastName,
                        request.getDateOfBirth()
                )) {
            throw new DuplicatePatientException(
                    "A patient with the same name and date of birth already exists."
            );
        }
    }

    private Patient convertToEntity(CreatePatientRequest request) {
        return new Patient(
                getRandomNumberString("PATIENT"),
                request.getFirstName(),
                request.getLastName(),
                request.getDateOfBirth(),
                normalizeText(request.getGender()),
                request.getBloodGroup(),
                normalizeText(request.getPhoneNumber()),
                normalizeEmail(request.getEmail()),
                normalizeText(request.getAddress()),
                normalizeUpperText(request.getPpsNumber()),
                normalizeList(request.getAllergies()),
                normalizeList(request.getCurrentMedicalIssues()),
                normalizeList(request.getActiveMedications())
        );
    }

    private List<String> normalizeList(List<String> values) {
        if (values == null) {
            return List.of();
        }

        return new ArrayList<>(values.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .toList());
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalizeUpperText(String value) {
        String normalized = normalizeText(value);
        return normalized == null ? null : normalized.toUpperCase();
    }

    private String normalizeEmail(String value) {
        String normalized = normalizeText(value);
        return normalized == null ? null : normalized.toLowerCase();
    }
    private  String getRandomNumberString(String role) {
        // It will generate 6 digit random Number.
        // from 0 to 999999
        Random rnd = new Random();
        int number = rnd.nextInt(100000, 999999);

        // this will convert any number sequence into 6 character.
        return "P" + String.format("%06d", number);
    }
}
