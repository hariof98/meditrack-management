import React, { useEffect, useMemo, useState } from "react";
import { Link, useNavigate, useParams } from "react-router";
import { usePatients } from "../../context/PatientContext";
import { useVisits } from "../../context/VisitContext";
import { useAuth } from "../../custom-hooks/useAuth";
import { apiFetch, unwrapData } from "../../utils/apiClient";

const todayISO = () => new Date().toISOString().slice(0, 10);

const VisitCreatePage = () => {
    const { id } = useParams();
    const navigate = useNavigate();
    const { user } = useAuth();
    const { getPatient } = usePatients();
    const { createVisit } = useVisits();

    const patient = getPatient(id);

    const [visitDate, setVisitDate] = useState(todayISO);
    const [symptoms, setSymptoms] = useState("");
    const [notes, setNotes] = useState("");
    const [doctorId, setDoctorId] = useState(user.role === "DOCTOR" ? user.userId || "" : "");
    const [doctorInput, setDoctorInput] = useState("");
    const [availableDoctors, setAvailableDoctors] = useState([]);
    const [loadingDoctors, setLoadingDoctors] = useState(user.role === "NURSE");
    const [doctorMenuOpen, setDoctorMenuOpen] = useState(false);
    const [error, setError] = useState(null);

    useEffect(() => {
        if (user.role !== "NURSE") {
            setAvailableDoctors([]);
            setLoadingDoctors(false);

            return;
        }

        let active = true;

        const loadDoctors = async () => {
            setLoadingDoctors(true);

            try {
                const res = await apiFetch("/api/users/doctors");
                const doctors = unwrapData(res) || [];

                if (!active) {
                    return;
                }

                setAvailableDoctors(
                    doctors.map((doctor) => ({
                        userId: String(doctor.userId || "").trim(),
                        fullName: String(doctor.fullName || "").trim(),
                        email: String(doctor.email || "").trim(),
                    })),
                );
            } catch {
                if (active) {
                    setAvailableDoctors([]);
                }
            } finally {
                if (active) {
                    setLoadingDoctors(false);
                }
            }
        };

        loadDoctors();

        return () => {
            active = false;
        };
    }, [user.role]);

    useEffect(() => {
        if (user.role !== "NURSE" || !doctorId) {
            return;
        }

        const selectedDoctor = availableDoctors.find((doctor) => doctor.userId === doctorId);
        if (selectedDoctor) {
            setDoctorInput(`${selectedDoctor.fullName} - ${selectedDoctor.userId}`);
        }
    }, [availableDoctors, doctorId, user.role]);

    const filteredDoctors = useMemo(() => {
        const normalizedQuery = String(doctorInput ?? "").trim().toLowerCase();

        if (!normalizedQuery) {
            return availableDoctors;
        }

        return availableDoctors.filter((doctor) => {
            const idMatch = doctor.userId.toLowerCase().includes(normalizedQuery);
            const nameMatch = doctor.fullName.toLowerCase().includes(normalizedQuery);
            const combinedMatch = `${doctor.fullName} - ${doctor.userId}`.toLowerCase().includes(normalizedQuery);

            return idMatch || nameMatch || combinedMatch;
        });
    }, [availableDoctors, doctorInput]);

    const handleDoctorInputChange = (event) => {
        setDoctorInput(event.target.value);
        setDoctorId("");
        setDoctorMenuOpen(true);
    };

    const handleDoctorSelect = (doctor) => {
        setDoctorId(doctor.userId);
        setDoctorInput(`${doctor.fullName} - ${doctor.userId}`);
        setDoctorMenuOpen(false);
    };

    const validateDoctorSelection = () => {
        const normalizedInput = String(doctorInput ?? "").trim().toLowerCase();

        if (!normalizedInput) {
            setDoctorId("");
            return;
        }

        const matchedDoctor = availableDoctors.find((doctor) => {
            const combined = `${doctor.fullName} - ${doctor.userId}`.toLowerCase();
            return (
                doctor.userId.toLowerCase() === normalizedInput
                || doctor.fullName.toLowerCase() === normalizedInput
                || combined === normalizedInput
            );
        });

        if (matchedDoctor) {
            setDoctorId(matchedDoctor.userId);
            setDoctorInput(`${matchedDoctor.fullName} - ${matchedDoctor.userId}`);
            return;
        }

        setDoctorId("");
    };

    if (!patient || !patient.isActive) {
        return (
            <div className="patient-page">
                <p className="muted">Patient not found</p>
                <Link to="/patients">Back to patients</Link>
            </div>
        );
    }

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError(null);

        const result = await createVisit({
            patientId: patient.id,
            visitDate,
            symptoms,
            notes,
            doctorId,
        });

        if (result.ok) {
            navigate(`/patients/${patient.id}`, { replace: true, state: { visitSaved: true } });

            return;
        }

        setError(result.message || "Could not save visit");
    };

    return (
        <div className="patient-page">
            <p className="muted small">
                <Link to={`/patients/${patient.id}`}>Back to patient</Link>
            </p>
            <h2>New visit — {patient.firstName} {patient.lastName}</h2>

            <form className="visit-form" onSubmit={handleSubmit}>
                {user.role === "NURSE" && (
                    <div className="visit-doctor-picker patient-field patient-field--full">
                        <label>
                            Assigned doctor
                            <input
                                type="search"
                                value={doctorInput}
                                onChange={handleDoctorInputChange}
                                onFocus={() => setDoctorMenuOpen(true)}
                                onBlur={() => {
                                    window.setTimeout(() => {
                                        validateDoctorSelection();
                                        setDoctorMenuOpen(false);
                                    }, 120);
                                }}
                                placeholder="Search doctor by ID or name"
                                required
                            />
                        </label>
                        {doctorMenuOpen && !loadingDoctors && filteredDoctors.length > 0 && (
                            <ul className="visit-doctor-options" role="listbox" aria-label="Doctors">
                                {filteredDoctors.map((doctor) => (
                                    <li key={doctor.userId}>
                                        <button
                                            type="button"
                                            className="visit-doctor-option"
                                            onMouseDown={() => handleDoctorSelect(doctor)}>
                                            <span>{doctor.fullName}</span>
                                            <span className="muted small">{doctor.userId}</span>
                                        </button>
                                    </li>
                                ))}
                            </ul>
                        )}
                        {loadingDoctors && <p className="muted small">Loading doctors...</p>}
                        {!loadingDoctors && doctorInput.trim() && filteredDoctors.length === 0 && (
                            <p className="muted small">No doctor matches this search.</p>
                        )}
                    </div>
                )}
                {user.role === "DOCTOR" && (
                    <p className="muted small">Assigned doctor: {user.userId}</p>
                )}
                <label className="patient-field patient-field--full">
                    Date of visit
                    <input type="date" value={visitDate} onChange={(e) => setVisitDate(e.target.value)} required />
                </label>
                <label className="patient-field patient-field--full">
                    Symptoms
                    <textarea value={symptoms} onChange={(e) => setSymptoms(e.target.value)} rows={3} required />
                </label>
                <label className="patient-field patient-field--full">
                    Notes
                    <textarea value={notes} onChange={(e) => setNotes(e.target.value)} rows={4} />
                </label>
                {error && <p className="error">{error}</p>}
                <div className="patient-form-actions">
                    <button type="submit">Save visit</button>
                </div>
            </form>
        </div>
    );
};

export default VisitCreatePage;
