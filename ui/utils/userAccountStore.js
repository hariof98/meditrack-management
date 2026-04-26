import { DEMO_USERS } from "../context/dummyData";

const STORAGE_KEY = "meditrack_user_accounts_v1";

const defaultRaw = () => ({ extras: [], overrides: {} });

const loadRaw = () => {
    try {
        const raw = localStorage.getItem(STORAGE_KEY);

        if (!raw) {
            return defaultRaw();
        }

        const parsed = JSON.parse(raw);

        if (!parsed || typeof parsed !== "object") {
            return defaultRaw();
        }

        return {
            extras: Array.isArray(parsed.extras) ? parsed.extras : [],
            overrides: parsed.overrides && typeof parsed.overrides === "object" ? parsed.overrides : {},
        };
    } catch {
        return defaultRaw();
    }
};

const persistRaw = (data) => {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(data));
};

// merged account for login (demo + extras + overrides)
export const getLoginAccount = (username) => {
    const key = String(username).trim().toLowerCase();
    const raw = loadRaw();
    const demo = DEMO_USERS[key];
    const extra = raw.extras.find((row) => row.username === key);
    const override = raw.overrides[key] || {};
    const base = extra || (demo ? { username: key, password: demo.password, role: demo.role, displayName: demo.displayName, disabled: false } : null);

    if (!base) {
        return null;
    }

    return {
        username: key,
        password: override.password != null ? override.password : base.password,
        role: override.role != null ? override.role : base.role,
        displayName: override.displayName != null ? override.displayName : base.displayName,
        disabled: override.disabled != null ? override.disabled : base.disabled === true,
    };
};

// all accounts for admin table (built-in + extras, one row per username)
export const listAccountsForAdmin = () => {
    const raw = loadRaw();
    const seen = new Set();
    const rows = [];

    for (const key of Object.keys(DEMO_USERS)) {
        seen.add(key);
        const acc = getLoginAccount(key);

        rows.push({
            username: key,
            role: acc.role,
            displayName: acc.displayName,
            disabled: acc.disabled,
            isBuiltIn: true,
        });
    }

    for (const row of raw.extras) {
        const key = row.username;

        if (seen.has(key)) {
            continue;
        }

        seen.add(key);
        const acc = getLoginAccount(key);

        rows.push({
            username: key,
            role: acc.role,
            displayName: acc.displayName,
            disabled: acc.disabled,
            isBuiltIn: false,
        });
    }

    return rows.sort((first, second) => first.username.localeCompare(second.username));
};

export const addExtraUser = ({ username, password, role, displayName }) => {
    const key = String(username).trim().toLowerCase();

    if (!key || !password || !role || !displayName?.trim()) {
        return { ok: false, message: "All fields are required" };
    }

    if (DEMO_USERS[key]) {
        return { ok: false, message: "Username already exists" };
    }

    const rawCheck = loadRaw();

    if (rawCheck.extras.some((row) => row.username === key)) {
        return { ok: false, message: "Username already exists" };
    }

    const raw = loadRaw();
    raw.extras.push({
        username: key,
        password,
        role,
        displayName: displayName.trim(),
        disabled: false,
    });
    persistRaw(raw);

    return { ok: true };
};

export const setAccountOverride = (username, patch) => {
    const key = String(username).trim().toLowerCase();
    const raw = loadRaw();

    raw.overrides[key] = { ...(raw.overrides[key] || {}), ...patch };
    persistRaw(raw);

    return { ok: true };
};

export const setUserDisabled = (username, disabled) => setAccountOverride(username, { disabled });

export const setUserRole = (username, role) => {
    if (!["ADMIN", "DOCTOR", "NURSE"].includes(role)) {
        return { ok: false, message: "Invalid role" };
    }

    return setAccountOverride(username, { role });
};

export const setUserPassword = (username, password) => {
    if (!String(password).trim()) {
        return { ok: false, message: "Password required" };
    }

    return setAccountOverride(username, { password: String(password) });
};

export const setUserDisplayName = (username, displayName) => {
    if (!String(displayName ?? "").trim()) {
        return { ok: false, message: "Display name required" };
    }

    return setAccountOverride(username, { displayName: String(displayName).trim() });
};
