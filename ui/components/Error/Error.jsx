import React from "react";
import { Link, useLocation } from "react-router";

const Error = () => {
    const { pathname } = useLocation();

    return (
        <div className="not-found">
            <h1 className="not-found-title">Page not found</h1>
            <p className="muted">There is no page at: {pathname}</p>

            <p className="muted small">
                <Link to="/">App root</Link>
            </p>
        </div>
    );
};

export default Error;
