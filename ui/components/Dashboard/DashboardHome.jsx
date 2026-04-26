import React from "react";
import { useSessionSummary } from "../../custom-hooks/useSessionSummary";

const DashboardHome = () => {
    const { displayName, role } = useSessionSummary();

    return (
        <div>
            <h2>Welcome, {displayName}</h2>
            <p className="muted">
                Role: <strong>{role}</strong>
            </p>
        </div>
    );
};

export default DashboardHome;
