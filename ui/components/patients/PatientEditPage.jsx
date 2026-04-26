import React, { useEffect, useState } from "react";
import { Link, useNavigate, useParams } from "react-router";
import { usePatients } from "../../context/PatientContext";
import { useAuth } from "../../custom-hooks/useAuth";
import PatientFormFields, { emptyPatientForm } from "./PatientFormFields";

const PatientEditPage = () => {
    const { id } = useParams();
    const navigate = useNavigate();
    const { user } = useAuth();
    const { getPatient, updatePatient } = usePatients();
    const [values, setValues] = useState(emptyPatientForm);
    const [errors, setErrors] = useState({});
    const [formError, setFormError] = useState(null);

    const patient = getPatient(id);

    useEffect(() => {
        if (patient) {
            setValues({
                firstName: patient.firstName,
                lastName: patient.lastName,
                dateOfBirth: patient.dateOfBirth,
                gender: patient.gender,
                phone: patient.phone,
                email: patient.email,
                address: patient.address,
                ppsNumber: patient.ppsNumber,
                allergies: (patient.allergies || []).join("\n"),
                currentMedicalIssues: (patient.currentMedicalIssues || []).join("\n"),
                activeMedications: (patient.activeMedications || []).join("\n"),
            });
        }
    }, [patient]);

    if (!patient || !patient.isActive) {
        return (
            <div className="patient-page">
                <p className="muted">Patient not found</p>
                <Link to="/patients">Back to patients</Link>
            </div>
        );
    }

    const onChange = (field, value) => {
        setValues((prev) => ({ ...prev, [field]: value }));
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        setFormError(null);
        setErrors({});

        const result = await updatePatient(id, values);

        if (result.ok) {
            navigate(`/patients/${id}`, { replace: true });

            return;
        }

        if (result.errors) {
            setErrors(result.errors);
        }

        if (result.message) {
            setFormError(result.message);
        }
    };

    return (
        <div className="patient-page">
            <h2>Edit patient</h2>
            <p className="muted small">
                <Link to={`/patients/${id}`}>Cancel</Link>
            </p>

            <form className="patient-form" onSubmit={handleSubmit}>
                <PatientFormFields
                    values={values}
                    onChange={onChange}
                    errors={errors}
                    showClinicalFields={user?.role === "DOCTOR"}
                />
                {formError && <p className="error">{formError}</p>}
                <div className="patient-form-actions">
                    <button type="submit">Save changes</button>
                </div>
            </form>
        </div>
    );
};

export default PatientEditPage;
