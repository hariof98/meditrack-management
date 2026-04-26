import { DEFAULT_ROUTE_BY_ROLE } from "../context/dummyData";
import { useAuth } from "./useAuth";

export const useRootRedirectTarget = () => {
    const { user } = useAuth();

    return user ? DEFAULT_ROUTE_BY_ROLE[user.role] || "/patients" : "/login";
};
