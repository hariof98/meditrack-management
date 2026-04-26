const MIN_LEN = 2;

// trim and lowercase for comparison
export const normalizeAllergyText = (value) =>
    String(value ?? "")
        .trim()
        .toLowerCase();

const escapeRegExp = (value) => String(value).replace(/[.*+?^${}()|[\]\\]/g, "\\$&");

const containsWholeMedicineName = (container, medicineName) => {
    if (container.length < MIN_LEN || medicineName.length < MIN_LEN) {
        return false;
    }

    const pattern = new RegExp(`(^|[^a-z0-9])${escapeRegExp(medicineName)}([^a-z0-9]|$)`);

    return pattern.test(container);
};

// full-name match, case-insensitive, while still allowing stored labels like "aspirin 75mg"
export const medicineNamesFullyMatch = (nameA, nameB) => {
    const a = normalizeAllergyText(nameA);
    const b = normalizeAllergyText(nameB);

    if (a.length < MIN_LEN || b.length < MIN_LEN) {
        return false;
    }

    return containsWholeMedicineName(a, b) || containsWholeMedicineName(b, a);
};

export const medicineMayMatchAllergy = (medicineName, allergenSubstance) =>
    medicineNamesFullyMatch(medicineName, allergenSubstance);

// filter patient allergies that may match the prescribed medicine name
export const getMatchingAllergies = (medicineName, patientAllergies) =>
    patientAllergies.filter((allergy) => medicineMayMatchAllergy(medicineName, allergy.substance));
