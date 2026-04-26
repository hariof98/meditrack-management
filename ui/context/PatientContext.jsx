import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { appendAuditWithActor } from "../utils/auditStore";
import { apiFetch, unwrapData } from "../utils/apiClient";
import { useAuth } from "../custom-hooks/useAuth";
import { validatePatientApiCreate, validatePatientApiUpdate } from "../utils/patientValidation";

const PatientContext = createContext(null);

const parseListField = (value) =>
    String(value ?? "")
        .split(/\r?\n|,/)
        .map((entry) => entry.trim())
        .filter(Boolean);

const mapPatient = (p) => {
    const dob = p.dateOfBirth ? String(p.dateOfBirth) : "";

    return {
        id: p.patientId,
        patientId: p.patientId,
        firstName: p.firstName,
        lastName: p.lastName,
        dateOfBirth: dob,
        gender: p.gender || "—",
        phone: p.phoneNumber || "",
        email: p.email || "",
        address: p.address || "",
        ppsNumber: p.ppsNumber || "",
        isActive: true,
        allowSoftDelete: false,
        allergies: (p.allergies || []).filter(Boolean),
        currentMedicalIssues: (p.currentMedicalIssues || []).filter(Boolean),
        activeMedications: (p.activeMedications || []).filter(Boolean),
        bloodGroup: p.bloodGroup,
        createdAt: new Date().toISOString(),
    };
};

export const PatientProvider = ({ children }) => {
    const { user } = useAuth();
    const [patients, setPatients] = useState([]);
    const [loading, setLoading] = useState(false);

    const refreshPatients = useCallback(async () => {
        if (!user || !["DOCTOR", "NURSE"].includes(user.role)) {
            setPatients([]);

            return;
        }

        setLoading(true);

        try {
            const res = await apiFetch("/api/patients");
            const list = unwrapData(res) || [];

            setPatients(list.map(mapPatient));
        } catch {
            setPatients([]);
        } finally {
            setLoading(false);
        }
    }, [user]);

    useEffect(() => {
        refreshPatients();
    }, [refreshPatients]);

    const getPatient = useCallback(
        (id) => {
            const sid = String(id);

            return patients.find((patient) => String(patient.id) === sid) ?? null;
        },
        [patients],
    );

    const searchPatients = useCallback(
        (query) => {
            const normalizedQuery = String(query ?? "").trim().toLowerCase();

            if (!normalizedQuery) {
                return patients;
            }

            return patients.filter((patient) => {
                const idMatch = String(patient.id).toLowerCase() === normalizedQuery;
                const nameMatch = `${patient.firstName} ${patient.lastName}`.toLowerCase().includes(normalizedQuery);
                const ppsMatch = String(patient.ppsNumber ?? "").toLowerCase().includes(normalizedQuery);

                return idMatch || nameMatch || ppsMatch;
            });
        },
        [patients],
    );

    const createPatient = useCallback(
        async (fields) => {
            const validation = validatePatientApiCreate(fields);

            if (!validation.ok) {
                return { ok: false, errors: validation.errors };
            }

            const { normalized } = validation;
            const canEditClinicalFields = user?.role === "DOCTOR";

            const body = {
                firstName: normalized.firstName,
                lastName: normalized.lastName,
                dateOfBirth: normalized.dateOfBirth,
                gender: normalized.gender,
                bloodGroup: "O_POSITIVE",
                phoneNumber: normalized.phone,
                email: normalized.email,
                address: normalized.address,
                ppsNumber: normalized.ppsNumber,
                allergies: canEditClinicalFields ? parseListField(fields.allergies) : [],
                currentMedicalIssues: canEditClinicalFields ? parseListField(fields.currentMedicalIssues) : [],
                activeMedications: canEditClinicalFields ? parseListField(fields.activeMedications) : [],
            };

            try {
                const res = await apiFetch("/api/patients", {
                    method: "POST",
                    body: JSON.stringify(body),
                });
                const created = unwrapData(res);

                await refreshPatients();

                const patient = mapPatient({
                    patientId: created.patientId,
                    firstName: created.firstName,
                    lastName: created.lastName,
                    dateOfBirth: created.dateOfBirth,
                    gender: body.gender,
                    phoneNumber: body.phoneNumber,
                    email: body.email,
                    address: body.address,
                    ppsNumber: body.ppsNumber,
                    allergies: body.allergies,
                    currentMedicalIssues: body.currentMedicalIssues,
                    activeMedications: body.activeMedications,
                });

                appendAuditWithActor("patient_register", `patient id ${patient.id}`);

                return { ok: true, patient };
            } catch (e) {
                return { ok: false, message: e.message || "Could not create patient" };
            }
        },
        [refreshPatients, user],
    );

    const updatePatient = useCallback(
        async (id, fields) => {
            const validation = validatePatientApiUpdate(fields);

            if (!validation.ok) {
                return { ok: false, errors: validation.errors };
            }

            const { normalized } = validation;
            const pid = String(id);
            const canEditClinicalFields = user?.role === "DOCTOR";

            const body = {
                firstName: normalized.firstName,
                lastName: normalized.lastName,
                dateOfBirth: normalized.dateOfBirth,
                gender: normalized.gender,
                phoneNumber: normalized.phone,
                email: normalized.email,
                address: normalized.address,
                ppsNumber: normalized.ppsNumber,
            };

            if (canEditClinicalFields) {
                body.allergies = parseListField(fields.allergies);
                body.currentMedicalIssues = parseListField(fields.currentMedicalIssues);
                body.activeMedications = parseListField(fields.activeMedications);
            }

            try {
                const res = await apiFetch(`/api/patients/${encodeURIComponent(pid)}`, {
                    method: "PATCH",
                    body: JSON.stringify(body),
                });
                const updated = unwrapData(res);

                if (!updated) {
                    return { ok: false, message: "Update failed" };
                }

                await refreshPatients();
                appendAuditWithActor("patient_update", `patient id ${pid}`);

                return { ok: true };
            } catch (e) {
                return { ok: false, message: e.message || "Could not update patient" };
            }
        },
        [refreshPatients, user],
    );

    const setPatientActive = useCallback(() => ({ ok: false, message: "Not supported for server-backed patient records" }), []);

    const value = useMemo(
        () => ({
            patients,
            loading,
            refreshPatients,
            getPatient,
            searchPatients,
            createPatient,
            updatePatient,
            setPatientActive,
        }),
        [patients, loading, refreshPatients, getPatient, searchPatients, createPatient, updatePatient, setPatientActive],
    );

    return <PatientContext.Provider value={value}>{children}</PatientContext.Provider>;
};

export const usePatients = () => {
    const ctx = useContext(PatientContext);

    if (!ctx) {
        throw new Error("usePatients must be used within PatientProvider");
    }

    return ctx;
};
