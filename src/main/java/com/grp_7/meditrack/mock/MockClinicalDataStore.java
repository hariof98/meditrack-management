package com.grp_7.meditrack.mock;

import com.grp_7.meditrack.dto.BloodGroup;
import com.grp_7.meditrack.dto.PatientResponse;
import com.grp_7.meditrack.dto.Prescription;
import com.grp_7.meditrack.dto.PrescriptionStatus;
import com.grp_7.meditrack.dto.Visit;
import com.grp_7.meditrack.dto.VisitStatus;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
public class MockClinicalDataStore {

    private final Map<String, PatientResponse> patients = new ConcurrentHashMap<>();
    private final Map<String, Visit> visits = new ConcurrentHashMap<>();
    private final Map<Long, Prescription> prescriptions = new ConcurrentHashMap<>();
    private final Set<String> validDoctorIds = Set.of("D000001", "D000002", "D000003", "D000004", "D000005");

    private final AtomicLong patientIdSequence = new AtomicLong(0);
    private final AtomicLong visitIdSequence = new AtomicLong(3);
    private final AtomicLong prescriptionIdSequence = new AtomicLong(0);

    public MockClinicalDataStore() {
        seedPatients();
        seedVisits();
        seedPrescriptions();
    }

    public Map<String, PatientResponse> getPatients() {
        return patients;
    }

    public Map<String, Visit> getVisits() {
        return visits;
    }

    public Map<Long, Prescription> getPrescriptions() {
        return prescriptions;
    }

    public Set<String> getValidDoctorIds() {
        return validDoctorIds;
    }

    public String nextPatientId() {
        return String.valueOf(patientIdSequence.incrementAndGet());
    }

    public String nextVisitId() {
        return "V" + String.format("%06d", visitIdSequence.incrementAndGet());
    }

    public Long nextPrescriptionId() {
        return prescriptionIdSequence.incrementAndGet();
    }

    public boolean isValidPatientId(String patientId) {
        return patientId != null && patients.containsKey(patientId);
    }

    public boolean isValidDoctorId(String doctorId) {
        return doctorId != null && validDoctorIds.contains(doctorId);
    }

    public List<Visit> getVisitsForPatient(String patientId) {
        return visits.values().stream()
                .filter(visit -> patientId.equals(visit.getPatientId()))
                .sorted(Comparator.comparing(Visit::getVisitId))
                .toList();
    }

    public List<Prescription> getPrescriptionsForPatient(String patientId) {
        return prescriptions.values().stream()
                .filter(prescription -> patientId.equals(prescription.getPatientId()))
                .sorted(Comparator.comparing(Prescription::getPrescriptionId))
                .toList();
    }

    private void seedPatients() {
        PatientResponse patient1 = new PatientResponse(
                "1",
                "John",
                "Doe",
                LocalDate.of(1988, 6, 14),
                "M",
                BloodGroup.O_POSITIVE,
                "+353871234567",
                "john.doe@meditrack.test",
                "12 Main Street, Dublin",
                "PPS000001A",
                List.of("Peanuts"),
                List.of("Hypertension"),
                List.of("Amlodipine 5mg")
        );
        PatientResponse patient2 = new PatientResponse(
                "2",
                "Mary",
                "Smith",
                LocalDate.of(1992, 4, 9),
                "F",
                BloodGroup.A_NEGATIVE,
                "+353861112223",
                "mary.smith@meditrack.test",
                "45 River Road, Cork",
                "PPS000002A",
                List.of("Dust"),
                List.of("Asthma"),
                List.of("Salbutamol Inhaler")
        );
        PatientResponse patient3 = new PatientResponse(
                "3",
                "James",
                "Brown",
                LocalDate.of(1975, 11, 3),
                "M",
                BloodGroup.B_POSITIVE,
                "+353858887777",
                "james.brown@meditrack.test",
                "19 Oak Avenue, Limerick",
                "PPS000003A",
                List.of("Shellfish"),
                List.of("Arthritis"),
                List.of("Naproxen")
        );

        patients.put(patient1.getPatientId(), patient1);
        patients.put(patient2.getPatientId(), patient2);
        patients.put(patient3.getPatientId(), patient3);
        patientIdSequence.set(3L);
    }

    private void seedVisits() {
        Visit visit1 = new Visit(
                "V000001",
                "1",
                "D000001",
                LocalDateTime.of(2026, 3, 18, 10, 30),
                "Routine follow-up",
                "Routine review completed with medication follow-up.",
                VisitStatus.COMPLETED,
                LocalDateTime.of(2026, 3, 12, 9, 0),
                LocalDateTime.of(2026, 3, 18, 11, 0),
                "N000001"
        );
        Visit visit2 = new Visit(
                "V000002",
                "2",
                "D000001",
                LocalDateTime.of(2026, 3, 24, 11, 0),
                "Asthma review",
                "Follow-up completed and inhaler plan renewed.",
                VisitStatus.COMPLETED,
                LocalDateTime.of(2026, 3, 12, 9, 5),
                LocalDateTime.of(2026, 3, 24, 11, 20),
                "N000001"
        );
        Visit visit3 = new Visit(
                "V000003",
                "1",
                "D000002",
                LocalDateTime.of(2026, 4, 7, 14, 15),
                "Medication adjustment",
                "Upcoming review to assess response to the current treatment plan.",
                VisitStatus.SCHEDULED,
                LocalDateTime.of(2026, 3, 12, 9, 10),
                LocalDateTime.of(2026, 3, 12, 9, 10),
                "N000002"
        );

        visits.put(visit1.getVisitId(), visit1);
        visits.put(visit2.getVisitId(), visit2);
        visits.put(visit3.getVisitId(), visit3);
    }

    private void seedPrescriptions() {
        Prescription prescription1 = new Prescription(
                1L,
                "V000001",
                "1",
                "D000001",
                "Metformin",
                "500mg",
                "2",
                30,
                "Take after meals",
                PrescriptionStatus.ACTIVE,
                LocalDateTime.of(2026, 3, 18, 10, 45),
                LocalDateTime.of(2026, 3, 18, 10, 45),
                null,
                null
        );
        Prescription prescription2 = new Prescription(
                2L,
                "V000002",
                "2",
                "D000001",
                "Salbutamol",
                "2mg",
                "1",
                14,
                "Use inhaler during wheezing episodes",
                PrescriptionStatus.ACTIVE,
                LocalDateTime.of(2026, 3, 24, 11, 15),
                LocalDateTime.of(2026, 3, 24, 11, 15),
                null,
                null
        );

        prescriptions.put(prescription1.getPrescriptionId(), prescription1);
        prescriptions.put(prescription2.getPrescriptionId(), prescription2);
        prescriptionIdSequence.set(2L);
    }
}
