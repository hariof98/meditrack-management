import React, { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router";
import { usePrescriptions } from "../../context/PrescriptionContext";
import { useAuth } from "../../custom-hooks/useAuth";

const REASONS = [
    { value: "completed_early", label: "Completed early" },
    { value: "side_effects", label: "Side effects" },
    { value: "other", label: "Other" },
];

const PrescriptionDiscontinuePage = () => {
    const { prescriptionId } = useParams();
    const navigate = useNavigate();
    const { user } = useAuth();
    const { getPrescription, discontinuePrescription, fetchPrescriptionById } = usePrescriptions();
    const [reasonKey, setReasonKey] = useState("completed_early");
    const [error, setError] = useState(null);
    const [prescription, setPrescription] = useState(undefined);

    useEffect(() => {
        const local = getPrescription(prescriptionId);

        if (local) {
            setPrescription(local);

            return undefined;
        }

        let cancelled = false;

        (async () => {
            const row = await fetchPrescriptionById(prescriptionId);

            if (!cancelled) {
                setPrescription(row ?? null);
            }
        })();

        return () => {
            cancelled = true;
        };
    }, [getPrescription, fetchPrescriptionById, prescriptionId]);

    if (prescription === undefined) {
        return (
            <div className="patient-page">
                <p className="muted">Loading…</p>
            </div>
        );
    }

    if (prescription === null) {
        return (
            <div className="patient-page">
                <p className="muted">Prescription not found</p>
                <Link to="/prescriptions">Back</Link>
            </div>
        );
    }

    const can =
        user.role === "ADMIN" || (user.role === "DOCTOR" && prescription.doctorUsername === user.userId);

    if (!can) {
        return (
            <div className="patient-page">
                <p className="error">You are not allowed to discontinue this prescription.</p>
                <Link to="/prescriptions">Back</Link>
            </div>
        );
    }

    if (prescription.discontinued) {
        return (
            <div className="patient-page">
                <p className="muted">This prescription is already discontinued.</p>
                <Link to="/prescriptions">Back</Link>
            </div>
        );
    }

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError(null);

        const label = REASONS.find((reasonOption) => reasonOption.value === reasonKey)?.label || reasonKey;

        const result = await discontinuePrescription(
            prescription.id,
            {
                username: user.username,
                role: user.role,
                displayName: user.displayName,
                userId: user.userId,
            },
            label,
        );

        if (result.ok) {
            navigate("/prescriptions", { replace: true, state: { discontinued: true } });

            return;
        }

        setError(result.message || "Could not discontinue");
    };

    return (
        <div className="patient-page">
            <p className="muted small">
                <Link to="/prescriptions">Cancel</Link>
            </p>
            <h2>Discontinue prescription</h2>
            <p>
                <strong>{prescription.medicineName}</strong> — {prescription.dosage}, {prescription.frequency}
            </p>

            <form className="patient-form" onSubmit={handleSubmit}>
                <label className="patient-field patient-field--full">
                    Reason
                    <select value={reasonKey} onChange={(e) => setReasonKey(e.target.value)}>
                        {REASONS.map((reasonOption) => (
                            <option key={reasonOption.value} value={reasonOption.value}>
                                {reasonOption.label}
                            </option>
                        ))}
                    </select>
                </label>
                {error && <p className="error">{error}</p>}
                <div className="patient-form-actions">
                    <button type="submit">Confirm discontinue</button>
                </div>
            </form>
        </div>
    );
};

export default PrescriptionDiscontinuePage;
