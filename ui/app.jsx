import React from "react";
import ReactDOM from "react-dom/client";
import { createBrowserRouter, Outlet, RouterProvider } from "react-router";
import { AuthProvider } from "./context/AuthContext";
import { PatientProvider } from "./context/PatientContext";
import { VisitProvider } from "./context/VisitContext";
import { AllergyProvider } from "./context/AllergyContext";
import { PrescriptionProvider } from "./context/PrescriptionContext";
import Login from "./components/auth/Login";
import DashboardHome from "./components/Dashboard/DashboardHome";
import DashboardLayout from "./components/Dashboard/DashboardLayout";
import Error from "./components/Error/Error";
import PatientCreatePage from "./components/patients/PatientCreatePage";
import PatientEditPage from "./components/patients/PatientEditPage";
import PatientListPage from "./components/patients/PatientListPage";
import PatientProfilePage from "./components/patients/PatientProfilePage";
import ProtectedRoute from "./components/routing/ProtectedRoute";
import RoleRoute from "./components/routing/RoleRoute";
import RootRedirect from "./components/routing/RootRedirect";
import AuditLogPage from "./components/admin/AuditLogPage";
import UserManagementPage from "./components/admin/UserManagementPage";
import VisitCreatePage from "./components/visits/VisitCreatePage";
import VisitsListPage from "./components/visits/VisitsListPage";
import PrescriptionCreatePage from "./components/prescriptions/PrescriptionCreatePage";
import PrescriptionsListPage from "./components/prescriptions/PrescriptionsListPage";

const RootLayout = () => {
    return (
        <div className="container">
            <Outlet />
        </div>
    );
};

const routes = createBrowserRouter([
    {
        path: "/",
        element: <RootLayout />,
        errorElement: <Error />,
        children: [
            {
                index: true,
                element: <RootRedirect />,
            },
            {
                path: "login",
                element: <Login />,
            },
            {
                element: (
                    <ProtectedRoute>
                        <DashboardLayout />
                    </ProtectedRoute>
                ),
                children: [
                    {
                        path: "dashboard",
                        element: <DashboardHome />,
                    },
                    {
                        path: "patients",
                        element: (
                            <RoleRoute allowedRoles={["NURSE", "DOCTOR"]}>
                                <Outlet />
                            </RoleRoute>
                        ),
                        children: [
                            {
                                index: true,
                                element: <PatientListPage />,
                            },
                            {
                                path: "new",
                                element: (
                                    <RoleRoute allowedRoles={["NURSE"]}>
                                        <PatientCreatePage />
                                    </RoleRoute>
                                ),
                            },
                            {
                                path: ":id/edit",
                                element: (
                                    <RoleRoute allowedRoles={["NURSE", "DOCTOR"]}>
                                        <PatientEditPage />
                                    </RoleRoute>
                                ),
                            },
                            {
                                path: ":id",
                                element: <Outlet />,
                                children: [
                                    {
                                        index: true,
                                        element: <PatientProfilePage />,
                                    },
                                    {
                                        path: "visits/new",
                                        element: (
                                            <RoleRoute allowedRoles={["NURSE", "DOCTOR"]}>
                                                <VisitCreatePage />
                                            </RoleRoute>
                                        ),
                                    },
                                ],
                            },
                        ],
                    },
                    {
                        path: "visits",
                        element: (
                            <RoleRoute allowedRoles={["DOCTOR", "NURSE"]}>
                                <VisitsListPage />
                            </RoleRoute>
                        ),
                    },
                    {
                        path: "prescriptions",
                        element: (
                            <RoleRoute allowedRoles={["DOCTOR", "NURSE", "ADMIN"]}>
                                <Outlet />
                            </RoleRoute>
                        ),
                        children: [
                            {
                                index: true,
                                element: <PrescriptionsListPage />,
                            },
                            {
                                path: "new",
                                element: (
                                    <RoleRoute allowedRoles={["DOCTOR"]}>
                                        <PrescriptionCreatePage />
                                    </RoleRoute>
                                ),
                            },
                        ],
                    },
                    {
                        path: "users",
                        element: (
                            <RoleRoute allowedRoles={["ADMIN"]}>
                                <UserManagementPage />
                            </RoleRoute>
                        ),
                    },
                    {
                        path: "audit",
                        element: (
                            <RoleRoute allowedRoles={["ADMIN"]}>
                                <AuditLogPage />
                            </RoleRoute>
                        ),
                    },
                ],
            },
        ],
    },
]);

const root = ReactDOM.createRoot(document.getElementById("root"));

root.render(
    <AuthProvider>
        <PatientProvider>
            <VisitProvider>
                <AllergyProvider>
                    <PrescriptionProvider>
                        <RouterProvider
                            router={routes}
                            future={{
                                v7_startTransition: true,
                                v7_relativeSplatPath: true,
                            }}
                        />
                    </PrescriptionProvider>
                </AllergyProvider>
            </VisitProvider>
        </PatientProvider>
    </AuthProvider>
);
