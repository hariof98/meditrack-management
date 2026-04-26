import React, { useCallback, useEffect, useMemo, useState } from "react";
import { apiFetch, unwrapData } from "../../utils/apiClient";

const ROLES = ["ADMIN", "DOCTOR", "NURSE"];

const UserManagementPage = () => {
    const [users, setUsers] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [formError, setFormError] = useState("");
    const [registerResult, setRegisterResult] = useState(null);
    const [savingUserId, setSavingUserId] = useState("");
    const [form, setForm] = useState({
        firstName: "",
        lastName: "",
        email: "",
        role: "NURSE",
    });

    const loadUsers = useCallback(async () => {
        setLoading(true);
        setError("");

        try {
            const res = await apiFetch("/admin/users");
            setUsers(unwrapData(res) || []);
        } catch (e) {
            setUsers([]);
            setError(e.message || "Could not load users");
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        loadUsers();
    }, [loadUsers]);

    const sortedUsers = useMemo(
        () => [...users].sort((first, second) => String(first.userId).localeCompare(String(second.userId))),
        [users],
    );

    const handleRegister = async (event) => {
        event.preventDefault();
        setFormError("");
        setRegisterResult(null);

        try {
            const res = await apiFetch("/admin/register", {
                method: "POST",
                body: JSON.stringify({
                    firstName: form.firstName.trim(),
                    lastName: form.lastName.trim(),
                    email: form.email.trim().toLowerCase(),
                    roles: [form.role],
                }),
            });
            const data = unwrapData(res);

            setRegisterResult(data || null);
            setForm({
                firstName: "",
                lastName: "",
                email: "",
                role: "NURSE",
            });
            await loadUsers();
        } catch (e) {
            setFormError(e.message || "Could not register user");
        }
    };

    const handleStatusChange = async (userId, nextStatus) => {
        setSavingUserId(userId);
        setError("");

        try {
            await apiFetch(`/admin/users/${encodeURIComponent(userId)}/status`, {
                method: "PATCH",
                body: JSON.stringify({ status: nextStatus }),
            });
            await loadUsers();
        } catch (e) {
            setError(e.message || "Could not update user status");
        } finally {
            setSavingUserId("");
        }
    };

    return (
        <div className="patient-page admin-page">
            <h2>User management</h2>
            <p className="muted small">Register staff users through the backend and activate or inactivate accounts from the database.</p>

            <section className="admin-section">
                <h3 className="visit-history-title">Register user</h3>
                <form className="patient-form admin-add-user" onSubmit={handleRegister}>
                    <div className="patient-form-grid">
                        <label className="patient-field">
                            First name
                            <input
                                value={form.firstName}
                                onChange={(event) => setForm((prev) => ({ ...prev, firstName: event.target.value }))}
                                required
                            />
                        </label>
                        <label className="patient-field">
                            Last name
                            <input
                                value={form.lastName}
                                onChange={(event) => setForm((prev) => ({ ...prev, lastName: event.target.value }))}
                                required
                            />
                        </label>
                        <label className="patient-field">
                            Email
                            <input
                                type="email"
                                value={form.email}
                                onChange={(event) => setForm((prev) => ({ ...prev, email: event.target.value }))}
                                required
                            />
                        </label>
                        <label className="patient-field">
                            Role
                            <select
                                value={form.role}
                                onChange={(event) => setForm((prev) => ({ ...prev, role: event.target.value }))}>
                                {ROLES.map((role) => (
                                    <option key={role} value={role}>
                                        {role}
                                    </option>
                                ))}
                            </select>
                        </label>
                    </div>
                    {formError && <p className="error">{formError}</p>}
                    <div className="patient-form-actions">
                        <button type="submit">Register user</button>
                    </div>
                </form>

                {registerResult && (
                    <div className="rx-allergy-panel rx-allergy-panel--info" role="status">
                        <strong>User created</strong>
                        <p>
                            {registerResult.fullName} ({registerResult.userId})
                        </p>
                        <p>Email: {registerResult.email}</p>
                        <p>Temporary password: {registerResult.tempPassword}</p>
                    </div>
                )}
            </section>

            <section className="admin-section">
                <h3 className="visit-history-title">Accounts</h3>
                {error && <p className="error">{error}</p>}
                {loading ? (
                    <p className="muted">Loading users...</p>
                ) : (
                    <div className="admin-table-wrap">
                        <table className="admin-table">
                            <thead>
                                <tr>
                                    <th>User ID</th>
                                    <th>Name</th>
                                    <th>Email</th>
                                    <th>Role</th>
                                    <th>Status</th>
                                    <th></th>
                                </tr>
                            </thead>
                            <tbody>
                                {sortedUsers.map((row) => {
                                    const roleLabel = Array.isArray(row.roles) ? row.roles.join(", ") : row.roles;
                                    const nextStatus = row.status === "ACTIVE" ? "INACTIVE" : "ACTIVE";

                                    return (
                                        <tr key={row.userId}>
                                            <td>
                                                <code>{row.userId}</code>
                                            </td>
                                            <td>{row.fullName}</td>
                                            <td>{row.email}</td>
                                            <td>{roleLabel}</td>
                                            <td>
                                                <span className={`rx-badge rx-badge--${String(row.status || "").toLowerCase()}`}>
                                                    {row.status}
                                                </span>
                                            </td>
                                            <td>
                                                <button
                                                    type="button"
                                                    className="btn-link"
                                                    disabled={savingUserId === row.userId}
                                                    onClick={() => handleStatusChange(row.userId, nextStatus)}>
                                                    {row.status === "ACTIVE" ? "Make inactive" : "Make active"}
                                                </button>
                                            </td>
                                        </tr>
                                    );
                                })}
                            </tbody>
                        </table>
                    </div>
                )}
            </section>
        </div>
    );
};

export default UserManagementPage;
