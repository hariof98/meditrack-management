package com.grp_7.meditrack.services;

import com.grp_7.meditrack.dto.AuditInfo;
import com.grp_7.meditrack.dto.UserDTO;
import com.grp_7.meditrack.entities.PatientAudit;
import com.grp_7.meditrack.entities.PrescriptionAudit;
import com.grp_7.meditrack.entities.UserAudit;
import com.grp_7.meditrack.repositories.PatientAuditRepository;
import com.grp_7.meditrack.repositories.PrescriptionAuditRepository;
import com.grp_7.meditrack.repositories.UserAuditRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

@Service
public class AuditService {
    private static final Comparator<AuditInfo> AUDIT_INFO_ORDER =
            Comparator.comparing(AuditInfo::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                    .thenComparing(AuditInfo::getAuditId, Comparator.nullsLast(Comparator.reverseOrder()));

    private final PatientAuditRepository patientAuditRepository;
    private final PrescriptionAuditRepository prescriptionAuditRepository;
    private final UserAuditRepository userAuditRepository;
    private final UserService userService;

    public AuditService(
            PatientAuditRepository patientAuditRepository,
            PrescriptionAuditRepository prescriptionAuditRepository,
            UserAuditRepository userAuditRepository,
            UserService userService
    ) {
        this.patientAuditRepository = patientAuditRepository;
        this.prescriptionAuditRepository = prescriptionAuditRepository;
        this.userAuditRepository = userAuditRepository;
        this.userService = userService;
    }

    public List<AuditInfo> getAuditInfo(String auditType, String id) {
        if (auditType.equalsIgnoreCase("patient")) {
            List<PatientAudit> patientAuditRecords = id != null && !id.isBlank()
                    ? patientAuditRepository.findByPatientId(id)
                    : patientAuditRepository.findAll();
            return patientAuditRecords.stream()
                    .map(this::convertToPatientDto)
                    .sorted(AUDIT_INFO_ORDER)
                    .toList();
        }
        if (auditType.equalsIgnoreCase("prescription")) {
            List<PrescriptionAudit> prescriptionAuditRecords = id != null && !id.isBlank()
                    ? prescriptionAuditRepository.findByPrescriptionId(id)
                    : prescriptionAuditRepository.findAll();
            return prescriptionAuditRecords.stream()
                    .map(this::convertToPrescriptionDto)
                    .sorted(AUDIT_INFO_ORDER)
                    .toList();
        }
        if (auditType.equalsIgnoreCase("user")) {
            List<UserAudit> userAuditRecords = id != null && !id.isBlank()
                    ? userAuditRepository.findByUserId(id)
                    : userAuditRepository.findAll();
            return userAuditRecords.stream()
                    .map(this::convertToUserDto)
                    .sorted(AUDIT_INFO_ORDER)
                    .toList();
        }
        return List.of();
    }

    public AuditInfo convertToPatientDto(PatientAudit patientAudit) {
        return new AuditInfo(
                patientAudit.getAuditId(),
                patientAudit.getPatientId(),
                null,
                patientAudit.getUserId(),
                patientAudit.getUserType(),
                patientAudit.getAction(),
                patientAudit.getUpdatedAt()
        );
    }

    public AuditInfo convertToPrescriptionDto(PrescriptionAudit prescriptionAudit) {
        return new AuditInfo(
                prescriptionAudit.getAuditId(),
                null,
                prescriptionAudit.getPrescriptionId(),
                prescriptionAudit.getUserId(),
                prescriptionAudit.getUserType(),
                prescriptionAudit.getAction(),
                prescriptionAudit.getUpdatedAt()
        );
    }

    public AuditInfo convertToUserDto(UserAudit userAudit) {
        return new AuditInfo(
                userAudit.getAuditId(),
                null,
                null,
                userAudit.getUserId(),
                userAudit.getUserType(),
                userAudit.getAction(),
                userAudit.getUpdatedAt()
        );
    }

    public PatientAudit convertToPatientEntity(AuditInfo patientAuditDTO) {
        return new PatientAudit(
                patientAuditDTO.getAuditId(),
                patientAuditDTO.getPatientId(),
                patientAuditDTO.getUserId(),
                patientAuditDTO.getUserType(),
                patientAuditDTO.getAction(),
                patientAuditDTO.getUpdatedAt()
        );
    }

    public PrescriptionAudit convertToPrescriptionEntity(AuditInfo prescriptionAuditDTO) {
        return new PrescriptionAudit(
                prescriptionAuditDTO.getAuditId(),
                prescriptionAuditDTO.getPrescriptionId(),
                prescriptionAuditDTO.getUserId(),
                prescriptionAuditDTO.getUserType(),
                prescriptionAuditDTO.getAction(),
                prescriptionAuditDTO.getUpdatedAt()
        );
    }

    public void recordPatientAudit(String patientId, String action) {
        AuditActor actor = resolveCurrentActor();
        patientAuditRepository.save(new PatientAudit(
                generateAuditId(),
                patientId,
                actor.userId(),
                actor.userType(),
                action,
                LocalDateTime.now()
        ));
    }

    public void recordVisitAudit(String patientId, String visitId, String action) {
        recordPatientAudit(patientId, action + " [" + visitId + "]");
    }

    public void recordPrescriptionAudit(String prescriptionId, String action) {
        AuditActor actor = resolveCurrentActor();
        prescriptionAuditRepository.save(new PrescriptionAudit(
                generateAuditId(),
                prescriptionId,
                actor.userId(),
                actor.userType(),
                action,
                LocalDateTime.now()
        ));
    }

    public void recordUserAudit(String action) {
        AuditActor actor = resolveCurrentActor();
        userAuditRepository.save(new UserAudit(
                generateAuditId(),
                actor.userId(),
                actor.userType(),
                action,
                LocalDateTime.now()
        ));
    }

    public void recordExplicitUserAudit(String userId, String userType, String action) {
        userAuditRepository.save(new UserAudit(
                generateAuditId(),
                userId,
                userType,
                action,
                LocalDateTime.now()
        ));
    }

    private AuditActor resolveCurrentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getName())) {
            return new AuditActor("SYSTEM", "SYSTEM");
        }

        try {
            UserDTO user = userService.getUserInfo(authentication.getName());
            String userType = user.getRoles() != null && !user.getRoles().isEmpty()
                    ? user.getRoles().get(0)
                    : extractUserType(authentication);
            return new AuditActor(user.getUserId(), userType);
        } catch (RuntimeException exception) {
            return new AuditActor(authentication.getName(), extractUserType(authentication));
        }
    }

    private String extractUserType(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority != null && !authority.isBlank())
                .map(authority -> authority.startsWith("ROLE_") ? authority.substring(5) : authority)
                .findFirst()
                .orElse("UNKNOWN");
    }

    private String generateAuditId() {
        Random random = new Random();
        int number = random.nextInt(100000, 999999);
        return "A" + String.format("%06d", number);
    }

    private record AuditActor(String userId, String userType) {
    }
}
