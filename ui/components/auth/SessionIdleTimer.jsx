import React, { useEffect, useRef } from "react";
import { appendAuditWithActor } from "../../utils/auditStore";
import { useAuth } from "../../custom-hooks/useAuth";

const IDLE_MS = 15 * 60 * 1000;

const SessionIdleTimer = () => {
    const { user, logout } = useAuth();
    const logoutRef = useRef(logout);

    logoutRef.current = logout;

    useEffect(() => {
        if (!user) {
            return undefined;
        }

        let timer;

        const reset = () => {
            clearTimeout(timer);
            timer = setTimeout(() => {
                appendAuditWithActor("session_timeout", "idle 15m");
                logoutRef.current();
            }, IDLE_MS);
        };

        reset();

        const events = ["mousedown", "keydown", "scroll", "touchstart", "click"];

        events.forEach((eventName) => window.addEventListener(eventName, reset));

        return () => {
            clearTimeout(timer);
            events.forEach((eventName) => window.removeEventListener(eventName, reset));
        };
    }, [user]);

    return null;
};

export default SessionIdleTimer;
