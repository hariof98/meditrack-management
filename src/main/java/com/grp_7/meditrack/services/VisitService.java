package com.grp_7.meditrack.services;

import com.grp_7.meditrack.dto.RescheduleVisitRequest;
import com.grp_7.meditrack.dto.ScheduleVisitRequest;
import com.grp_7.meditrack.dto.UpdateVisitRequest;
import com.grp_7.meditrack.dto.Visit;
import com.grp_7.meditrack.dto.VisitStatus;
import com.grp_7.meditrack.entities.User;
import com.grp_7.meditrack.entities.VisitEntity;
import com.grp_7.meditrack.repositories.PatientRepository;
import com.grp_7.meditrack.repositories.UserRepository;
import com.grp_7.meditrack.repositories.VisitRepository;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Random;

@Service
public class VisitService {

    private final VisitRepository visitRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final Random random = new Random();

    public VisitService(
            VisitRepository visitRepository,
            PatientRepository patientRepository,
            UserRepository userRepository,
            AuditService auditService
    ) {
        this.visitRepository = visitRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    public boolean patientExists(String patientId) {
        return patientId != null && patientRepository.existsById(patientId);
    }

    public boolean doctorExists(String doctorId) {
        if (doctorId == null || doctorId.isBlank()) {
            return false;
        }

        return userRepository.findByUserId(doctorId)
                .map(User::getRoles)
                .stream()
                .flatMap(List::stream)
                .anyMatch("DOCTOR"::equalsIgnoreCase);
    }

    @Transactional
    public Visit scheduleVisit(String patientId, ScheduleVisitRequest request) {
        VisitEntity visitEntity = new VisitEntity();
        visitEntity.setVisitId(generateVisitId());
        visitEntity.setPatientId(patientId);
        visitEntity.setDoctorId(request.getDoctorId());
        visitEntity.setVisitDateTime(request.getVisitDateTime());
        visitEntity.setReasonForVisit(request.getReasonForVisit());
        visitEntity.setNotes(request.getNotes());
        visitEntity.setStatus(VisitStatus.SCHEDULED);
        visitEntity.setCreatedBy(request.getCreatedBy());
        Visit savedVisit = toDto(visitRepository.save(visitEntity));
        auditService.recordVisitAudit(patientId, savedVisit.getVisitId(), "CREATE VISIT RECORD");
        return savedVisit;
    }

    public List<Visit> getPatientVisits(String patientId) {
        return visitRepository.findByPatientIdOrderByVisitDateTimeAscVisitIdAsc(patientId).stream()
                .map(this::toDto)
                .toList();
    }

    public List<Visit> getPatientVisitsForRequester(String patientId, String username) {
        if (username == null || username.isBlank()) {
            return getPatientVisits(patientId);
        }

        return userRepository.findById(username)
                .filter(this::isDoctor)
                .map(User::getUserId)
                .map(doctorId -> visitRepository.findByPatientIdAndDoctorIdOrderByVisitDateTimeAscVisitIdAsc(patientId, doctorId))
                .map(visits -> visits.stream().map(this::toDto).toList())
                .orElseGet(() -> getPatientVisits(patientId));
    }

    public Optional<List<Visit>> getAuthenticatedDoctorVisits(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }

        return userRepository.findById(username)
                .filter(this::isDoctor)
                .map(User::getUserId)
                .map(visitRepository::findByDoctorIdOrderByVisitDateTimeAscVisitIdAsc)
                .map(visits -> visits.stream()
                        .map(this::toDto)
                        .toList());
    }

    public Optional<Visit> getVisit(String visitId) {
        return visitRepository.findById(visitId)
                .map(this::toDto);
    }

    public Optional<Visit> getVisitForRequester(String visitId, String username) {
        Optional<Visit> visit = getVisit(visitId);
        if (visit.isEmpty()) {
            return Optional.empty();
        }

        Optional<String> doctorId = resolveDoctorIdFromUsername(username);
        if (doctorId.isPresent() && !doctorId.get().equalsIgnoreCase(visit.get().getDoctorId())) {
            return Optional.empty();
        }

        return visit;
    }

    @Transactional
    public Optional<Visit> completeVisitForRequester(String visitId, String username) {
        Optional<String> doctorId = resolveDoctorIdFromUsername(username);
        if (doctorId.isEmpty()) {
            return Optional.empty();
        }

        Optional<VisitEntity> visitOptional = visitRepository.findById(visitId);
        if (visitOptional.isEmpty()) {
            return Optional.empty();
        }

        VisitEntity visit = visitOptional.get();
        if (!doctorId.get().equalsIgnoreCase(visit.getDoctorId())) {
            return Optional.empty();
        }

        requireActionableStatus(visit.getStatus(), "completed");
        visit.setStatus(VisitStatus.COMPLETED);

        Visit savedVisit = toDto(visitRepository.save(visit));
        auditService.recordVisitAudit(savedVisit.getPatientId(), savedVisit.getVisitId(), "COMPLETE VISIT RECORD");
        return Optional.of(savedVisit);
    }

    @Transactional
    public Optional<Visit> updateVisit(String visitId, UpdateVisitRequest request) {
        Optional<VisitEntity> visitOptional = visitRepository.findById(visitId);
        if (visitOptional.isEmpty()) {
            return Optional.empty();
        }

        VisitEntity visit = visitOptional.get();
        if (request.getPatientId() != null) {
            visit.setPatientId(request.getPatientId());
        }
        if (request.getDoctorId() != null) {
            visit.setDoctorId(request.getDoctorId());
        }
        if (request.getVisitDateTime() != null) {
            visit.setVisitDateTime(request.getVisitDateTime());
        }
        if (request.getReasonForVisit() != null) {
            visit.setReasonForVisit(request.getReasonForVisit());
        }
        if (request.getNotes() != null) {
            visit.setNotes(request.getNotes());
        }
        if (request.getStatus() != null) {
            visit.setStatus(request.getStatus());
        }

        Visit savedVisit = toDto(visitRepository.save(visit));
        auditService.recordVisitAudit(savedVisit.getPatientId(), savedVisit.getVisitId(), "UPDATE VISIT RECORD");
        return Optional.of(savedVisit);
    }

    @Transactional
    public Optional<Visit> cancelVisit(String visitId) {
        Optional<VisitEntity> visitOptional = visitRepository.findById(visitId);
        if (visitOptional.isEmpty()) {
            return Optional.empty();
        }

        VisitEntity visit = visitOptional.get();
        requireActionableStatus(visit.getStatus(), "cancelled");
        visit.setStatus(VisitStatus.CANCELLED);
        Visit savedVisit = toDto(visitRepository.save(visit));
        auditService.recordVisitAudit(savedVisit.getPatientId(), savedVisit.getVisitId(), "CANCEL VISIT RECORD");
        return Optional.of(savedVisit);
    }

    @Transactional
    public Optional<Visit> rescheduleVisit(String visitId, RescheduleVisitRequest request) {
        Optional<VisitEntity> visitOptional = visitRepository.findById(visitId);
        if (visitOptional.isEmpty()) {
            return Optional.empty();
        }

        VisitEntity visit = visitOptional.get();
        requireActionableStatus(visit.getStatus(), "rescheduled");
        if (request.getVisitDateTime() != null) {
            visit.setVisitDateTime(request.getVisitDateTime());
        }
        if (request.getNotes() != null) {
            visit.setNotes(request.getNotes());
        }
        visit.setStatus(VisitStatus.RESCHEDULED);
        Visit savedVisit = toDto(visitRepository.save(visit));
        auditService.recordVisitAudit(savedVisit.getPatientId(), savedVisit.getVisitId(), "RESCHEDULE VISIT RECORD");
        return Optional.of(savedVisit);
    }

    private Visit toDto(VisitEntity visitEntity) {
        return new Visit(
                visitEntity.getVisitId(),
                visitEntity.getPatientId(),
                visitEntity.getDoctorId(),
                visitEntity.getVisitDateTime(),
                visitEntity.getReasonForVisit(),
                visitEntity.getNotes(),
                visitEntity.getStatus(),
                visitEntity.getCreatedAt(),
                visitEntity.getUpdatedAt(),
                visitEntity.getCreatedBy()
        );
    }

    private boolean isDoctor(User user) {
        return user.getRoles() != null && user.getRoles().stream()
                .anyMatch("DOCTOR"::equalsIgnoreCase);
    }

    private Optional<String> resolveDoctorIdFromUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }

        return userRepository.findById(username)
                .filter(this::isDoctor)
                .map(User::getUserId);
    }

    private void requireActionableStatus(VisitStatus status, String action) {
        if (status != VisitStatus.SCHEDULED && status != VisitStatus.RESCHEDULED) {
            throw new IllegalArgumentException("Only scheduled or rescheduled visits can be " + action + ".");
        }
    }

    private String generateVisitId() {
        while (true) {
            String visitId = "V" + String.format("%06d", random.nextInt(100000, 1000000));
            if (!visitRepository.existsById(visitId)) {
                return visitId;
            }
        }
    }
}
