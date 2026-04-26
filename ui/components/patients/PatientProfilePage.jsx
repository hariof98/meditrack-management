import React, { useEffect, useMemo, useState } from "react";
import { Link, useLocation, useParams } from "react-router";
import { usePatients } from "../../context/PatientContext";
import { usePrescriptions } from "../../context/PrescriptionContext";
import { useAuth } from "../../custom-hooks/useAuth";
import { canManageUpcomingVisit, useVisits } from "../../context/VisitContext";
import PatientAllergiesSection from "../allergies/PatientAllergiesSection";
import PatientPrescriptionsSection from "../prescriptions/PatientPrescriptionsSection";
import VisitHistory from "../visits/VisitHistory";

const TABS = [
    { id: "overview", label: "Overview" },
    { id: "visits", label: "Visits" },
    { id: "prescriptions", label: "Prescriptions" },
    { id: "allergies", label: "Allergies" },
];

const PatientProfilePage = () => {
    const { id } = useParams();
    const location = useLocation();
    const { user } = useAuth();
    const { getPatient, setPatientActive } = usePatients();
    const { getActiveMedicationNamesForPatient } = usePrescriptions();
    const { ensureVisitsForPatient, getVisitsByPatient, completeVisit } = useVisits();
    const patient = getPatient(id);
    const fromVisitId = location.state?.fromVisitId;
    const [activeTab, setActiveTab] = useState(fromVisitId ? "visits" : "overview");
    const [completionMessage, setCompletionMessage] = useState("");
    const visitSaved = location.state?.visitSaved;

    useEffect(() => {
        if (!fromVisitId || !id) {
            return;
        }

        ensureVisitsForPatient(id);
    }, [fromVisitId, id, ensureVisitsForPatient]);

    const patientVisits = useMemo(
        () => (patient ? getVisitsByPatient(patient.id) : []),
        [getVisitsByPatient, patient],
    );
    const visitContextVisit = useMemo(
        () => patientVisits.find((visit) => String(visit.id) === String(fromVisitId)) ?? null,
        [patientVisits, fromVisitId],
    );
    const activeMedicationNames = useMemo(
        () => (patient ? getActiveMedicationNamesForPatient(patient.id) : []),
        [getActiveMedicationNamesForPatient, patient],
    );

    if (!patient) {
        return (
            <div className="patient-page">
                <p className="muted">Patient not found</p>
                <Link to="/patients">Back to patients</Link>
            </div>
        );
    }

    const isInactive = !patient.isActive;
    const canEdit = user.role === "NURSE" || user.role === "DOCTOR";
    const canRecordVisit = (user.role === "DOCTOR" || user.role === "NURSE") && patient.isActive;
    const allowSoftDelete = patient.allowSoftDelete !== false;
    const canSoftDelete = allowSoftDelete && (user.role === "NURSE" || user.role === "ADMIN") && patient.isActive;
    const canReactivate = allowSoftDelete && (user.role === "NURSE" || user.role === "ADMIN") && isInactive;
    const canCompleteVisit =
        user.role === "DOCTOR" &&
        Boolean(fromVisitId) &&
        canManageUpcomingVisit(visitContextVisit);

    const handleDeactivate = () => {
        if (window.confirm("Mark this patient as inactive? They will be hidden from default lists.")) {
            setPatientActive(patient.id, false);
        }
    };

    const handleReactivate = () => {
        if (window.confirm("Reactivate this patient record?")) {
            setPatientActive(patient.id, true);
        }
    };

    const handleCompleteVisit = async () => {
        if (!visitContextVisit) {
            return;
        }

        const confirmed = window.confirm(`Mark visit ${visitContextVisit.visitId} as completed?`);

        if (!confirmed) {
            return;
        }

        const result = await completeVisit({ visitId: visitContextVisit.visitId, patientId: patient.id });

        if (!result.ok) {
            window.alert(result.message || "Could not complete visit");
            return;
        }

        setCompletionMessage(`Visit ${visitContextVisit.visitId} marked as completed.`);
    };

    return (
        <div className="patient-page patient-page--profile">
            <p className="muted small">
                <Link to={fromVisitId && user.role === "DOCTOR" ? "/visits" : "/patients"}>
                    {fromVisitId && user.role === "DOCTOR" ? "Back to visits" : "Back to search"}
                </Link>
            </p>
            {visitSaved && <p className="visit-saved-banner">Visit saved successfully.</p>}
            {completionMessage && <p className="visit-saved-banner">{completionMessage}</p>}
            {isInactive && (
                <p className="patient-inactive-banner" role="status">
                    Inactive record — this patient was soft-deleted (US-07). Some actions are restricted until reactivated.
                </p>
            )}
            <h2>
                {patient.firstName} {patient.lastName}
            </h2>
            <p className="muted">Patient ID: {patient.id}</p>

            <div className="patient-tab-bar" role="tablist" aria-label="Patient sections">
                {TABS.map((tab) => (
                    <button
                        key={tab.id}
                        type="button"
                        role="tab"
                        aria-selected={activeTab === tab.id}
                        className={activeTab === tab.id ? "patient-tab patient-tab--active" : "patient-tab"}
                        onClick={() => setActiveTab(tab.id)}>
                        {tab.label}
                    </button>
                ))}
            </div>

            <div className="patient-tab-panels">
                {activeTab === "overview" && (
                    <div role="tabpanel" id="panel-overview" aria-labelledby="tab-overview">
                        <dl className="patient-dl">
                            <dt>Date of birth</dt>
                            <dd>{patient.dateOfBirth}</dd>
                            <dt>Gender</dt>
                            <dd>{patient.gender}</dd>
                            <dt>Phone</dt>
                            <dd>{patient.phone}</dd>
                            <dt>Email</dt>
                            <dd>{patient.email}</dd>
                            <dt>Address</dt>
                            <dd>{patient.address}</dd>
                            <dt>PPS number</dt>
                            <dd>{patient.ppsNumber}</dd>
                            <dt>Allergies</dt>
                            <dd>{patient.allergies?.length ? patient.allergies.join(", ") : "—"}</dd>
                            <dt>Current medical issues</dt>
                            <dd>{patient.currentMedicalIssues?.length ? patient.currentMedicalIssues.join(", ") : "—"}</dd>
                            <dt>Active medications</dt>
                            <dd>{activeMedicationNames.length ? activeMedicationNames.join(", ") : "—"}</dd>
                            <dt>Registered</dt>
                            <dd>{new Date(patient.createdAt).toLocaleString()}</dd>
                            <dt>Status</dt>
                            <dd>{patient.isActive ? "Active" : "Inactive"}</dd>
                        </dl>

                        <div className="patient-profile-actions">
                            {canEdit && (
                                <Link className="btn-link" to={`/patients/${patient.id}/edit`}>
                                    Edit profile
                                </Link>
                            )}
                            {canSoftDelete && (
                                <button type="button" className="btn-link btn-danger-text" onClick={handleDeactivate}>
                                    Deactivate patient
                                </button>
                            )}
                            {canReactivate && (
                                <button type="button" className="btn-link" onClick={handleReactivate}>
                                    Reactivate patient
                                </button>
                            )}
                        </div>
                    </div>
                )}

                {activeTab === "visits" && (
                    <div role="tabpanel" id="panel-visits">
                        <VisitHistory
                            patientId={patient.id}
                            createVisitPath={canRecordVisit ? `/patients/${patient.id}/visits/new` : null}
                            canCompleteVisit={canCompleteVisit}
                            completeVisitId={fromVisitId}
                            onCompleteVisit={handleCompleteVisit}
                        />
                    </div>
                )}

                {activeTab === "prescriptions" && (
                    <div role="tabpanel" id="panel-prescriptions">
                        <PatientPrescriptionsSection
                            patientId={patient.id}
                            patientActive={patient.isActive}
                            fromVisitId={fromVisitId}
                        />
                    </div>
                )}

                {activeTab === "allergies" && (
                    <div role="tabpanel" id="panel-allergies">
                        <PatientAllergiesSection patientId={patient.id} patientActive={patient.isActive} />
                    </div>
                )}
            </div>
        </div>
    );
};

export default PatientProfilePage;
