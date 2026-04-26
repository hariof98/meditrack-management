export const SESSION_KEY = "meditrack_user";

export const DEMO_USERS = {
    doctor: { password: "doctor123", role: "DOCTOR", displayName: "Dr. A" },
    nurse: { password: "nurse123", role: "NURSE", displayName: "Nurse B" },
    admin: { password: "admin123", role: "ADMIN", displayName: "System Administrator" },
};

export const NAV_BY_ROLE = {
    DOCTOR: [
        { to: "/patients", label: "Patients" },
        { to: "/visits", label: "Visits" },
    ],
    NURSE: [
        { to: "/patients", label: "Patients" },
        { to: "/visits", label: "Visits" },
    ],
    ADMIN: [
        { to: "/users", label: "User management" },
        { to: "/audit", label: "Audit log" },
    ],
};

export const DEFAULT_ROUTE_BY_ROLE = {
    DOCTOR: "/patients",
    NURSE: "/patients",
    ADMIN: "/users",
};
