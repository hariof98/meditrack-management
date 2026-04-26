import { medicineNamesFullyMatch, normalizeAllergyText } from "./allergyWarnings";

const MIN_LEN = 2;

// full-name match, case-insensitive, while still allowing labels like "aspirin 75mg"
export const medicineNamesPotentiallyMatch = (nameA, nameB) => {
    const a = normalizeAllergyText(nameA);
    const b = normalizeAllergyText(nameB);

    if (a.length < MIN_LEN || b.length < MIN_LEN) {
        return false;
    }

    return medicineNamesFullyMatch(a, b);
};

export const isHighSeverityInteraction = (severity) =>
    ["contraindicated", "major"].includes(String(severity ?? "").toLowerCase());

// ordered for display (most severe first)
export const SEVERITY_ORDER = {
    contraindicated: 0,
    major: 1,
    moderate: 2,
    minor: 3,
};

// curated demo rules (us-11). not a clinical database — for ui and workflow testing only
export const DRUG_INTERACTION_RULES = [
    {
        id: "maoi-ssri",
        drugA: "phenelzine",
        drugB: "fluoxetine",
        severity: "contraindicated",
        message: "MAOI with SSRI is generally contraindicated due to serotonin syndrome risk — avoid combination.",
    },
    {
        id: "warfarin-aspirin",
        drugA: "warfarin",
        drugB: "aspirin",
        severity: "major",
        message: "Combined use increases bleeding risk. Monitor INR and for signs of bleeding.",
    },
    {
        id: "warfarin-nsaid",
        drugA: "warfarin",
        drugB: "ibuprofen",
        severity: "major",
        message: "NSAIDs with warfarin increase GI bleeding risk and may alter anticoagulation.",
    },
    {
        id: "ace-k",
        drugA: "lisinopril",
        drugB: "spironolactone",
        severity: "moderate",
        message: "Dual RAAS pathway / potassium effects — monitor potassium and renal function.",
    },
    {
        id: "ssri-triptan",
        drugA: "sertraline",
        drugB: "sumatriptan",
        severity: "moderate",
        message: "Serotonin syndrome risk when combined — use only with clear indication and monitoring.",
    },
    {
        id: "metformin-contrast",
        drugA: "metformin",
        drugB: "iodinated",
        severity: "moderate",
        message: "Hold or adjust metformin around iodinated contrast per protocol — lactic acidosis risk.",
    },
    {
        id: "opioid-benzodiazepine",
        drugA: "morphine",
        drugB: "diazepam",
        severity: "major",
        message: "Central nervous system depression — increased overdose risk. Avoid if possible.",
    },
    {
        id: "statin-macrolide",
        drugA: "atorvastatin",
        drugB: "clarithromycin",
        severity: "major",
        message: "Macrolides can raise statin levels — myopathy/rhabdomyolysis risk. Consider alternatives.",
    },
    {
        id: "theophylline-quinolone",
        drugA: "theophylline",
        drugB: "ciprofloxacin",
        severity: "moderate",
        message: "Quinolones may increase theophylline levels — monitor levels and toxicity.",
    },
    {
        id: "methotrexate-nsaid",
        drugA: "methotrexate",
        drugB: "naproxen",
        severity: "moderate",
        message: "NSAIDs may reduce methotrexate clearance — toxicity risk. Coordinate monitoring.",
    },
    {
        id: "lithium-nsaid",
        drugA: "lithium",
        drugB: "diclofenac",
        severity: "moderate",
        message: "NSAIDs can raise lithium levels — monitor levels and renal function.",
    },
];

// new medicine vs active prescription medicine names for this patient; returns matched rules with other drug name
export const findDrugInteractions = (newMedicineName, activeOtherMedicineNames) => {
    const results = [];
    const seenKeys = new Set();

    for (const rule of DRUG_INTERACTION_RULES) {
        for (const otherMedicine of activeOtherMedicineNames) {
            const newMatchesA = medicineNamesPotentiallyMatch(newMedicineName, rule.drugA);
            const otherMatchesB = medicineNamesPotentiallyMatch(otherMedicine, rule.drugB);
            const newMatchesB = medicineNamesPotentiallyMatch(newMedicineName, rule.drugB);
            const otherMatchesA = medicineNamesPotentiallyMatch(otherMedicine, rule.drugA);

            if ((newMatchesA && otherMatchesB) || (newMatchesB && otherMatchesA)) {
                const key = `${rule.id}|${normalizeAllergyText(otherMedicine)}`;

                if (!seenKeys.has(key)) {
                    seenKeys.add(key);
                    results.push({
                        ruleId: rule.id,
                        severity: rule.severity,
                        message: rule.message,
                        otherMedicine,
                    });
                }
            }
        }
    }

    return results.sort(
        (first, second) => SEVERITY_ORDER[first.severity] - SEVERITY_ORDER[second.severity],
    );
};

// normalized name match against another active line (no duplicate active prescriptions for same drug label)
export const hasActiveDuplicateMedicine = (newMedicineName, activeMedicineNames) => {
    const normalizedNewMedicine = normalizeAllergyText(newMedicineName);

    if (normalizedNewMedicine.length < MIN_LEN) {
        return false;
    }

    return activeMedicineNames.some((existing) => medicineNamesPotentiallyMatch(newMedicineName, existing));
};
