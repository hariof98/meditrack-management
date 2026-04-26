import { DEFAULT_ROUTE_BY_ROLE } from "../context/dummyData";
import { useAuth } from "./useAuth";

export const useRoleGate = (allowedRoles) => {
    const { user } = useAuth();

    if (!user) {
        return { redirectTo: "/login" };
    }

    if (!allowedRoles.includes(user.role)) {
        return { redirectTo: DEFAULT_ROUTE_BY_ROLE[user.role] || "/patients" };
    }

    return { redirectTo: null };
};
