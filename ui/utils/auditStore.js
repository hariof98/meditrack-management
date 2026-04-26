import { SESSION_KEY } from "../context/dummyData";

const STORAGE_KEY = "meditrack_audit_v1";
const MAX_ENTRIES = 500;

export const getSessionActor = () => {
    try {
        const raw = sessionStorage.getItem(SESSION_KEY);
        const parsed = JSON.parse(raw);

        return parsed?.username ?? "system";
    } catch {
        return "system";
    }
};

export const appendAuditWithActor = (action, detail) =>
    appendAuditEntry({ action, actor: getSessionActor(), detail });

const load = () => {
    try {
        const raw = localStorage.getItem(STORAGE_KEY);

        if (!raw) {
            return [];
        }

        const parsed = JSON.parse(raw);

        return Array.isArray(parsed) ? parsed : [];
    } catch {
        return [];
    }
};

const persist = (entries) => {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(entries));
};

// append one audit row (newest first after insert)
export const appendAuditEntry = ({ action, actor, detail }) => {
    const row = {
        id: `${Date.now()}-${Math.random().toString(36).slice(2, 9)}`,
        at: new Date().toISOString(),
        action: String(action ?? ""),
        actor: String(actor ?? "unknown"),
        detail: String(detail ?? ""),
    };

    const next = [row, ...load()].slice(0, MAX_ENTRIES);
    persist(next);

    return row;
};

export const readAuditEntries = () => load();
