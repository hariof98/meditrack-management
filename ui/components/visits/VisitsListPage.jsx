import React, { useMemo, useState } from "react";
import { Link } from "react-router";
import { useAuth } from "../../custom-hooks/useAuth";
import { usePatients } from "../../context/PatientContext";
import { useVisits } from "../../context/VisitContext";

const PAGE_SIZE = 10;

const VisitsListPage = () => {
    const { user } = useAuth();
    const { getPatient } = usePatients();
    const { getAllVisitsSorted } = useVisits();
    const [visible, setVisible] = useState(PAGE_SIZE);

    const all = useMemo(() => getAllVisitsSorted(), [getAllVisitsSorted]);
    const slice = useMemo(() => all.slice(0, visible), [all, visible]);

    const loadMore = () => {
        setVisible((previousCount) => previousCount + PAGE_SIZE);
    };

    if (all.length === 0) {
        return (
            <div className="patient-page">
                <h2>{user?.role === "DOCTOR" ? "My visits" : "Visits"}</h2>
                <p className="muted">No visits recorded yet. Open a patient and add a visit from their profile.</p>
                <p>
                    <Link className="btn-link" to="/patients">
                        Go to patients
                    </Link>
                </p>
            </div>
        );
    }

    return (
        <div className="patient-page">
            <h2>{user?.role === "DOCTOR" ? "My visits" : "All visits"}</h2>
            <ul className="visits-all-list">
                {slice.map((visit) => {
                    const patient = getPatient(visit.patientId);

                    return (
                        <li key={visit.id}>
                            <Link
                                to={`/patients/${visit.patientId}`}
                                state={user?.role === "DOCTOR" ? { fromVisitId: visit.id } : null}>
                                <strong>{visit.visitDate}</strong> -{" "}
                                {patient ? `${patient.firstName} ${patient.lastName}` : `Patient #${visit.patientId}`} -{" "}
                                {(visit.symptoms || "").slice(0, 80)}
                                {(visit.symptoms || "").length > 80 ? "..." : ""}{" "}
                                <span className="muted">({visit.doctorName})</span>
                            </Link>
                        </li>
                    );
                })}
            </ul>
            {visible < all.length && (
                <button type="button" className="visit-load-more" onClick={loadMore}>
                    Load more
                </button>
            )}
        </div>
    );
};

export default VisitsListPage;
