import { useCallback } from "react";
import { useNavigate } from "react-router";
import { DEFAULT_ROUTE_BY_ROLE } from "../context/dummyData";
import { useAuth } from "./useAuth";

const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

// login attempt and navigation; form state (username, password, seterror) lives in the component
export const useLoginSubmit = () => {
    const { login } = useAuth();
    const navigate = useNavigate();

    const submitLogin = useCallback(
        async (username, password, setError, setLockoutUntil) => {
            setError(null);
            const normalizedUsername = String(username ?? "").trim().toLowerCase();
            const normalizedPassword = String(password ?? "");

            if (!EMAIL_RE.test(normalizedUsername)) {
                setError("Enter a valid email address");
                return;
            }

            if (normalizedPassword.length < 8 || normalizedPassword.length > 20) {
                setError("Password must be 8 to 20 characters long");
                return;
            }

            const result = await login(normalizedUsername, normalizedPassword);

            if (result.ok) {
                setLockoutUntil?.(null);
                const target = DEFAULT_ROUTE_BY_ROLE[result.user?.role] || "/patients";
                navigate(target, { replace: true });
            } else {
                setError(result.error);
                setLockoutUntil?.(result.lockoutUntilMs ?? null);
            }
        },
        [login, navigate],
    );

    return { submitLogin };
};
