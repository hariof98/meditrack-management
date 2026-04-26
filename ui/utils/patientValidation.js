const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

export const isPhoneValid = (phone) => {
    const trimmed = String(phone).trim();

    return /^\d{10}$/.test(trimmed);
};

export const isDateOfBirthValid = (dob) => {
    if (!dob || !String(dob).trim()) {
        return false;
    }

    const birthDate = new Date(dob);

    if (Number.isNaN(birthDate.getTime())) {
        return false;
    }

    const today = new Date();
    today.setHours(0, 0, 0, 0);

    return birthDate <= today;
};

export const validatePatientDemographics = (fields) => {
    const errors = {};
    const firstName = String(fields.firstName ?? "").trim();
    const lastName = String(fields.lastName ?? "").trim();
    const dateOfBirth = String(fields.dateOfBirth ?? "").trim();
    const gender = String(fields.gender ?? "").trim();
    const phone = String(fields.phone ?? "").trim();
    const email = String(fields.email ?? "").trim();
    const address = String(fields.address ?? "").trim();
    const pps = String(fields.ppsNumber ?? "").trim();

    if (!firstName) {
        errors.firstName = "First name is required";
    }

    if (!lastName) {
        errors.lastName = "Last name is required";
    }

    if (!dateOfBirth) {
        errors.dateOfBirth = "Date of birth is required";
    } else if (!isDateOfBirthValid(dateOfBirth)) {
        errors.dateOfBirth = "Enter a valid date of birth";
    }

    if (!gender) {
        errors.gender = "Gender is required";
    }

    if (!phone) {
        errors.phone = "Phone is required";
    } else if (!isPhoneValid(phone)) {
        errors.phone = "Phone number must contain exactly 10 digits";
    }

    if (!email) {
        errors.email = "Email is required";
    } else if (!EMAIL_RE.test(email)) {
        errors.email = "Enter a valid email address";
    }

    if (!address) {
        errors.address = "Address is required";
    }

    if (!pps) {
        errors.ppsNumber = "PPS number is required";
    }

    return {
        ok: Object.keys(errors).length === 0,
        errors,
        normalized: {
            firstName,
            lastName,
            dateOfBirth,
            gender,
            phone,
            email: email.toLowerCase(),
            address,
            ppsNumber: pps.toUpperCase(),
        },
    };
};

/** Fields required by the Java API (gender / PPS / email not persisted server-side). */
export const validatePatientApiCreate = validatePatientDemographics;

export const validatePatientApiUpdate = validatePatientDemographics;

export const findDuplicatePatient = (patients, { ppsNumber, email }, excludeId) => {
    const normalizedPps = String(ppsNumber ?? "")
        .trim()
        .toUpperCase();
    const normalizedEmail = String(email ?? "")
        .trim()
        .toLowerCase();

    return patients.find((patient) => {
        if (excludeId != null && patient.id === excludeId) {
            return false;
        }

        if (normalizedPps && String(patient.ppsNumber).toUpperCase() === normalizedPps) {
            return true;
        }

        if (normalizedEmail && String(patient.email).toLowerCase() === normalizedEmail) {
            return true;
        }

        return false;
    });
};
