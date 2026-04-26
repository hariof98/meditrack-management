import React from "react";
import { Navigate } from "react-router";
import { useRootRedirectTarget } from "../../custom-hooks/useRootRedirectTarget";

const RootRedirect = () => {
    const target = useRootRedirectTarget();

    return <Navigate to={target} replace />;
};

export default RootRedirect;
