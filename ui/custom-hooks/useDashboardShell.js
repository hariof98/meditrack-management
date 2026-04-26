import { NAV_BY_ROLE } from "../context/dummyData";
import { useAuth } from "./useAuth";

export const useDashboardShell = () => {
    const { user, logout } = useAuth();
    const navItems = NAV_BY_ROLE[user.role] || [];

    return {
        navItems,
        displayName: user.displayName,
        role: user.role,
        onLogout: logout,
    };
};
