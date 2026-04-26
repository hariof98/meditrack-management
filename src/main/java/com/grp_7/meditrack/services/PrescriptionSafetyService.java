package com.grp_7.meditrack.services;

import com.grp_7.meditrack.dto.Prescription;
import com.grp_7.meditrack.dto.PrescriptionStatus;
import com.grp_7.meditrack.entities.Patient;
import com.grp_7.meditrack.repositories.PatientAllergyRecordRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class PrescriptionSafetyService {

    private static final int MIN_LEN = 2;

    private static final List<InteractionRule> INTERACTION_RULES = List.of(
            new InteractionRule("maoi-ssri", "phenelzine", "fluoxetine", "contraindicated",
                    "MAOI with SSRI is generally contraindicated due to serotonin syndrome risk."),
            new InteractionRule("warfarin-aspirin", "warfarin", "aspirin", "major",
                    "Combined use increases bleeding risk."),
            new InteractionRule("warfarin-nsaid", "warfarin", "ibuprofen", "major",
                    "NSAIDs with warfarin increase GI bleeding risk."),
            new InteractionRule("ace-k", "lisinopril", "spironolactone", "moderate",
                    "Combined use may affect potassium and renal function."),
            new InteractionRule("ssri-triptan", "sertraline", "sumatriptan", "moderate",
                    "Combined use carries serotonin syndrome risk."),
            new InteractionRule("metformin-contrast", "metformin", "iodinated", "moderate",
                    "Use caution around iodinated contrast."),
            new InteractionRule("opioid-benzodiazepine", "morphine", "diazepam", "major",
                    "Combined use increases sedation and overdose risk."),
            new InteractionRule("statin-macrolide", "atorvastatin", "clarithromycin", "major",
                    "Macrolides can increase statin toxicity risk."),
            new InteractionRule("theophylline-quinolone", "theophylline", "ciprofloxacin", "moderate",
                    "Quinolones may increase theophylline levels."),
            new InteractionRule("methotrexate-nsaid", "methotrexate", "naproxen", "moderate",
                    "NSAIDs may reduce methotrexate clearance."),
            new InteractionRule("lithium-nsaid", "lithium", "diclofenac", "moderate",
                    "NSAIDs can raise lithium levels.")
    );

    private final PatientAllergyRecordRepository patientAllergyRecordRepository;

    public PrescriptionSafetyService() {
        this(null);
    }

    @Autowired
    public PrescriptionSafetyService(PatientAllergyRecordRepository patientAllergyRecordRepository) {
        this.patientAllergyRecordRepository = patientAllergyRecordRepository;
    }

    public PrescriptionSafetyDecision evaluate(
            Patient patient,
            List<Prescription> patientPrescriptions,
            String drugName,
            String overrideReason
    ) {
        String normalizedDrugName = normalize(drugName);
        List<String> currentMedicationNames = collectCurrentMedicationNames(patient, patientPrescriptions);
        List<InteractionFinding> interactions = findInteractions(normalizedDrugName, currentMedicationNames);
        boolean hasDuplicate = hasDuplicate(normalizedDrugName, currentMedicationNames);
        boolean hasAllergy = hasAllergy(patient, normalizedDrugName);
        boolean hasHighSeverityInteraction = interactions.stream().anyMatch(interaction -> isHighSeverity(interaction.severity()));
        boolean hasMildInteraction = !interactions.isEmpty() && !hasHighSeverityInteraction;
        boolean hasOverrideReason = overrideReason != null && !overrideReason.trim().isEmpty();

        if (hasDuplicate) {
            return PrescriptionSafetyDecision.block(
                    "Prescription blocked: the same medication is already active for this patient.",
                    "BLOCK DUPLICATE PRESCRIPTION"
            );
        }

        if (hasAllergy && !interactions.isEmpty()) {
            return PrescriptionSafetyDecision.block(
                    "Prescription blocked: patient allergy and drug interaction detected.",
                    "BLOCK PRESCRIPTION DUE TO ALLERGY AND INTERACTION"
            );
        }

        if (hasAllergy) {
            return PrescriptionSafetyDecision.block(
                    "Prescription blocked: patient has a recorded allergy to this medication.",
                    "BLOCK PRESCRIPTION DUE TO ALLERGY"
            );
        }

        if (hasHighSeverityInteraction) {
            return PrescriptionSafetyDecision.block(
                    "Prescription blocked: high-severity drug interaction detected with " + joinOtherMedicines(interactions) + ".",
                    "BLOCK PRESCRIPTION DUE TO HIGH-SEVERITY INTERACTION"
            );
        }

        if (hasMildInteraction && !hasOverrideReason) {
            return PrescriptionSafetyDecision.requireOverride(
                    "Warning: mild drug interaction detected with " + joinOtherMedicines(interactions)
                            + ". Provide an override reason to continue.",
                    "WARN MILD DRUG INTERACTION - OVERRIDE REQUIRED"
            );
        }

        if (hasMildInteraction) {
            return PrescriptionSafetyDecision.allow(
                    "Prescription created successfully after override.",
                    "CREATE PRESCRIPTION WITH OVERRIDE REASON"
            );
        }

        return PrescriptionSafetyDecision.allow(
                "Prescription created successfully",
                "CREATE PRESCRIPTION RECORD"
        );
    }

    private List<String> collectCurrentMedicationNames(Patient patient, List<Prescription> patientPrescriptions) {
        Set<String> unique = new LinkedHashSet<>();

        if (patient.getActiveMedications() != null) {
            for (String medication : patient.getActiveMedications()) {
                String normalized = normalize(medication);
                if (normalized.length() >= MIN_LEN) {
                    unique.add(medication.trim());
                }
            }
        }

        for (Prescription prescription : patientPrescriptions) {
            if (isPrescriptionActive(prescription)) {
                String drugName = prescription.getDrugName();
                String normalized = normalize(drugName);
                if (normalized.length() >= MIN_LEN) {
                    unique.add(drugName.trim());
                }
            }
        }

        return new ArrayList<>(unique);
    }

    private boolean isPrescriptionActive(Prescription prescription) {
        if (prescription.getStatus() == PrescriptionStatus.DISCONTINUED) {
            return false;
        }

        if (prescription.getPrescribedAt() == null || prescription.getDurationDays() == null) {
            return false;
        }

        LocalDate start = prescription.getPrescribedAt().toLocalDate();
        LocalDate end = start.plusDays(Math.max(0, prescription.getDurationDays() - 1L));
        return !LocalDate.now().isAfter(end);
    }

    private boolean hasDuplicate(String normalizedDrugName, List<String> currentMedicationNames) {
        if (normalizedDrugName.length() < MIN_LEN) {
            return false;
        }

        return currentMedicationNames.stream()
                .map(this::normalize)
                .anyMatch(existingMedication ->
                        medicineNamesPotentiallyMatch(normalizedDrugName, existingMedication));
    }

    private boolean hasAllergy(Patient patient, String normalizedDrugName) {
        if (normalizedDrugName.length() < MIN_LEN) {
            return false;
        }

        Set<String> allergies = new LinkedHashSet<>();

        if (patient.getAllergies() != null) {
            allergies.addAll(patient.getAllergies());
        }

        if (patientAllergyRecordRepository != null) {
            patientAllergyRecordRepository.findByPatientIdOrderByRecordedAtDesc(patient.getPatientId()).stream()
                    .map(record -> record.getSubstance())
                    .forEach(allergies::add);
        }

        return allergies.stream()
                .map(this::normalize)
                .filter(allergy -> allergy.length() >= MIN_LEN)
                .anyMatch(allergy -> medicineNamesPotentiallyMatch(normalizedDrugName, allergy));
    }

    private List<InteractionFinding> findInteractions(String normalizedDrugName, List<String> currentMedicationNames) {
        List<InteractionFinding> results = new ArrayList<>();
        Set<String> seenKeys = new LinkedHashSet<>();

        for (InteractionRule rule : INTERACTION_RULES) {
            for (String otherMedicine : currentMedicationNames) {
                String normalizedOther = normalize(otherMedicine);
                boolean newMatchesA = medicineNamesPotentiallyMatch(normalizedDrugName, rule.drugA());
                boolean otherMatchesB = medicineNamesPotentiallyMatch(normalizedOther, rule.drugB());
                boolean newMatchesB = medicineNamesPotentiallyMatch(normalizedDrugName, rule.drugB());
                boolean otherMatchesA = medicineNamesPotentiallyMatch(normalizedOther, rule.drugA());

                if ((newMatchesA && otherMatchesB) || (newMatchesB && otherMatchesA)) {
                    String key = rule.id() + "|" + normalizedOther;
                    if (seenKeys.add(key)) {
                        results.add(new InteractionFinding(rule.id(), rule.severity(), rule.message(), otherMedicine));
                    }
                }
            }
        }

        results.sort((first, second) -> severityOrder(first.severity()) - severityOrder(second.severity()));
        return results;
    }

    private boolean medicineNamesPotentiallyMatch(String normalizedA, String normalizedB) {
        if (normalizedA.length() < MIN_LEN || normalizedB.length() < MIN_LEN) {
            return false;
        }

        return containsWholeMedicineName(normalizedA, normalizedB) || containsWholeMedicineName(normalizedB, normalizedA);
    }

    private boolean containsWholeMedicineName(String container, String medicineName) {
        return container.matches(".*(^|[^a-z0-9])" + java.util.regex.Pattern.quote(medicineName) + "([^a-z0-9]|$).*");
    }

    private int severityOrder(String severity) {
        return switch (severity) {
            case "contraindicated" -> 0;
            case "major" -> 1;
            case "moderate" -> 2;
            case "minor" -> 3;
            default -> 4;
        };
    }

    private boolean isHighSeverity(String severity) {
        return "contraindicated".equalsIgnoreCase(severity) || "major".equalsIgnoreCase(severity);
    }

    private String joinOtherMedicines(List<InteractionFinding> interactions) {
        return interactions.stream()
                .map(InteractionFinding::otherMedicine)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .reduce((first, second) -> first + ", " + second)
                .orElse("another active medication");
    }

    private String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }

    public record PrescriptionSafetyDecision(
            boolean allowSave,
            boolean requiresOverrideReason,
            String message,
            String auditAction
    ) {
        public static PrescriptionSafetyDecision allow(String message, String auditAction) {
            return new PrescriptionSafetyDecision(true, false, message, auditAction);
        }

        public static PrescriptionSafetyDecision requireOverride(String message, String auditAction) {
            return new PrescriptionSafetyDecision(false, true, message, auditAction);
        }

        public static PrescriptionSafetyDecision block(String message, String auditAction) {
            return new PrescriptionSafetyDecision(false, false, message, auditAction);
        }
    }

    private record InteractionRule(String id, String drugA, String drugB, String severity, String message) {
    }

    private record InteractionFinding(String ruleId, String severity, String message, String otherMedicine) {
    }
}
