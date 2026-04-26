import React, { useMemo, useState } from "react";
import { Link } from "react-router";
import { getPrescriptionStatus, remainingDays, usePrescriptions } from "../../context/PrescriptionContext";
import { useAuth } from "../../custom-hooks/useAuth";

const filters = [
    { id: "active", label: "Active" },
    { id: "expired", label: "Expired" },
    { id: "all", label: "All" },
];

const DISCONTINUE_REASONS = [
    { value: "Completed early", label: "Completed early" },
    { value: "Side effects", label: "Side effects" },
    { value: "Other", label: "Other" },
];

const PatientPrescriptionsSection = ({ patientId, patientActive = true, fromVisitId = null }) => {
    const { user } = useAuth();
    const { getPrescriptionsByPatient, discontinuePrescription } = usePrescriptions();
    const [filter, setFilter] = useState("active");
    const [openDiscontinueId, setOpenDiscontinueId] = useState(null);
    const [reasonByPrescription, setReasonByPrescription] = useState({});
    const [actionError, setActionError] = useState("");

    const all = useMemo(() => getPrescriptionsByPatient(patientId), [getPrescriptionsByPatient, patientId]);

    const rows = useMemo(() => {
        return all.filter((prescription) => {
            const status = getPrescriptionStatus(prescription);

            if (filter === "active") {
                return status === "active";
            }

            if (filter === "expired") {
                return status === "expired";
            }

            return true;
        });
    }, [all, filter]);

    const canPrescribe = user.role === "DOCTOR" && patientActive;
    const canDiscontinue = (prescription) =>
        user.role === "DOCTOR" &&
        getPrescriptionStatus(prescription) === "active" &&
        prescription.doctorUsername === user.userId;

    const handleConfirmDiscontinue = async (prescriptionId) => {
        const selectedReason = reasonByPrescription[prescriptionId] || DISCONTINUE_REASONS[0].value;
        const result = await discontinuePrescription(prescriptionId, selectedReason);

        if (!result.ok) {
            setActionError(result.message || "Could not discontinue prescription");

            return;
        }

        setActionError("");
        setOpenDiscontinueId(null);
    };

    return (
        <section className="rx-patient-section">
            <div className="rx-patient-section-head">
                <h3 className="visit-history-title">Prescriptions</h3>
                {canPrescribe && (
                    <Link
                        className="btn-link"
                        to={`/prescriptions/new?patientId=${patientId}${fromVisitId ? `&fromVisitId=${fromVisitId}` : ""}`}>
                        Add prescription
                    </Link>
                )}
            </div>

            <div className="rx-filters rx-filters--small" role="tablist">
                {filters.map((filterOption) => (
                    <button
                        key={filterOption.id}
                        type="button"
                        className={filter === filterOption.id ? "rx-filter rx-filter--active" : "rx-filter"}
                        onClick={() => setFilter(filterOption.id)}>
                        {filterOption.label}
                    </button>
                ))}
            </div>

            {actionError && <p className="error">{actionError}</p>}

            {rows.length === 0 ? (
                <p className="muted small">No prescriptions for this filter.</p>
            ) : (
                <ul className="rx-patient-list">
                    {rows.map((prescription) => {
                        const status = getPrescriptionStatus(prescription);
                        const daysRemaining = remainingDays(prescription);
                        const selectedReason = reasonByPrescription[prescription.id] || DISCONTINUE_REASONS[0].value;

                        return (
                            <li key={prescription.id} className="rx-patient-item">
                                <div>
                                    <strong>{prescription.medicineName}</strong> - {prescription.dosage}, {prescription.frequency}
                                </div>
                                <div className="muted small">
                                    {prescription.prescribedAt.slice(0, 10)} - {prescription.endDate} - {prescription.doctorName}
                                </div>
                                <div className="muted small">
                                    Visit: {prescription.visitId || "-"}
                                </div>
                                <div className="rx-patient-meta">
                                    <span className={`rx-badge rx-badge--${status}`}>{status}</span>
                                    {status === "active" && <span>{daysRemaining} days left</span>}
                                    {status === "discontinued" && prescription.discontinueReason && (
                                        <span>Reason: {prescription.discontinueReason}</span>
                                    )}
                                </div>
                                {status === "discontinued" && prescription.discontinuedAt && (
                                    <div className="muted small">Discontinued on {prescription.discontinuedAt.slice(0, 10)}</div>
                                )}
                                {canDiscontinue(prescription) && (
                                    <div className="patient-form-actions">
                                        {openDiscontinueId === prescription.id ? (
                                            <>
                                                <label className="patient-field">
                                                    Reason
                                                    <select
                                                        value={selectedReason}
                                                        onChange={(event) =>
                                                            setReasonByPrescription((prev) => ({
                                                                ...prev,
                                                                [prescription.id]: event.target.value,
                                                            }))
                                                        }>
                                                        {DISCONTINUE_REASONS.map((option) => (
                                                            <option key={option.value} value={option.value}>
                                                                {option.label}
                                                            </option>
                                                        ))}
                                                    </select>
                                                </label>
                                                <button type="button" onClick={() => handleConfirmDiscontinue(prescription.id)}>
                                                    Confirm discontinue
                                                </button>
                                                <button type="button" onClick={() => setOpenDiscontinueId(null)}>
                                                    Cancel
                                                </button>
                                            </>
                                        ) : (
                                            <button
                                                type="button"
                                                onClick={() => {
                                                    setActionError("");
                                                    setOpenDiscontinueId(prescription.id);
                                                }}>
                                                Discontinue
                                            </button>
                                        )}
                                    </div>
                                )}
                            </li>
                        );
                    })}
                </ul>
            )}
        </section>
    );
};

export default PatientPrescriptionsSection;
