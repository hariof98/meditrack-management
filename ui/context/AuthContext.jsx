import React, { createContext, useCallback, useEffect, useMemo, useState } from "react";
import { apiFetch, unwrapData } from "../utils/apiClient";
import { clearAuth, getStoredUser, getToken, setStoredUser, setToken } from "../utils/authStorage";

export const AuthContext = createContext(null);

const pickPrimaryRole = (roles) => {
    const upper = (roles || []).map((r) => String(r).toUpperCase().replace(/^ROLE_/, ""));

    if (upper.includes("ADMIN")) {
        return "ADMIN";
    }

    if (upper.includes("DOCTOR")) {
        return "DOCTOR";
    }

    if (upper.includes("NURSE")) {
        return "NURSE";
    }

    return upper[0] ?? null;
};

const mapMeToUser = (me) => {
    const roles = (me.roles || []).map((r) => String(r).toUpperCase().replace(/^ROLE_/, ""));

    return {
        username: me.email,
        email: me.email,
        userId: me.userId,
        displayName: me.displayName,
        roles,
        role: pickPrimaryRole(roles),
    };
};

export const AuthProvider = ({ children }) => {
    const [user, setUser] = useState(() => getStoredUser());

    useEffect(() => {
        const token = getToken();

        if (!token) {
            return undefined;
        }

        let cancelled = false;

        (async () => {
            try {
                const res = await apiFetch("/api/auth/me");
                const me = unwrapData(res);

                if (!me?.email) {
                    throw new Error("Invalid session");
                }

                const next = mapMeToUser(me);

                if (!cancelled) {
                    setStoredUser(next);
                    setUser(next);
                }
            } catch {
                if (!cancelled) {
                    clearAuth();
                    setUser(null);
                }
            }
        })();

        return () => {
            cancelled = true;
        };
    }, []);

    const login = useCallback(async (email, password) => {
        const key = String(email).trim().toLowerCase();

        try {
            const res = await apiFetch("/api/auth/login", {
                method: "POST",
                body: JSON.stringify({ email: key, password }),
            });
            const data = unwrapData(res);
            const authToken = data?.authToken;

            if (!authToken) {
                return { ok: false, error: "Invalid response from server" };
            }

            setToken(authToken);

            const meRes = await apiFetch("/api/auth/me");
            const me = unwrapData(meRes);

            if (!me?.email) {
                clearAuth();

                return { ok: false, error: "Could not load profile" };
            }

            const next = mapMeToUser(me);

            setStoredUser(next);
            setUser(next);

            return { ok: true };
        } catch (e) {
            clearAuth();
            setUser(null);

            return {
                ok: false,
                error: e.message || "Invalid email or password",
            };
        }
    }, []);

    const logout = useCallback(() => {
        (async () => {
            try {
                await apiFetch("/api/auth/logout", { method: "POST" });
            } catch {
                // still clear local session
            }

            clearAuth();
            setUser(null);
        })();
    }, []);

    const value = useMemo(() => ({ user, login, logout }), [user, login, logout]);

    return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
};
