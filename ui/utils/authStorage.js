const TOKEN_KEY = "meditrack_jwt";
const USER_KEY = "meditrack_user";

export const getToken = () => sessionStorage.getItem(TOKEN_KEY);

export const setToken = (token) => {
    sessionStorage.setItem(TOKEN_KEY, token);
};

export const getStoredUser = () => {
    try {
        const raw = sessionStorage.getItem(USER_KEY);

        if (!raw) {
            return null;
        }

        return JSON.parse(raw);
    } catch {
        return null;
    }
};

export const setStoredUser = (user) => {
    sessionStorage.setItem(USER_KEY, JSON.stringify(user));
};

export const clearAuth = () => {
    sessionStorage.removeItem(TOKEN_KEY);
    sessionStorage.removeItem(USER_KEY);
};
