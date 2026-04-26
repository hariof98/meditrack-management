import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { apiFetch, unwrapData } from "../utils/apiClient";
import { findDrugInteractions, hasActiveDuplicateMedicine, isHighSeverityInteraction } from "../utils/drugInteractionCheck";
import { useAuth } from "../custom-hooks/useAuth";
import { usePatients } from "./PatientContext";

const PrescriptionContext = createContext(null);

const DOSAGE_RE = /^[1-9]\d*(\s*mg)?$/i;
const FREQUENCY_RE = /^[1-9]\d*$/;

const normalizeDosage = (value) => {
    const trimmed = String(value ?? "").trim();

    if (!trimmed) {
        return "";
    }

    return /mg$/i.test(trimmed) ? trimmed.replace(/\s*mg$/i, " mg") : `${trimmed} mg`;
};

// end date as yyyy-mm-dd (inclusive of therapy days)
export const computeEndDateString = (prescribedAtIso, durationDays) => {
    const startDate = new Date(prescribedAtIso);

    startDate.setDate(startDate.getDate() + Math.max(0, Number(durationDays) - 1));

    return startDate.toISOString().slice(0, 10);
};

const todayDateString = () => new Date().toISOString().slice(0, 10);

const mapApiPrescription = (p) => {
    const prescribedAt = p.prescribedAt ? new Date(p.prescribedAt).toISOString() : new Date().toISOString();
    const endDate = computeEndDateString(prescribedAt, p.durationDays);

    return {
        id: p.prescriptionId,
        patientId: p.patientId,
        visitId: p.visitId,
        medicineName: p.drugName,
        dosage: normalizeDosage(p.dosage),
        frequency: p.frequency,
        durationDays: p.durationDays,
        notes: p.instructions || "",
        prescribedAt,
        endDate,
        discontinued: p.status === "DISCONTINUED",
        status: p.status,
        doctorName: p.doctorId,
        doctorUsername: p.doctorId,
        discontinuedAt: p.discontinuedAt ? new Date(p.discontinuedAt).toISOString() : null,
        discontinueReason: p.discontinueReason || "",
    };
};

// active | expired | discontinued
export const getPrescriptionStatus = (prescription) => {
    if (prescription.discontinued || prescription.status === "DISCONTINUED") {
        return "discontinued";
    }

    const end = prescription.endDate || computeEndDateString(prescription.prescribedAt, prescription.durationDays);

    if (todayDateString() > end) {
        return "expired";
    }

    return "active";
};

export const remainingDays = (prescription) => {
    if (prescription.discontinued || prescription.status === "DISCONTINUED") {
        return 0;
    }

    const end = prescription.endDate || computeEndDateString(prescription.prescribedAt, prescription.durationDays);
    const today = todayDateString();

    if (today > end) {
        return 0;
    }

    const todayAtNoon = new Date(`${today}T12:00:00`);
    const endAtNoon = new Date(`${end}T12:00:00`);

    return Math.round((endAtNoon - todayAtNoon) / (1000 * 60 * 60 * 24)) + 1;
};

export const PrescriptionProvider = ({ children }) => {
    const { user } = useAuth();
    const { patients } = usePatients();
    const [allPrescriptions, setAllPrescriptions] = useState([]);

    const refreshAllPrescriptions = useCallback(async () => {
        if (!user) {
            setAllPrescriptions([]);

            return;
        }

        if (!patients.length) {
            setAllPrescriptions([]);

            return;
        }

        try {
            const nested = await Promise.all(
                patients.map((p) =>
                    apiFetch(`/api/patients/${encodeURIComponent(p.id)}/prescriptions`)
                        .then((r) => unwrapData(r) || [])
                        .catch(() => []),
                ),
            );

            setAllPrescriptions(nested.flat().map(mapApiPrescription));
        } catch {
            setAllPrescriptions([]);
        }
    }, [user, patients]);

    useEffect(() => {
        refreshAllPrescriptions();
    }, [refreshAllPrescriptions]);

    const fetchPrescriptionById = useCallback(async (id) => {
        const res = await apiFetch(`/api/prescriptions/${encodeURIComponent(id)}`);
        const p = unwrapData(res);

        return p ? mapApiPrescription(p) : null;
    }, []);

    const getPrescription = useCallback(
        (id) => allPrescriptions.find((prescription) => String(prescription.id) === String(id)) ?? null,
        [allPrescriptions],
    );

    const getPrescriptionsByPatient = useCallback(
        (patientId) =>
            allPrescriptions
                .filter((prescription) => String(prescription.patientId) === String(patientId))
                .sort((first, second) => String(second.prescribedAt).localeCompare(String(first.prescribedAt))),
        [allPrescriptions],
    );

    const getActiveMedicationNamesForPatient = useCallback(
        (patientId) => {
            const patient = patients.find((candidate) => String(candidate.id) === String(patientId));
            const activePrescriptionNames = allPrescriptions
                .filter((prescription) => String(prescription.patientId) === String(patientId))
                .filter((prescription) => getPrescriptionStatus(prescription) === "active")
                .map((prescription) => prescription.medicineName)
                .filter(Boolean);

            return [...new Set([...(patient?.activeMedications || []).filter(Boolean), ...activePrescriptionNames])];
        },
        [allPrescriptions, patients],
    );

    const getAllPrescriptionsSorted = useCallback(
        () => [...allPrescriptions].sort((first, second) => String(second.prescribedAt).localeCompare(String(first.prescribedAt))),
        [allPrescriptions],
    );

    const createPrescription = useCallback(
        async (fields) => {
            const medicineName = String(fields.medicineName ?? "").trim();
            const dosage = String(fields.dosage ?? "").trim();
            const frequency = String(fields.frequency ?? "").trim();
            const durationDays = Number(fields.durationDays);
            const notes = String(fields.notes ?? "").trim();
            const overrideReason = String(fields.overrideReason ?? "").trim();
            const patientId = String(fields.patientId ?? "");
            const visitId = String(fields.visitId ?? "").trim();

            if (!medicineName || !dosage || !frequency) {
                return { ok: false, message: "Medicine name, dosage, and frequency are required" };
            }

            if (!DOSAGE_RE.test(dosage)) {
                return { ok: false, message: "Dosage must be a positive value, for example 1 or 1mg" };
            }

            if (!FREQUENCY_RE.test(frequency)) {
                return { ok: false, message: "Frequency must be a positive whole number" };
            }

            if (!Number.isFinite(durationDays) || durationDays < 1) {
                return { ok: false, message: "Duration must be greater than 0 days" };
            }

            if (!patientId) {
                return { ok: false, message: "Select a patient" };
            }

            if (!visitId) {
                return { ok: false, message: "Select a visit for this prescription" };
            }

            const activeMedicineNames = getActiveMedicationNamesForPatient(patientId);

            if (hasActiveDuplicateMedicine(medicineName, activeMedicineNames)) {
                return { ok: false, message: "Prescription blocked: an active prescription already exists for this medication." };
            }

            const interactions = findDrugInteractions(medicineName, activeMedicineNames);
            const hasHighSeverityInteraction = interactions.some((row) => isHighSeverityInteraction(row.severity));

            if (hasHighSeverityInteraction) {
                const others = interactions.map((row) => row.otherMedicine).join(", ");

                return {
                    ok: false,
                    message: `Prescription blocked: high-severity drug interaction detected with ${others}.`,
                };
            }

            if (interactions.length > 0 && !overrideReason) {
                const others = interactions.map((row) => row.otherMedicine).join(", ");

                return {
                    ok: false,
                    message: `Warning: mild drug interaction detected with ${others}. Provide an override reason to continue.`,
                };
            }

            try {
                await apiFetch(`/api/visits/${encodeURIComponent(visitId)}/prescriptions`, {
                    method: "POST",
                    body: JSON.stringify({
                        drugName: medicineName,
                        dosage: normalizeDosage(dosage),
                        frequency,
                        durationDays,
                        instructions: notes,
                        overrideReason,
                    }),
                });

                await refreshAllPrescriptions();

                return { ok: true };
            } catch (e) {
                return { ok: false, message: e.message || "Could not create prescription" };
            }
        },
        [getActiveMedicationNamesForPatient, refreshAllPrescriptions],
    );

    const discontinuePrescription = useCallback(
        async (prescriptionId, reason) => {
            const id = Number(prescriptionId);
            const existing = allPrescriptions.find((prescription) => prescription.id === id);

            if (!existing) {
                return { ok: false, message: "Prescription not found" };
            }

            if (existing.discontinued) {
                return { ok: false, message: "Already discontinued" };
            }

            const canDiscontinue =
                user?.role === "ADMIN" || (user?.role === "DOCTOR" && existing.doctorUsername === user.userId);

            if (!canDiscontinue) {
                return { ok: false, message: "You are not allowed to discontinue this prescription" };
            }

            const trimmedReason = String(reason ?? "").trim();

            if (!trimmedReason) {
                return { ok: false, message: "Select a reason" };
            }

            try {
                await apiFetch(`/api/prescriptions/${encodeURIComponent(id)}/discontinue`, {
                    method: "PATCH",
                    body: JSON.stringify({
                        reason: trimmedReason,
                    }),
                });

                await refreshAllPrescriptions();

                return { ok: true };
            } catch (e) {
                return { ok: false, message: e.message || "Could not discontinue" };
            }
        },
        [allPrescriptions, refreshAllPrescriptions, user],
    );

    const value = useMemo(
        () => ({
            prescriptions: allPrescriptions,
            getPrescription,
            getPrescriptionsByPatient,
            getActiveMedicationNamesForPatient,
            getAllPrescriptionsSorted,
            createPrescription,
            discontinuePrescription,
            fetchPrescriptionById,
            refreshAllPrescriptions,
        }),
        [
            allPrescriptions,
            getPrescription,
            getPrescriptionsByPatient,
            getActiveMedicationNamesForPatient,
            getAllPrescriptionsSorted,
            createPrescription,
            discontinuePrescription,
            fetchPrescriptionById,
            refreshAllPrescriptions,
        ],
    );

    return <PrescriptionContext.Provider value={value}>{children}</PrescriptionContext.Provider>;
};

export const usePrescriptions = () => {
    const ctx = useContext(PrescriptionContext);

    if (!ctx) {
        throw new Error("usePrescriptions must be used within PrescriptionProvider");
    }

    return ctx;
};
