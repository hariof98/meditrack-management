import { useAuth } from "./useAuth";

export const useSessionSummary = () => {
    const { user } = useAuth();

    return {
        displayName: user.displayName,
        role: user.role,
    };
};
