import { useLocation } from "react-router";
import { useAuth } from "./useAuth";

// for route guards: when unauthenticated, caller should redirect to login
export const useRequireAuth = () => {
    const { user } = useAuth();
    const location = useLocation();

    return {
        user,
        unauthenticatedRedirect: !user ? { to: "/login", state: { from: location.pathname } } : null,
    };
};
