import React, { useEffect, useState } from "react";
import { Navigate } from "react-router";
import { DEFAULT_ROUTE_BY_ROLE } from "../../context/dummyData";
import { useAuth } from "../../custom-hooks/useAuth";
import { useLoginSubmit } from "../../custom-hooks/useLoginSubmit";

const Login = () => {
    const { user } = useAuth();
    const { submitLogin } = useLoginSubmit();
    const [username, setUsername] = useState("");
    const [password, setPassword] = useState("");
    const [error, setError] = useState(null);
    const [lockoutUntil, setLockoutUntil] = useState(null);

    useEffect(() => {
        if (!lockoutUntil) {
            return undefined;
        }

        const tick = () => {
            const left = lockoutUntil - Date.now();

            if (left <= 0) {
                setLockoutUntil(null);
                setError(null);

                return;
            }

            setError(`Account locked. Try again in ${Math.ceil(left / 1000)}s.`);
        };

        tick();
        const intervalId = setInterval(tick, 1000);

        return () => clearInterval(intervalId);
    }, [lockoutUntil]);

    if (user) {
        return <Navigate to={DEFAULT_ROUTE_BY_ROLE[user.role] || "/patients"} replace />;
    }

    const handleSubmit = async (e) => {
        e.preventDefault();
        await submitLogin(username, password, setError, setLockoutUntil);
    };

    return (
        <div className="login">
            <h1 className="brand-wordmark brand-wordmark--login" aria-label="MediTrack">
                <span className="brand-wordmark__medi">Medi</span>
                <span className="brand-wordmark__track">Track</span>
            </h1>
            <p className="muted">Staff sign in</p>
            <form onSubmit={handleSubmit} noValidate>
                <label>
                    Email
                    <input
                        type="text"
                        value={username}
                        onChange={(e) => setUsername(e.target.value)}
                        autoComplete="username"
                    />
                </label>
                <label>
                    Password
                    <input
                        type="password"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        autoComplete="current-password"
                    />
                </label>
                {error && <p className="error">{error}</p>}
                <button type="submit">Log in</button>
            </form>
        </div>
    );
};

export default Login;
