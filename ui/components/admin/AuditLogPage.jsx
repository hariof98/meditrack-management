import React, { useCallback, useEffect, useState } from "react";
import { apiFetch, unwrapData } from "../../utils/apiClient";

const CATEGORY_OPTIONS = [
    { value: "patient", label: "Patient record" },
    { value: "prescription", label: "Prescription" },
    { value: "user", label: "User audit" },
];

const AuditLogPage = () => {
    const [category, setCategory] = useState("patient");
    const [entries, setEntries] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");

    const loadAuditEntries = useCallback(async () => {
        setLoading(true);
        setError("");

        try {
            const res = await apiFetch(`/admin/audit-details?auditType=${encodeURIComponent(category)}`);
            setEntries(unwrapData(res) || []);
        } catch (e) {
            setEntries([]);
            setError(e.message || "Could not load audit log");
        } finally {
            setLoading(false);
        }
    }, [category]);

    useEffect(() => {
        loadAuditEntries();
    }, [loadAuditEntries]);

    const resolveTarget = (entry) => {
        if (category === "patient") {
            return entry.patientId || "-";
        }

        if (category === "prescription") {
            return entry.prescriptionId || "-";
        }

        return entry.userId || "-";
    };

    return (
        <div className="patient-page audit-page">
            <div className="patient-page-header">
                <h2>Audit log</h2>
                <div className="rx-header-actions">
                    <label className="patient-field">
                        Category
                        <select value={category} onChange={(event) => setCategory(event.target.value)}>
                            {CATEGORY_OPTIONS.map((option) => (
                                <option key={option.value} value={option.value}>
                                    {option.label}
                                </option>
                            ))}
                        </select>
                    </label>
                    <button type="button" className="header-action-btn" onClick={loadAuditEntries}>
                        Refresh
                    </button>
                </div>
            </div>
            <p className="muted small">Audit entries are loaded from the backend database.</p>

            {error && <p className="error">{error}</p>}
            {loading ? (
                <p className="muted">Loading audit entries...</p>
            ) : entries.length === 0 ? (
                <p className="muted">No audit entries yet.</p>
            ) : (
                <div className="audit-table-wrap">
                    <table className="audit-table">
                        <thead>
                            <tr>
                                <th>Audit ID</th>
                                <th>Time</th>
                                <th>Actor</th>
                                <th>Target</th>
                                <th>Action</th>
                            </tr>
                        </thead>
                        <tbody>
                            {entries.map((entry) => (
                                <tr key={entry.auditId}>
                                    <td>{entry.auditId}</td>
                                    <td>{entry.updatedAt ? new Date(entry.updatedAt).toLocaleString() : "-"}</td>
                                    <td>{entry.userId ? `${entry.userId} (${entry.userType || "UNKNOWN"})` : "-"}</td>
                                    <td>{resolveTarget(entry)}</td>
                                    <td>
                                        <code>{entry.action || "-"}</code>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
        </div>
    );
};

export default AuditLogPage;
