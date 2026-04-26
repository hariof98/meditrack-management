import React, { useEffect, useMemo, useState } from "react";
import { Link, useSearchParams } from "react-router";
import { useAllergies } from "../../context/AllergyContext";
import { usePatients } from "../../context/PatientContext";
import { usePrescriptions } from "../../context/PrescriptionContext";
import { useVisits } from "../../context/VisitContext";
import { getMatchingAllergies } from "../../utils/allergyWarnings";
import { findDrugInteractions, hasActiveDuplicateMedicine, isHighSeverityInteraction } from "../../utils/drugInteractionCheck";

const PrescriptionCreatePage = () => {
    const [searchParams] = useSearchParams();
    const { patients, getPatient } = usePatients();
    const { getAllergiesByPatient, ensureAllergiesForPatient } = useAllergies();
    const { createPrescription, getActiveMedicationNamesForPatient } = usePrescriptions();
    const { getVisitsByPatient, ensureVisitsForPatient } = useVisits();

    const activePatients = useMemo(() => patients.filter((patient) => patient.isActive), [patients]);

    const defaultPatientId = searchParams.get("patientId") || "";
    const fromVisitId = searchParams.get("fromVisitId") || "";

    const [patientId, setPatientId] = useState(defaultPatientId);
    const [visitId, setVisitId] = useState("");
    const [medicineName, setMedicineName] = useState("");
    const [debouncedMedicineName, setDebouncedMedicineName] = useState("");
    const [dosage, setDosage] = useState("");
    const [frequency, setFrequency] = useState("");
    const [durationDays, setDurationDays] = useState("7");
    const [notes, setNotes] = useState("");
    const [overrideReason, setOverrideReason] = useState("");
    const [error, setError] = useState(null);
    const [successMessage, setSuccessMessage] = useState("");
    const [isSubmitting, setIsSubmitting] = useState(false);

    useEffect(() => {
        if (!patientId) {
            return undefined;
        }

        ensureVisitsForPatient(patientId);
        ensureAllergiesForPatient(patientId);

        return undefined;
    }, [patientId, ensureAllergiesForPatient, ensureVisitsForPatient]);

    const visitsForPatient = useMemo(() => getVisitsByPatient(patientId), [getVisitsByPatient, patientId]);

    useEffect(() => {
        setVisitId("");
        setOverrideReason("");
    }, [patientId]);

    useEffect(() => {
        if (!visitsForPatient.length) {
            return undefined;
        }

        setVisitId((previous) => previous || visitsForPatient[0].id);

        return undefined;
    }, [visitsForPatient]);

    useEffect(() => {
        const timeoutId = window.setTimeout(() => {
            setDebouncedMedicineName(medicineName);
        }, 500);

        return () => window.clearTimeout(timeoutId);
    }, [medicineName]);

    const selectedPatient = useMemo(() => getPatient(patientId), [getPatient, patientId]);
    const patientSelectionLocked = useMemo(
        () => Boolean(defaultPatientId && activePatients.some((patient) => String(patient.id) === String(patientId))),
        [activePatients, defaultPatientId, patientId],
    );

    const patientAllergies = useMemo(() => {
        if (!patientId) {
            return [];
        }

        const patient = getPatient(patientId);
        const fromApi = (patient?.allergies || []).map((text) => ({ substance: text }));
        const fromLocal = getAllergiesByPatient(patientId);
        const structuredSubstances = new Set(fromLocal.map((allergy) => String(allergy.substance ?? "").trim().toLowerCase()).filter(Boolean));

        return [
            ...fromApi.filter((allergy) => !structuredSubstances.has(String(allergy.substance ?? "").trim().toLowerCase())),
            ...fromLocal,
        ];
    }, [getAllergiesByPatient, getPatient, patientId]);

    const matchingAllergies = useMemo(
        () => getMatchingAllergies(debouncedMedicineName, patientAllergies),
        [debouncedMedicineName, patientAllergies],
    );

    const activeMedicineNames = useMemo(() => {
        if (!patientId) {
            return [];
        }

        return getActiveMedicationNamesForPatient(patientId);
    }, [getActiveMedicationNamesForPatient, patientId]);

    const duplicateActive = useMemo(() => {
        if (!patientId || !String(medicineName).trim()) {
            return false;
        }

        return hasActiveDuplicateMedicine(debouncedMedicineName, activeMedicineNames);
    }, [patientId, medicineName, debouncedMedicineName, activeMedicineNames]);

    const drugInteractions = useMemo(
        () => findDrugInteractions(debouncedMedicineName, activeMedicineNames),
        [debouncedMedicineName, activeMedicineNames],
    );

    const hasHighSeverityInteraction = useMemo(
        () => drugInteractions.some((row) => isHighSeverityInteraction(row.severity)),
        [drugInteractions],
    );

    const hasMildInteraction = drugInteractions.length > 0 && !hasHighSeverityInteraction;

    useEffect(() => {
        setOverrideReason("");
    }, [medicineName]);

    const handleSubmit = async (event) => {
        event.preventDefault();
        setError(null);
        setSuccessMessage("");
        setIsSubmitting(true);

        if (matchingAllergies.length > 0 && drugInteractions.length > 0) {
            setError("Prescription blocked: patient allergy and drug interaction detected.");
            setIsSubmitting(false);

            return;
        }

        if (matchingAllergies.length > 0) {
            setError("Prescription blocked: patient has a recorded allergy to this medication.");
            setIsSubmitting(false);

            return;
        }

        if (duplicateActive) {
            setError("Prescription blocked: an active prescription already exists for this medication.");
            setIsSubmitting(false);

            return;
        }

        if (hasHighSeverityInteraction) {
            const others = drugInteractions.map((row) => row.otherMedicine).join(", ");
            setError(`Prescription blocked: high-severity drug interaction detected with ${others}.`);
            setIsSubmitting(false);

            return;
        }

        if (hasMildInteraction && !overrideReason.trim()) {
            const others = drugInteractions.map((row) => row.otherMedicine).join(", ");
            setError(`Warning: mild drug interaction detected with ${others}. Provide an override reason to continue.`);
            setIsSubmitting(false);

            return;
        }

        const result = await createPrescription({
            patientId,
            visitId,
            medicineName,
            dosage,
            frequency,
            durationDays,
            notes,
            overrideReason,
        });

        if (result.ok) {
            setSuccessMessage("Prescription saved successfully.");
            setMedicineName("");
            setDosage("");
            setFrequency("");
            setDurationDays("7");
            setNotes("");
            setOverrideReason("");
            setIsSubmitting(false);

            return;
        }

        setError(result.message || "Could not save");
        setIsSubmitting(false);
    };

    const saveBlocked =
        matchingAllergies.length > 0 ||
        duplicateActive ||
        hasHighSeverityInteraction ||
        (hasMildInteraction && !overrideReason.trim());

    const selectedVisit = useMemo(
        () => visitsForPatient.find((visit) => String(visit.id) === String(visitId)) ?? null,
        [visitsForPatient, visitId],
    );

    return (
        <div className="patient-page">
            <p className="muted small">
                <Link to={patientSelectionLocked ? `/patients/${patientId}` : "/prescriptions"} state={fromVisitId ? { fromVisitId } : null}>
                    {patientSelectionLocked ? "Back to patient" : "Back to prescriptions"}
                </Link>
            </p>
            <h2>New prescription</h2>

            <form className="patient-form" onSubmit={handleSubmit}>
                {patientSelectionLocked && selectedPatient ? (
                    <div className="rx-allergy-panel rx-allergy-panel--info" role="status">
                        <strong>Patient</strong>
                        <p>
                            {selectedPatient.firstName} {selectedPatient.lastName} (ID {selectedPatient.id})
                        </p>
                    </div>
                ) : (
                    <label className="patient-field patient-field--full">
                        Patient (active only)
                        <select
                            value={patientId}
                            onChange={(event) => setPatientId(event.target.value)}
                            required>
                            <option value="">Select patient...</option>
                            {activePatients.map((patient) => (
                                <option key={patient.id} value={patient.id}>
                                    {patient.firstName} {patient.lastName} (ID {patient.id})
                                </option>
                            ))}
                        </select>
                    </label>
                )}

                {patientId && (
                    <label className="patient-field patient-field--full">
                        Visit
                        <select
                            value={visitId}
                            onChange={(event) => setVisitId(event.target.value)}
                            required>
                            <option value="">Select visit...</option>
                            {visitsForPatient.map((visit) => (
                                <option key={visit.id} value={visit.id}>
                                    {visit.visitDate} - {visit.symptoms?.slice(0, 60) || visit.id}
                                </option>
                            ))}
                        </select>
                    </label>
                )}

                {selectedVisit && (
                    <p className="muted small">
                        Linked visit: {selectedVisit.visitId} on {selectedVisit.visitDate}
                    </p>
                )}

                {patientId && !visitsForPatient.length && (
                    <p className="muted small">
                        No visits found for this patient. Create a new visit first, then add a prescription.
                    </p>
                )}

                {patientId && patientAllergies.length > 0 && (
                    <div className="rx-allergy-panel rx-allergy-panel--info" role="status">
                        <strong>Patient allergies on file</strong>
                        <ul className="rx-allergy-summary-list">
                            {patientAllergies.map((allergy) => (
                                <li key={allergy.id ?? allergy.substance}>
                                    <strong>{allergy.substance}</strong>
                                    {allergy.reaction ? ` - ${allergy.reaction}` : ""}
                                    {allergy.severity && allergy.severity !== "unknown" ? ` (${allergy.severity})` : ""}
                                </li>
                            ))}
                        </ul>
                    </div>
                )}

                {patientId && matchingAllergies.length > 0 && (
                    <div className="rx-allergy-panel rx-allergy-panel--block" role="alert">
                        <strong>Allergy conflict</strong>
                        <p>This prescription is blocked because the medicine matches a recorded allergy:</p>
                        <ul>
                            {matchingAllergies.map((allergy) => (
                                <li key={allergy.id ?? allergy.substance}>
                                    {allergy.substance}
                                    {allergy.reaction ? ` - ${allergy.reaction}` : ""}
                                </li>
                            ))}
                        </ul>
                    </div>
                )}

                <label className="patient-field patient-field--full">
                    Medicine name
                    <input value={medicineName} onChange={(event) => setMedicineName(event.target.value)} required />
                </label>

                {patientId && activeMedicineNames.length > 0 && (
                    <p className="muted small">Active medication(s) for this patient: {activeMedicineNames.join(", ")}</p>
                )}

                {patientId && duplicateActive && (
                    <div className="rx-allergy-panel rx-allergy-panel--block" role="alert">
                        <strong>Duplicate medication</strong>
                        <p>An active prescription already exists for this medication. Discontinue or change the existing order first.</p>
                    </div>
                )}

                {patientId && !duplicateActive && hasHighSeverityInteraction && (
                    <div className="rx-allergy-panel rx-allergy-panel--block" role="alert">
                        <strong>High-severity drug interaction</strong>
                        <ul>
                            {drugInteractions.map((row) => (
                                <li key={`${row.ruleId}-${row.otherMedicine}`}>
                                    <strong>{row.severity}</strong> with <strong>{row.otherMedicine}</strong> - {row.message}
                                </li>
                            ))}
                        </ul>
                    </div>
                )}

                {patientId && !matchingAllergies.length && !duplicateActive && hasMildInteraction && (
                    <div className="rx-allergy-panel rx-allergy-panel--warn" role="alert">
                        <strong>Mild drug interaction warning</strong>
                        <p>An override reason is required before this prescription can be saved.</p>
                        <ul>
                            {drugInteractions.map((row) => (
                                <li key={`${row.ruleId}-${row.otherMedicine}`}>
                                    <strong>{row.severity}</strong> with <strong>{row.otherMedicine}</strong> - {row.message}
                                </li>
                            ))}
                        </ul>
                    </div>
                )}

                <label className="patient-field">
                    Dosage
                    <input
                        value={dosage}
                        onChange={(event) => setDosage(event.target.value)}
                        placeholder="e.g. 1 or 1mg"
                        required
                    />
                </label>
                <label className="patient-field">
                    Frequency
                    <input
                        type="number"
                        min={1}
                        step={1}
                        value={frequency}
                        onChange={(event) => setFrequency(event.target.value)}
                        placeholder="e.g. 2"
                        required
                    />
                </label>
                <label className="patient-field">
                    Duration (days)
                    <input
                        type="number"
                        min={1}
                        value={durationDays}
                        onChange={(event) => setDurationDays(event.target.value)}
                        required
                    />
                </label>
                <label className="patient-field patient-field--full">
                    Notes (optional)
                    <textarea value={notes} onChange={(event) => setNotes(event.target.value)} rows={3} />
                </label>

                {patientId && !matchingAllergies.length && !duplicateActive && hasMildInteraction && (
                    <label className="patient-field patient-field--full">
                        Override reason
                        <textarea
                            value={overrideReason}
                            onChange={(event) => setOverrideReason(event.target.value)}
                            rows={3}
                            required
                        />
                    </label>
                )}

                {successMessage && <p className="visit-saved-banner">{successMessage}</p>}
                {error && <p className="error">{error}</p>}
                <div className="patient-form-actions">
                    <button type="submit" disabled={isSubmitting || saveBlocked || !visitId}>
                        {isSubmitting ? "Saving..." : "Save prescription"}
                    </button>
                </div>
            </form>
        </div>
    );
};

export default PrescriptionCreatePage;
