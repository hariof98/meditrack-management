import React from "react";
import { Navigate } from "react-router";
import { useRequireAuth } from "../../custom-hooks/useRequireAuth";

const ProtectedRoute = ({ children }) => {
    const { unauthenticatedRedirect } = useRequireAuth();

    if (unauthenticatedRedirect) {
        return <Navigate to={unauthenticatedRedirect.to} replace state={unauthenticatedRedirect.state} />;
    }

    return children;
};

export default ProtectedRoute;
