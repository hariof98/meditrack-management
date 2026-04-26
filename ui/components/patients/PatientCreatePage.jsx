import React, { useState } from "react";
import { Link, useNavigate } from "react-router";
import { usePatients } from "../../context/PatientContext";
import { useAuth } from "../../custom-hooks/useAuth";
import PatientFormFields, { emptyPatientForm } from "./PatientFormFields";

const PatientCreatePage = () => {
    const navigate = useNavigate();
    const { user } = useAuth();
    const { createPatient } = usePatients();
    const [values, setValues] = useState(emptyPatientForm);
    const [errors, setErrors] = useState({});
    const [formError, setFormError] = useState(null);

    const onChange = (field, value) => {
        setValues((prev) => ({ ...prev, [field]: value }));
    };

    const handleSubmit = async (e) => {
        e.preventDefault();
        setFormError(null);
        setErrors({});

        const result = await createPatient(values);

        if (result.ok) {
            navigate(`/patients/${result.patient.id}`, { replace: true });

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
            <h2>Register patient</h2>
            <p className="muted small">
                <Link to="/patients">Back to search</Link>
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
                    <button type="submit">Save patient</button>
                </div>
            </form>
        </div>
    );
};

export default PatientCreatePage;
