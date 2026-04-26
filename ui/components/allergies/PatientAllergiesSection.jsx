import React, { useEffect, useMemo, useState } from "react";
import { useAllergies } from "../../context/AllergyContext";
import { usePatients } from "../../context/PatientContext";
import { useAuth } from "../../custom-hooks/useAuth";

const SEVERITY_OPTIONS = [
    { value: "mild", label: "Mild" },
    { value: "moderate", label: "Moderate" },
    { value: "severe", label: "Severe" },
    { value: "unknown", label: "Unknown" },
];

const PatientAllergiesSection = ({ patientId, patientActive = true }) => {
    const { user } = useAuth();
    const { getPatient } = usePatients();
    const { getAllergiesByPatient, ensureAllergiesForPatient, addAllergy, deleteAllergy } = useAllergies();

    const [substance, setSubstance] = useState("");
    const [reaction, setReaction] = useState("");
    const [severity, setSeverity] = useState("moderate");
    const [notes, setNotes] = useState("");
    const [formError, setFormError] = useState(null);
    const [actionMessage, setActionMessage] = useState("");
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [removingId, setRemovingId] = useState(null);

    const patient = getPatient(patientId);

    useEffect(() => {
        ensureAllergiesForPatient(patientId);
    }, [patientId, ensureAllergiesForPatient]);

    const rows = useMemo(() => {
        const localRows = getAllergiesByPatient(patientId);
        const structuredSubstances = new Set(localRows.map((row) => String(row.substance ?? "").trim().toLowerCase()).filter(Boolean));
        const apiAllergies = (patient?.allergies || [])
            .filter((text) => !structuredSubstances.has(String(text ?? "").trim().toLowerCase()))
            .map((text, index) => ({
            id: `api-${index}`,
            substance: text,
            reaction: "",
            severity: "unknown",
            notes: "",
            recordedAt: new Date().toISOString(),
            recordedByName: "Clinical record",
            recordedByUsername: "",
        }));

        return [...apiAllergies, ...localRows];
    }, [getAllergiesByPatient, patient, patientId]);

    const doctorCanManage = user.role === "DOCTOR" && patientActive;
    const showDoctorOnlyNote = patientActive && user.role !== "DOCTOR";

    const handleSubmit = async (event) => {
        event.preventDefault();
        setFormError(null);
        setActionMessage("");
        setIsSubmitting(true);

        const result = await addAllergy(
            { patientId, substance, reaction, severity, notes },
            { displayName: user.displayName, username: user.username },
        );

        if (result.ok) {
            setSubstance("");
            setReaction("");
            setSeverity("moderate");
            setNotes("");
            setActionMessage("Allergy added successfully.");
            setIsSubmitting(false);

            return;
        }

        setFormError(result.message || "Could not save allergy");
        setIsSubmitting(false);
    };

    const handleRemove = async (allergyId) => {
        if (window.confirm("Remove this allergy record?")) {
            setFormError(null);
            setActionMessage("");
            setRemovingId(allergyId);
            const result = await deleteAllergy(allergyId, patientId);

            if (!result.ok) {
                setFormError(result.message || "Could not remove allergy");
                setRemovingId(null);
                return;
            }

            setActionMessage("Allergy removed successfully.");
            setRemovingId(null);
        }
    };

    return (
        <section className="allergy-section" aria-labelledby="allergies-heading">
            <h3 id="allergies-heading" className="visit-history-title">
                Allergies
            </h3>
            <p className="muted small">Drug and other allergies are checked when prescribing.</p>

            {showDoctorOnlyNote && (
                <p className="muted small">Only doctors can add or remove allergies in this section.</p>
            )}

            {actionMessage && <p className="visit-saved-banner">{actionMessage}</p>}

            {doctorCanManage && (
                <form className="patient-form allergy-form" onSubmit={handleSubmit}>
                    <div className="patient-form-grid">
                        <label className="patient-field patient-field--full">
                            Substance / drug name
                            <input
                                value={substance}
                                onChange={(event) => setSubstance(event.target.value)}
                                placeholder="e.g. Penicillin, peanuts"
                                required
                            />
                        </label>
                        <label className="patient-field patient-field--full">
                            Reaction (optional)
                            <input
                                value={reaction}
                                onChange={(event) => setReaction(event.target.value)}
                                placeholder="e.g. rash, anaphylaxis"
                            />
                        </label>
                        <label className="patient-field">
                            Severity
                            <select value={severity} onChange={(event) => setSeverity(event.target.value)}>
                                {SEVERITY_OPTIONS.map((option) => (
                                    <option key={option.value} value={option.value}>
                                        {option.label}
                                    </option>
                                ))}
                            </select>
                        </label>
                        <label className="patient-field patient-field--full">
                            Notes (optional)
                            <textarea value={notes} onChange={(event) => setNotes(event.target.value)} rows={2} />
                        </label>
                    </div>
                    {formError && <p className="error">{formError}</p>}
                    <div className="patient-form-actions">
                        <button type="submit" disabled={isSubmitting}>
                            {isSubmitting ? "Adding..." : "Add allergy"}
                        </button>
                    </div>
                </form>
            )}

            {rows.length === 0 ? (
                <p className="muted small">No allergies recorded.</p>
            ) : (
                <ul className="allergy-list">
                    {rows.map((allergy) => (
                        <li key={allergy.id} className="allergy-card">
                            <div className="allergy-card-main">
                                <strong>{allergy.substance}</strong>
                                {allergy.reaction && <span className="muted small"> — {allergy.reaction}</span>}
                                <div className="allergy-meta muted small">
                                    Severity: {allergy.severity} · Recorded {allergy.recordedAt.slice(0, 10)} by{" "}
                                    {allergy.recordedByName}
                                    {allergy.notes ? ` · ${allergy.notes}` : ""}
                                </div>
                            </div>
                            {doctorCanManage && !String(allergy.id).startsWith("api-") && (
                                <button
                                    type="button"
                                    className="allergy-remove"
                                    onClick={() => handleRemove(allergy.id)}
                                    disabled={removingId === allergy.id}>
                                    {removingId === allergy.id ? "Removing..." : "Remove"}
                                </button>
                            )}
                        </li>
                    ))}
                </ul>
            )}
        </section>
    );
};

export default PatientAllergiesSection;
