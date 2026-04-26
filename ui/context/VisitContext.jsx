import React, { createContext, useCallback, useContext, useEffect, useMemo, useState } from "react";
import { apiFetch, unwrapData } from "../utils/apiClient";
import { useAuth } from "../custom-hooks/useAuth";
import { usePatients } from "./PatientContext";

const VisitContext = createContext(null);

const ACTIVE_VISIT_STATUSES = new Set(["SCHEDULED", "RESCHEDULED"]);

const startOfToday = () => {
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    return today;
};

const parseVisitDate = (value) => {
    const trimmed = String(value || "").slice(0, 10);

    if (!trimmed) {
        return null;
    }

    const parsed = new Date(`${trimmed}T00:00:00`);

    return Number.isNaN(parsed.getTime()) ? null : parsed;
};

export const isVisibleVisit = (visit) => {
    const status = String(visit?.status || "").toUpperCase();

    if (status === "SCHEDULED") {
        return true;
    }

    if (status !== "RESCHEDULED") {
        return false;
    }

    const visitDate = parseVisitDate(visit?.visitDate);

    return visitDate ? visitDate >= startOfToday() : false;
};

export const canManageUpcomingVisit = (visit) =>
    ACTIVE_VISIT_STATUSES.has(String(visit?.status || "").toUpperCase()) && isVisibleVisit(visit);

const mapVisit = (v) => {
    const rawNotes = v.notes || "";
    const cleanNotes = rawNotes.replace(/\n\nDiagnosis:\s*[\s\S]+$/, "").trim();

    return {
        id: v.visitId,
        visitId: v.visitId,
        patientId: v.patientId,
        visitDate: v.visitDateTime ? String(v.visitDateTime).slice(0, 10) : "",
        visitDateTime: v.visitDateTime || "",
        symptoms: v.reasonForVisit || "",
        notes: cleanNotes,
        status: v.status || "",
        doctorName: v.doctorId || "-",
        doctorUsername: v.doctorId || "",
        createdAt: v.createdAt ? new Date(v.createdAt).toISOString() : new Date().toISOString(),
    };
};

const sortVisitsDesc = (list) =>
    [...list].sort((first, second) => {
        const dateCompare = String(first.visitDate).localeCompare(String(second.visitDate));

        if (dateCompare !== 0) {
            return -dateCompare;
        }

        return String(second.createdAt).localeCompare(String(first.createdAt));
    });

export const VisitProvider = ({ children }) => {
    const { user } = useAuth();
    const { patients } = usePatients();
    const [visitByPatient, setVisitByPatient] = useState({});
    const [globalVisitList, setGlobalVisitList] = useState([]);

    const refreshGlobalVisitList = useCallback(async () => {
        if (!user) {
            setGlobalVisitList([]);

            return;
        }

        if (user.role === "DOCTOR") {
            try {
                const res = await apiFetch("/api/visits/my");
                const list = unwrapData(res) || [];

                setGlobalVisitList(sortVisitsDesc(list.map(mapVisit)));
            } catch {
                setGlobalVisitList([]);
            }

            return;
        }

        if (user.role === "NURSE" && patients.length > 0) {
            try {
                const nested = await Promise.all(
                    patients.map((p) =>
                        apiFetch(`/api/patients/${encodeURIComponent(p.id)}/visits`)
                            .then((r) => unwrapData(r) || [])
                            .catch(() => []),
                    ),
                );

                setGlobalVisitList(sortVisitsDesc(nested.flat().map(mapVisit)));
            } catch {
                setGlobalVisitList([]);
            }

            return;
        }

        setGlobalVisitList([]);
    }, [user, patients]);

    useEffect(() => {
        refreshGlobalVisitList();
    }, [refreshGlobalVisitList]);

    const ensureVisitsForPatient = useCallback(
        async (patientId) => {
            if (!user || !patientId) {
                return;
            }

            try {
                const res = await apiFetch(`/api/patients/${encodeURIComponent(patientId)}/visits`);
                const list = unwrapData(res) || [];

                setVisitByPatient((prev) => ({
                    ...prev,
                    [String(patientId)]: sortVisitsDesc(list.map(mapVisit)),
                }));
            } catch {
                setVisitByPatient((prev) => ({
                    ...prev,
                    [String(patientId)]: [],
                }));
            }
        },
        [user],
    );

    const getVisitsByPatient = useCallback(
        (patientId) => (visitByPatient[String(patientId)] || []).filter(isVisibleVisit),
        [visitByPatient],
    );

    const getVisitHistoryByPatient = useCallback(
        (patientId) => visitByPatient[String(patientId)] || [],
        [visitByPatient],
    );

    const getAllVisitsSorted = useCallback(() => sortVisitsDesc(globalVisitList.filter(isVisibleVisit)), [globalVisitList]);

    const getVisit = useCallback(
        (visitId) => globalVisitList.find((v) => String(v.id) === String(visitId)) ?? null,
        [globalVisitList],
    );

    const createVisit = useCallback(
        async ({ patientId, visitDate, symptoms, notes, doctorId }) => {
            if (!user?.userId) {
                return { ok: false, message: "Missing user profile" };
            }

            if (!visitDate || !String(symptoms).trim()) {
                return { ok: false, message: "Visit date and symptoms are required" };
            }

            const assignedDoctorId =
                user.role === "DOCTOR"
                    ? String(user.userId).trim().toUpperCase()
                    : String(doctorId ?? "").trim().toUpperCase();

            if (!assignedDoctorId) {
                return { ok: false, message: "Assigned doctor ID is required" };
            }

            const visitDateTime = `${String(visitDate).slice(0, 10)}T12:00:00`;

            try {
                const res = await apiFetch(`/api/patients/${encodeURIComponent(String(patientId))}/visits`, {
                    method: "POST",
                    body: JSON.stringify({
                        patientId: String(patientId),
                        doctorId: assignedDoctorId,
                        visitDateTime,
                        reasonForVisit: String(symptoms).trim(),
                        notes: String(notes ?? "").trim(),
                        createdBy: user.userId,
                    }),
                });
                const created = unwrapData(res);

                await ensureVisitsForPatient(patientId);
                await refreshGlobalVisitList();

                return { ok: true, visit: created ? mapVisit(created) : null };
            } catch (e) {
                return { ok: false, message: e.message || "Could not save visit" };
            }
        },
        [user, ensureVisitsForPatient, refreshGlobalVisitList],
    );

    const cancelVisit = useCallback(
        async (visitId, patientId) => {
            try {
                const res = await apiFetch(`/api/visits/${encodeURIComponent(String(visitId))}/cancel`, {
                    method: "PATCH",
                });
                const updated = unwrapData(res);
                const nextPatientId = patientId || updated?.patientId;

                if (nextPatientId) {
                    await ensureVisitsForPatient(nextPatientId);
                }
                await refreshGlobalVisitList();

                return { ok: true, visit: updated ? mapVisit(updated) : null };
            } catch (e) {
                return { ok: false, message: e.message || "Could not cancel visit" };
            }
        },
        [ensureVisitsForPatient, refreshGlobalVisitList],
    );

    const rescheduleVisit = useCallback(
        async ({ visitId, patientId, visitDate, notes }) => {
            const trimmedDate = String(visitDate ?? "").trim();

            if (!trimmedDate) {
                return { ok: false, message: "New visit date is required" };
            }

            try {
                const res = await apiFetch(`/api/visits/${encodeURIComponent(String(visitId))}/reschedule`, {
                    method: "PATCH",
                    body: JSON.stringify({
                        visitDateTime: `${trimmedDate.slice(0, 10)}T12:00:00`,
                        notes: String(notes ?? "").trim(),
                    }),
                });
                const updated = unwrapData(res);
                const nextPatientId = patientId || updated?.patientId;

                if (nextPatientId) {
                    await ensureVisitsForPatient(nextPatientId);
                }
                await refreshGlobalVisitList();

                return { ok: true, visit: updated ? mapVisit(updated) : null };
            } catch (e) {
                return { ok: false, message: e.message || "Could not reschedule visit" };
            }
        },
        [ensureVisitsForPatient, refreshGlobalVisitList],
    );

    const completeVisit = useCallback(
        async ({ visitId, patientId }) => {
            try {
                const res = await apiFetch(`/api/visits/${encodeURIComponent(String(visitId))}/complete`, {
                    method: "PATCH",
                });
                const updated = unwrapData(res);
                const nextPatientId = patientId || updated?.patientId;

                if (nextPatientId) {
                    await ensureVisitsForPatient(nextPatientId);
                }
                await refreshGlobalVisitList();

                return { ok: true, visit: updated ? mapVisit(updated) : null };
            } catch (e) {
                return { ok: false, message: e.message || "Could not complete visit" };
            }
        },
        [ensureVisitsForPatient, refreshGlobalVisitList],
    );

    const value = useMemo(
        () => ({
            visits: globalVisitList,
            getVisitsByPatient,
            getVisitHistoryByPatient,
            getAllVisitsSorted,
            getVisit,
            createVisit,
            cancelVisit,
            rescheduleVisit,
            completeVisit,
            ensureVisitsForPatient,
            refreshGlobalVisitList,
        }),
        [
            globalVisitList,
            getVisitsByPatient,
            getVisitHistoryByPatient,
            getAllVisitsSorted,
            getVisit,
            createVisit,
            cancelVisit,
            rescheduleVisit,
            completeVisit,
            ensureVisitsForPatient,
            refreshGlobalVisitList,
        ],
    );

    return <VisitContext.Provider value={value}>{children}</VisitContext.Provider>;
};

export const useVisits = () => {
    const ctx = useContext(VisitContext);

    if (!ctx) {
        throw new Error("useVisits must be used within VisitProvider");
    }

    return ctx;
};
