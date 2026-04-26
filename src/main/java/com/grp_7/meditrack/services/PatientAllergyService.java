package com.grp_7.meditrack.services;

import com.grp_7.meditrack.dto.PatientAllergyRequest;
import com.grp_7.meditrack.dto.PatientAllergyResponse;
import com.grp_7.meditrack.entities.PatientAllergyRecord;
import com.grp_7.meditrack.repositories.PatientAllergyRecordRepository;
import com.grp_7.meditrack.repositories.PatientRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class PatientAllergyService {

    private final PatientRepository patientRepository;
    private final PatientAllergyRecordRepository patientAllergyRecordRepository;
    private final AuditService auditService;

    public PatientAllergyService(
            PatientRepository patientRepository,
            PatientAllergyRecordRepository patientAllergyRecordRepository,
            AuditService auditService
    ) {
        this.patientRepository = patientRepository;
        this.patientAllergyRecordRepository = patientAllergyRecordRepository;
        this.auditService = auditService;
    }

    public Optional<List<PatientAllergyResponse>> getPatientAllergies(String patientId) {
        if (!patientRepository.existsById(patientId)) {
            return Optional.empty();
        }

        return Optional.of(patientAllergyRecordRepository.findByPatientIdOrderByRecordedAtDesc(patientId).stream()
                .map(this::convertToDto)
                .toList());
    }

    @Transactional
    public Optional<PatientAllergyResponse> addPatientAllergy(String patientId, PatientAllergyRequest request) {
        if (!patientRepository.existsById(patientId)) {
            return Optional.empty();
        }

        PatientAllergyRecord entity = new PatientAllergyRecord();
        entity.setPatientId(patientId);
        entity.setSubstance(normalizeRequiredText(request.getSubstance()));
        entity.setReaction(normalizeText(request.getReaction()));
        entity.setSeverity(normalizeText(request.getSeverity()));
        entity.setNotes(normalizeText(request.getNotes()));
        entity.setRecordedByName(normalizeText(request.getRecordedByName()));
        entity.setRecordedByUsername(normalizeText(request.getRecordedByUsername()));

        PatientAllergyRecord saved = patientAllergyRecordRepository.save(entity);
        auditService.recordPatientAudit(patientId, "ADD PATIENT ALLERGY");
        return Optional.of(convertToDto(saved));
    }

    @Transactional
    public boolean deletePatientAllergy(String patientId, Long allergyId) {
        PatientAllergyRecord entity = patientAllergyRecordRepository.findByIdAndPatientId(allergyId, patientId).orElse(null);
        if (entity == null) {
            return false;
        }

        patientAllergyRecordRepository.delete(entity);
        auditService.recordPatientAudit(patientId, "REMOVE PATIENT ALLERGY");
        return true;
    }

    private PatientAllergyResponse convertToDto(PatientAllergyRecord entity) {
        return new PatientAllergyResponse(
                entity.getId(),
                entity.getPatientId(),
                entity.getSubstance(),
                entity.getReaction(),
                entity.getSeverity(),
                entity.getNotes(),
                entity.getRecordedAt(),
                entity.getRecordedByName(),
                entity.getRecordedByUsername()
        );
    }

    private String normalizeRequiredText(String value) {
        String normalized = normalizeText(value);
        return normalized == null ? "" : normalized;
    }

    private String normalizeText(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
