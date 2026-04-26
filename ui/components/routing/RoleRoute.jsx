import React from "react";
import { Navigate } from "react-router";
import { useRoleGate } from "../../custom-hooks/useRoleGate";

const RoleRoute = ({ allowedRoles, children }) => {
    const { redirectTo } = useRoleGate(allowedRoles);

    if (redirectTo) {
        return <Navigate to={redirectTo} replace />;
    }

    return children;
};

export default RoleRoute;
