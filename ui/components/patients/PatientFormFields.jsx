import React from "react";

const empty = {};

const PatientFormFields = ({ values, onChange, errors = empty, showClinicalFields = true }) => {
    const handleFieldChange = (fieldName) => (event) => onChange(fieldName, event.target.value);

    return (
        <div className="patient-form-grid">
            <label className="patient-field">
                First name
                <input value={values.firstName} onChange={handleFieldChange("firstName")} autoComplete="given-name" />
                {errors.firstName && <span className="field-error">{errors.firstName}</span>}
            </label>
            <label className="patient-field">
                Last name
                <input value={values.lastName} onChange={handleFieldChange("lastName")} autoComplete="family-name" />
                {errors.lastName && <span className="field-error">{errors.lastName}</span>}
            </label>
            <label className="patient-field">
                Date of birth
                <input type="date" value={values.dateOfBirth} onChange={handleFieldChange("dateOfBirth")} />
                {errors.dateOfBirth && <span className="field-error">{errors.dateOfBirth}</span>}
            </label>
            <label className="patient-field">
                Gender
                <select value={values.gender} onChange={handleFieldChange("gender")}>
                    <option value="">Select…</option>
                    <option value="F">Female</option>
                    <option value="M">Male</option>
                    <option value="X">Other / prefer not to say</option>
                </select>
                {errors.gender && <span className="field-error">{errors.gender}</span>}
            </label>
            <label className="patient-field">
                Phone
                <input value={values.phone} onChange={handleFieldChange("phone")} inputMode="tel" autoComplete="tel" />
                {errors.phone && <span className="field-error">{errors.phone}</span>}
            </label>
            <label className="patient-field">
                Email
                <input type="email" value={values.email} onChange={handleFieldChange("email")} autoComplete="email" />
                {errors.email && <span className="field-error">{errors.email}</span>}
            </label>
            <label className="patient-field patient-field--full">
                Address
                <input value={values.address} onChange={handleFieldChange("address")} autoComplete="street-address" />
                {errors.address && <span className="field-error">{errors.address}</span>}
            </label>
            <label className="patient-field">
                PPS number
                <input value={values.ppsNumber} onChange={handleFieldChange("ppsNumber")} autoComplete="off" />
                {errors.ppsNumber && <span className="field-error">{errors.ppsNumber}</span>}
            </label>
            {showClinicalFields && (
                <>
                    <label className="patient-field patient-field--full">
                        Allergies
                        <textarea
                            value={values.allergies}
                            onChange={handleFieldChange("allergies")}
                            rows={3}
                            placeholder="One item per line or comma separated"
                        />
                    </label>
                    <label className="patient-field patient-field--full">
                        Current medical issues
                        <textarea
                            value={values.currentMedicalIssues}
                            onChange={handleFieldChange("currentMedicalIssues")}
                            rows={3}
                            placeholder="One item per line or comma separated"
                        />
                    </label>
                    <label className="patient-field patient-field--full">
                        Active medications
                        <textarea
                            value={values.activeMedications}
                            onChange={handleFieldChange("activeMedications")}
                            rows={3}
                            placeholder="One item per line or comma separated"
                        />
                    </label>
                </>
            )}
        </div>
    );
};

export const emptyPatientForm = () => ({
    firstName: "",
    lastName: "",
    dateOfBirth: "",
    gender: "",
    phone: "",
    email: "",
    address: "",
    ppsNumber: "",
    allergies: "",
    currentMedicalIssues: "",
    activeMedications: "",
});

export default PatientFormFields;
