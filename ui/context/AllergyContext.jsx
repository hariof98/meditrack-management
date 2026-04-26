import React, { createContext, useCallback, useContext, useMemo, useState } from "react";
import { appendAuditWithActor } from "../utils/auditStore";
import { apiFetch, unwrapData } from "../utils/apiClient";
import { usePatients } from "./PatientContext";

const AllergyContext = createContext(null);

export const AllergyProvider = ({ children }) => {
    const { refreshPatients } = usePatients();
    const [allergiesByPatient, setAllergiesByPatient] = useState({});

    const ensureAllergiesForPatient = useCallback(async (patientId) => {
        if (!patientId) {
            return;
        }

        try {
            const res = await apiFetch(`/api/patients/${encodeURIComponent(String(patientId))}/allergies`);
            const list = unwrapData(res) || [];

            setAllergiesByPatient((prev) => ({
                ...prev,
                [String(patientId)]: list,
            }));
        } catch {
            setAllergiesByPatient((prev) => ({
                ...prev,
                [String(patientId)]: [],
            }));
        }
    }, []);

    const getAllergiesByPatient = useCallback(
        (patientId) => allergiesByPatient[String(patientId)] || [],
        [allergiesByPatient],
    );

    const addAllergy = useCallback(
        async (fields, { displayName, username }) => {
            const substance = String(fields.substance ?? "").trim();
            const reaction = String(fields.reaction ?? "").trim();
            const severity = String(fields.severity ?? "").trim();
            const notes = String(fields.notes ?? "").trim();
            const patientId = String(fields.patientId ?? "").trim();

            if (!substance) {
                return { ok: false, message: "Substance or drug name is required" };
            }

            if (!patientId) {
                return { ok: false, message: "Invalid patient" };
            }

            try {
                const res = await apiFetch(`/api/patients/${encodeURIComponent(patientId)}/allergies`, {
                    method: "POST",
                    body: JSON.stringify({
                        substance,
                        reaction,
                        severity: severity || "unknown",
                        notes,
                        recordedByName: displayName || username || "Unknown",
                        recordedByUsername: username || "",
                    }),
                });
                const allergy = unwrapData(res);

                setAllergiesByPatient((prev) => ({
                    ...prev,
                    [patientId]: [allergy, ...(prev[patientId] || [])],
                }));
                await refreshPatients();
                appendAuditWithActor("allergy_add", `patient ${patientId} ${substance}`);

                return { ok: true, allergy };
            } catch (e) {
                return { ok: false, message: e.message || "Could not save allergy" };
            }
        },
        [refreshPatients],
    );

    const deleteAllergy = useCallback(
        async (allergyId, patientId) => {
            const id = Number(allergyId);
            const normalizedPatientId = String(patientId ?? "").trim();

            if (!id || !normalizedPatientId) {
                return { ok: false, message: "Invalid allergy" };
            }

            try {
                await apiFetch(`/api/patients/${encodeURIComponent(normalizedPatientId)}/allergies/${encodeURIComponent(id)}`, {
                    method: "DELETE",
                });
                setAllergiesByPatient((prev) => ({
                    ...prev,
                    [normalizedPatientId]: (prev[normalizedPatientId] || []).filter((row) => Number(row.id) !== id),
                }));
                await refreshPatients();
                appendAuditWithActor("allergy_remove", `allergy id ${id}`);

                return { ok: true };
            } catch (e) {
                return { ok: false, message: e.message || "Could not remove allergy" };
            }
        },
        [refreshPatients],
    );

    const value = useMemo(
        () => ({
            allergiesByPatient,
            getAllergiesByPatient,
            ensureAllergiesForPatient,
            addAllergy,
            deleteAllergy,
        }),
        [allergiesByPatient, getAllergiesByPatient, ensureAllergiesForPatient, addAllergy, deleteAllergy]
    );

    return <AllergyContext.Provider value={value}>{children}</AllergyContext.Provider>;
};

export const useAllergies = () => {
    const ctx = useContext(AllergyContext);

    if (!ctx) {
        throw new Error("useAllergies must be used within AllergyProvider");
    }

    return ctx;
};
