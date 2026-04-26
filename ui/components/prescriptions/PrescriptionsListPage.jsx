import React, { useMemo, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router";
import { usePatients } from "../../context/PatientContext";
import { getPrescriptionStatus, remainingDays, usePrescriptions } from "../../context/PrescriptionContext";
import { useAuth } from "../../custom-hooks/useAuth";

const filters = [
    { id: "active", label: "Only active" },
    { id: "expired", label: "Only expired" },
    { id: "all", label: "All" },
];

const PrescriptionsListPage = () => {
    const location = useLocation();
    const navigate = useNavigate();
    const { user } = useAuth();
    const { getPatient } = usePatients();
    const { getAllPrescriptionsSorted } = usePrescriptions();
    const [filter, setFilter] = useState("active");

    const all = useMemo(() => getAllPrescriptionsSorted(), [getAllPrescriptionsSorted]);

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

    const saved = location.state?.prescriptionSaved;
    const canPrescribe = user.role === "DOCTOR";

    return (
        <div className="patient-page">
            {saved && (
                <p className="visit-saved-banner">
                    Prescription saved successfully.
                    <button type="button" className="banner-dismiss" onClick={() => navigate("/prescriptions", { replace: true, state: {} })}>
                        Dismiss
                    </button>
                </p>
            )}
            <div className="patient-page-header">
                <h2>Prescriptions</h2>
                <div className="rx-header-actions">
                    {canPrescribe && (
                        <Link className="btn-link" to="/prescriptions/new">
                            New prescription
                        </Link>
                    )}
                </div>
            </div>

            <div className="rx-filters" role="tablist" aria-label="Filter prescriptions">
                {filters.map((filterOption) => (
                    <button
                        key={filterOption.id}
                        type="button"
                        role="tab"
                        aria-selected={filter === filterOption.id}
                        className={filter === filterOption.id ? "rx-filter rx-filter--active" : "rx-filter"}
                        onClick={() => setFilter(filterOption.id)}>
                        {filterOption.label}
                    </button>
                ))}
            </div>

            {rows.length === 0 ? (
                <p className="muted">No prescriptions match this filter.</p>
            ) : (
                <div className="rx-table-wrap">
                <table className="rx-table">
                    <thead>
                        <tr>
                            <th>Medicine</th>
                            <th>Dosage</th>
                            <th>Frequency</th>
                            <th>Patient</th>
                            <th>Prescriber</th>
                            <th>Start</th>
                            <th>End</th>
                            <th>Remaining</th>
                            <th>Status</th>
                        </tr>
                    </thead>
                    <tbody>
                        {rows.map((prescription) => {
                            const patient = getPatient(prescription.patientId);
                            const status = getPrescriptionStatus(prescription);
                            const daysRemaining = remainingDays(prescription);
                            const startDate = prescription.prescribedAt.slice(0, 10);

                            return (
                                <tr key={prescription.id}>
                                    <td>{prescription.medicineName}</td>
                                    <td>{prescription.dosage}</td>
                                    <td>{prescription.frequency}</td>
                                    <td>
                                        {patient ? (
                                            <Link to={`/patients/${prescription.patientId}`}>
                                                {patient.firstName} {patient.lastName}
                                            </Link>
                                        ) : (
                                            `#${prescription.patientId}`
                                        )}
                                    </td>
                                    <td>{prescription.doctorName}</td>
                                    <td>{startDate}</td>
                                    <td>{prescription.endDate}</td>
                                    <td>{status === "active" ? `${daysRemaining} d` : "—"}</td>
                                    <td>
                                        <span className={`rx-badge rx-badge--${status}`}>{status}</span>
                                    </td>
                                </tr>
                            );
                        })}
                    </tbody>
                </table>
                </div>
            )}
        </div>
    );
};

export default PrescriptionsListPage;
