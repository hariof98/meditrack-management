import React, { useEffect, useMemo, useState } from "react";
import { Link } from "react-router";
import { useAuth } from "../../custom-hooks/useAuth";
import { canManageUpcomingVisit, useVisits } from "../../context/VisitContext";

const PAGE_SIZE = 10;

const VisitHistory = ({
    patientId,
    createVisitPath = null,
    canCompleteVisit = false,
    completeVisitId = null,
    onCompleteVisit = null,
}) => {
    const { user } = useAuth();
    const { getVisitHistoryByPatient, ensureVisitsForPatient, cancelVisit, rescheduleVisit } = useVisits();
    const [visible, setVisible] = useState(PAGE_SIZE);
    const [openId, setOpenId] = useState(null);
    const nurseCanManageVisits = user?.role === "NURSE";

    useEffect(() => {
        ensureVisitsForPatient(patientId);
    }, [patientId, ensureVisitsForPatient]);

    useEffect(() => {
        if (completeVisitId) {
            setOpenId(String(completeVisitId));
        }
    }, [completeVisitId]);

    const all = useMemo(() => getVisitHistoryByPatient(patientId), [getVisitHistoryByPatient, patientId]);
    const upcomingVisits = useMemo(() => all.filter((visit) => visit.status === "SCHEDULED" || visit.status === "RESCHEDULED"), [all]);
    const pastVisits = useMemo(
        () => all.filter((visit) => visit.status === "COMPLETED" || visit.status === "CANCELLED"),
        [all],
    );
    const slice = useMemo(() => upcomingVisits.slice(0, visible), [upcomingVisits, visible]);
    const pastSlice = useMemo(() => pastVisits.slice(0, visible), [pastVisits, visible]);

    const loadMore = () => {
        setVisible((previousCount) => previousCount + PAGE_SIZE);
    };

    const handleCancel = async (visit) => {
        const confirmed = window.confirm(`Cancel visit ${visit.visitId}?`);

        if (!confirmed) {
            return;
        }

        const result = await cancelVisit(visit.visitId, patientId);

        if (!result.ok) {
            window.alert(result.message || "Could not cancel visit");
        }
    };

    const handleReschedule = async (visit) => {
        const nextDate = window.prompt("Enter the new visit date (YYYY-MM-DD)", visit.visitDate || "");

        if (nextDate == null) {
            return;
        }

        const nextNotes = window.prompt("Update notes (optional)", visit.notes || "");

        if (nextNotes == null) {
            return;
        }

        const result = await rescheduleVisit({
            visitId: visit.visitId,
            patientId,
            visitDate: nextDate,
            notes: nextNotes,
        });

        if (!result.ok) {
            window.alert(result.message || "Could not reschedule visit");
        }
    };

    return (
        <div className="visit-history">
            <div className="visit-history-header">
                <h3 className="visit-history-title">Visit history</h3>
                <div className="visit-history-actions">
                    {createVisitPath && (
                        <Link className="btn-link" to={createVisitPath}>
                            New visit
                        </Link>
                    )}
                </div>
            </div>
            {!upcomingVisits.length && !pastVisits.length && <p className="muted visit-history-empty">No visit history</p>}
            {slice.length > 0 && (
                <>
                    <h4 className="muted small">Upcoming visits</h4>
                    <ul className="visit-history-list">
                        {slice.map((visit) => (
                            <li
                                key={visit.id}
                                className={
                                    String(visit.id) === String(completeVisitId)
                                        ? "visit-history-item visit-history-item--focus"
                                        : "visit-history-item"
                                }>
                                <button
                                    type="button"
                                    className="visit-history-summary"
                                    onClick={() => setOpenId(openId === String(visit.id) ? null : String(visit.id))}
                                    aria-expanded={openId === String(visit.id)}>
                                    <span className="visit-history-date">{visit.visitDate}</span>
                                    <span className="visit-history-meta">
                                        {(visit.symptoms || "").slice(0, 80)}
                                        {(visit.symptoms || "").length > 80 ? "..." : ""}
                                    </span>
                                    <span className="visit-history-doctor">{visit.doctorName}</span>
                                </button>
                                {openId === String(visit.id) && (
                                    <div className="visit-history-detail">
                                        <p>
                                            <strong>Visit ID:</strong> {visit.visitId}
                                        </p>
                                        <p>
                                            <strong>Symptoms:</strong> {visit.symptoms}
                                        </p>
                                        <p>
                                            <strong>Status:</strong> {visit.status || "-"}
                                        </p>
                                        <p>
                                            <strong>Notes:</strong> {visit.notes || "-"}
                                        </p>
                                        {(canCompleteVisit && onCompleteVisit && String(visit.id) === String(completeVisitId)) ||
                                        (nurseCanManageVisits && canManageUpcomingVisit(visit)) ? (
                                            <div className="visit-history-detail-actions">
                                                {canCompleteVisit && onCompleteVisit && String(visit.id) === String(completeVisitId) && (
                                                    <button type="button" onClick={onCompleteVisit}>
                                                        Complete visit
                                                    </button>
                                                )}
                                                {nurseCanManageVisits && canManageUpcomingVisit(visit) && (
                                                    <>
                                                        <button type="button" onClick={() => handleReschedule(visit)}>
                                                            Reschedule visit
                                                        </button>
                                                        <button type="button" onClick={() => handleCancel(visit)}>
                                                            Cancel visit
                                                        </button>
                                                    </>
                                                )}
                                            </div>
                                        ) : null}
                                    </div>
                                )}
                            </li>
                        ))}
                    </ul>
                </>
            )}
            {pastSlice.length > 0 && (
                <>
                    <h4 className="muted small">Past visits</h4>
                    <ul className="visit-history-list">
                        {pastSlice.map((visit) => (
                            <li key={visit.id} className="visit-history-item">
                                <button
                                    type="button"
                                    className="visit-history-summary"
                                    onClick={() => setOpenId(openId === String(visit.id) ? null : String(visit.id))}
                                    aria-expanded={openId === String(visit.id)}>
                                    <span className="visit-history-date">{visit.visitDate}</span>
                                    <span className="visit-history-meta">
                                        {(visit.symptoms || "").slice(0, 80)}
                                        {(visit.symptoms || "").length > 80 ? "..." : ""}
                                    </span>
                                    <span className="visit-history-doctor">{visit.doctorName}</span>
                                </button>
                                {openId === String(visit.id) && (
                                    <div className="visit-history-detail">
                                        <p>
                                            <strong>Visit ID:</strong> {visit.visitId}
                                        </p>
                                        <p>
                                            <strong>Symptoms:</strong> {visit.symptoms}
                                        </p>
                                        <p>
                                            <strong>Status:</strong> {visit.status || "-"}
                                        </p>
                                        <p>
                                            <strong>Notes:</strong> {visit.notes || "-"}
                                        </p>
                                    </div>
                                )}
                            </li>
                        ))}
                    </ul>
                </>
            )}
            {(visible < upcomingVisits.length || visible < pastVisits.length) && (
                <button type="button" className="visit-load-more" onClick={loadMore}>
                    Load more
                </button>
            )}
        </div>
    );
};

export default VisitHistory;
