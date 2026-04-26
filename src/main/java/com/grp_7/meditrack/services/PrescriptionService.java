package com.grp_7.meditrack.services;

import com.grp_7.meditrack.dto.CreatePrescriptionRequest;
import com.grp_7.meditrack.dto.Prescription;
import com.grp_7.meditrack.dto.PrescriptionStatus;
import com.grp_7.meditrack.dto.UpdatePrescriptionRequest;
import com.grp_7.meditrack.dto.Visit;
import com.grp_7.meditrack.entities.PrescriptionEntity;
import com.grp_7.meditrack.repositories.PrescriptionRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final AuditService auditService;

    public PrescriptionService(PrescriptionRepository prescriptionRepository, AuditService auditService) {
        this.prescriptionRepository = prescriptionRepository;
        this.auditService = auditService;
    }

    public List<Prescription> getPrescriptionsForPatient(String patientId) {
        return prescriptionRepository.findByPatientIdOrderByPrescribedAtAscPrescriptionIdAsc(patientId).stream()
                .map(this::toDto)
                .toList();
    }

    public Optional<Prescription> getPrescription(Long prescriptionId) {
        return prescriptionRepository.findById(prescriptionId)
                .map(this::toDto);
    }

    @Transactional
    public Prescription createPrescription(
            Visit visit,
            CreatePrescriptionRequest request,
            String instructions,
            String auditAction
    ) {
        PrescriptionEntity entity = new PrescriptionEntity();
        entity.setVisitId(visit.getVisitId());
        entity.setPatientId(visit.getPatientId());
        entity.setDoctorId(visit.getDoctorId());
        entity.setDrugName(request.getDrugName());
        entity.setDosage(request.getDosage());
        entity.setFrequency(request.getFrequency());
        entity.setDurationDays(request.getDurationDays());
        entity.setInstructions(instructions);
        entity.setStatus(PrescriptionStatus.ACTIVE);

        Prescription prescription = toDto(prescriptionRepository.save(entity));
        auditService.recordPrescriptionAudit(String.valueOf(prescription.getPrescriptionId()), auditAction);
        return prescription;
    }

    @Transactional
    public Optional<Prescription> updatePrescription(Long prescriptionId, UpdatePrescriptionRequest request, String auditAction) {
        return prescriptionRepository.findById(prescriptionId)
                .map(entity -> {
                    if (request.getDosage() != null) {
                        entity.setDosage(request.getDosage());
                    }
                    if (request.getFrequency() != null) {
                        entity.setFrequency(request.getFrequency());
                    }
                    if (request.getDurationDays() != null) {
                        entity.setDurationDays(request.getDurationDays());
                    }
                    if (request.getInstructions() != null) {
                        entity.setInstructions(request.getInstructions());
                    }
                    if (request.getStatus() != null) {
                        entity.setStatus(request.getStatus());
                    }

                    Prescription prescription = toDto(prescriptionRepository.save(entity));
                    auditService.recordPrescriptionAudit(String.valueOf(prescriptionId), auditAction);
                    return prescription;
                });
    }

    @Transactional
    public Optional<Prescription> discontinuePrescription(Long prescriptionId, String reason, String auditAction) {
        return prescriptionRepository.findById(prescriptionId)
                .map(entity -> {
                    entity.setStatus(PrescriptionStatus.DISCONTINUED);
                    entity.setDiscontinuedAt(java.time.LocalDateTime.now());
                    entity.setDiscontinueReason(reason == null ? null : reason.trim());
                    Prescription prescription = toDto(prescriptionRepository.save(entity));
                    auditService.recordPrescriptionAudit(String.valueOf(prescriptionId), auditAction);
                    return prescription;
                });
    }

    private Prescription toDto(PrescriptionEntity entity) {
        return new Prescription(
                entity.getPrescriptionId(),
                entity.getVisitId(),
                entity.getPatientId(),
                entity.getDoctorId(),
                entity.getDrugName(),
                entity.getDosage(),
                entity.getFrequency(),
                entity.getDurationDays(),
                entity.getInstructions(),
                entity.getStatus(),
                entity.getPrescribedAt(),
                entity.getUpdatedAt(),
                entity.getDiscontinuedAt(),
                entity.getDiscontinueReason()
        );
    }
}
