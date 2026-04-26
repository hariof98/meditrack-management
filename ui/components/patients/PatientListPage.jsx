import React, { useMemo, useState } from "react";
import { Link } from "react-router";
import { usePatients } from "../../context/PatientContext";
import { useAuth } from "../../custom-hooks/useAuth";

const STATUS_FILTERS = [
    { id: "active", label: "Active" },
    { id: "inactive", label: "Inactive" },
    { id: "all", label: "All" },
];

const PatientListPage = () => {
    const { user } = useAuth();
    const { searchPatients, loading } = usePatients();
    const [query, setQuery] = useState("");
    const [statusFilter, setStatusFilter] = useState("active");

    const results = useMemo(() => {
        const searched = searchPatients(query);

        if (statusFilter === "active") {
            return searched.filter((patient) => patient.isActive);
        }

        if (statusFilter === "inactive") {
            return searched.filter((patient) => !patient.isActive);
        }

        return searched;
    }, [searchPatients, query, statusFilter]);

    const canRegister = user.role === "NURSE";

    return (
        <div className="patient-page">
            <div className="patient-page-header">
                <h2>Patients</h2>
                <div className="rx-header-actions">
                    {canRegister && (
                        <Link className="btn-link" to="/patients/new">
                            Register patient
                        </Link>
                    )}
                </div>
            </div>

            <div className="patient-search">
                <label>
                    Search by ID, name, or PPS
                    <input type="search" value={query} onChange={(e) => setQuery(e.target.value)} />
                </label>
            </div>

            {loading && <p className="muted">Loading patients…</p>}

            <div className="patient-status-filters" role="tablist" aria-label="Filter by status">
                {STATUS_FILTERS.map((option) => (
                    <button
                        key={option.id}
                        type="button"
                        className={statusFilter === option.id ? "rx-filter rx-filter--active" : "rx-filter"}
                        onClick={() => setStatusFilter(option.id)}>
                        {option.label}
                    </button>
                ))}
            </div>

            {results.length === 0 ? (
                <p className="muted">
                    {!query.trim() && statusFilter === "active"
                        ? "No active patients."
                        : !query.trim()
                          ? "No patients match this filter."
                          : "Patient not found"}
                </p>
            ) : (
                <ul className="patient-results">
                    {results.map((patient) => (
                        <li key={patient.id}>
                            <Link to={`/patients/${patient.id}`}>
                                {patient.firstName} {patient.lastName} — ID {patient.id} — PPS {patient.ppsNumber}
                                {!patient.isActive && <span className="muted"> (inactive)</span>}
                            </Link>
                        </li>
                    ))}
                </ul>
            )}
        </div>
    );
};

export default PatientListPage;
