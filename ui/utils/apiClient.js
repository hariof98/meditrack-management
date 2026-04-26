import { API_BASE } from "./apiConfig";
import { clearAuth, getToken } from "./authStorage";

export const unwrapData = (json) => {
    if (json && Object.prototype.hasOwnProperty.call(json, "data")) {
        return json.data;
    }

    return json;
};

export const apiFetch = async (path, options = {}) => {
    const url = `${API_BASE}${path}`;
    const headers = { ...(options.headers || {}) };

    if (options.body != null && !headers["Content-Type"]) {
        headers["Content-Type"] = "application/json";
    }

    const token = getToken();

    if (token) {
        headers.Authorization = `Bearer ${token}`;
    }

    const res = await fetch(url, { ...options, headers });

    if (res.status === 401) {
        clearAuth();
    }

    const text = await res.text();
    let json = null;

    try {
        json = text ? JSON.parse(text) : null;
    } catch {
        json = null;
    }

    if (!res.ok) {
        const msg = json?.message || res.statusText || "Request failed";
        const err = new Error(msg);
        err.status = res.status;
        err.body = json;
        throw err;
    }

    return json;
};
