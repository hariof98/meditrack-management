// data structure - for app and db
const patientsList = [
    {
        id: 1, // primary key
        name: "", // string
        age: "", // int
        gender: "", // str
        firstEnrolled: "", // date
        lastVisited: "", // date
        allergiesList: "", // string
        conditionDescription: "", // string
        latestPrescription: "", // string
        isActive: true, // boolean
    },
];

const medicinePrescription = {
    id: 1, // primary key
    medicineName: "", // string
    enrolledPatientsId: patientsList.id, // foreign key
    allergies: "", // string
    dosageLimit: "", // string
};

const vistiantionRecord = [
    {
        id: 1, // primary key
        patientId: patientsList.id, // foreign key
        timestamp: "", // timestamp
        visitReason: "", // string
        isScheduled: true, // boolean
        prescription: medicinePrescription.id, // foreign key
    },
];

const doctor = {
    id: 1, // primary key
    name: "", // string
    age: "", // int
    canCreateRecords: false, // boolean
    canProvidePrescription: true, // boolean
    canCrudRecords: false, // boolean
    canUpdateVisitationRecord: false, // boolean
};

const nurse = {
    id: 1, // primary key
    name: "", // string
    age: "", // int
    canCreateRecords: true, // boolean
    canProvidePrescription: false, // boolean
    canCrudRecords: false, // boolean
    canUpdateVisitationRecord: true, // boolean
};

const admin = {
    id: 1, // primary key
    name: "", // string
    age: "", // int
    canCreateRecords: true, // boolean
    canProvidePrescription: true, // boolean
    canCrudRecords: true, // boolean
    canUpdateVisitationRecord: true, // boolean
};
