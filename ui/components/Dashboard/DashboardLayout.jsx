import React from "react";
import { NavLink, Outlet } from "react-router";
import SessionIdleTimer from "../auth/SessionIdleTimer";
import { useDashboardShell } from "../../custom-hooks/useDashboardShell";

const DashboardLayout = () => {
    const { navItems, displayName, role, onLogout } = useDashboardShell();

    return (
        <div className="shell">
            <SessionIdleTimer />
            <aside className="sidebar">
                <div className="brand" aria-label="MediTrack">
                    <span className="brand-wordmark">
                        <span className="brand-wordmark__medi">Medi</span>
                        <span className="brand-wordmark__track">Track</span>
                    </span>
                </div>
                <nav>
                    {navItems.map((item) => (
                        <NavLink key={item.to} to={item.to} end={item.end} className={({ isActive }) => (isActive ? "active" : undefined)}>
                            {item.label}
                        </NavLink>
                    ))}
                </nav>

                <div className="sidebar-footer">
                    <div className="small muted">
                        {displayName}
                        <br />
                        {role}
                    </div>

                    <button type="button" onClick={onLogout}>
                        Log out
                    </button>
                </div>
            </aside>

            <main className="main">
                <Outlet />
            </main>
        </div>
    );
};

export default DashboardLayout;
