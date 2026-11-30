const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_104";
const BOB_UID = "bob_uid_101";
const ADMIN_UID = "master_admin_uid";
const ADMIN_EMAIL = "mijanurrahmanmiraj2006@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastTime(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("exam_routines").where("published", "==", true).get());
  await assertFails(unauthDb.collection("syllabi").where("published", "==", true).get());
  await assertFails(unauthDb.collection("notices").where("published", "==", true).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Anon",
      portalMode: "STUDENT",
      preferredLanguage: "BN",
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("User profile & saved_records strict owner isolation, @DocumentId, and immutable fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@school.edu", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@school.edu", email_verified: true }).firestore();
  const ts = pastTime(10000);

  // Alice creates her own profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Tahmidur Rahman",
      email: "alice@school.edu",
      portalMode: "STUDENT",
      preferredLanguage: "BN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice updates her preferredLanguage
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "EN",
      updatedAt: pastTime(1000),
    })
  );

  // Reject immutable createdAt tamper or future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      portalMode: "STUDENT",
      preferredLanguage: "BN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Regular user CANNOT write saved_records directly; only Admin can write saved_records
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_records").doc("rec_unauth").set({
      userId: ALICE_UID,
      title: "Unauthorized Note",
      category: "NOTE",
      details: "Must be blocked",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin creates a saved_record for Alice
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("saved_records").doc("rec_1").set({
      userId: ALICE_UID,
      title: "Math Exam Prep",
      category: "NOTE",
      details: "Review Algebra Chapters 2-4",
      className: "Class 10",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject extra @DocumentId 'id' field in saved_records create
  await assertFails(
    adminDb.collection("users").doc(ALICE_UID).collection("saved_records").doc("rec_bad").set({
      id: "rec_bad",
      userId: ALICE_UID,
      title: "Bad Record",
      category: "NOTE",
      details: "Contains forbidden id field",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice can read her own saved_records, cannot update or delete them
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_records").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("saved_records").doc("rec_1").delete()
  );

  // Bob cannot read or write Alice's profile or saved_records
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_records").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("saved_records").doc("rec_1").delete());
});

test("Privilege escalation and email spoofing are blocked; verified Master Admin succeeds", async () => {
  const spoofedDb = testEnv.authenticatedContext("attacker_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const regularDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@school.edu",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastTime(10000);

  // Attacker with unverified spoofed admin email cannot write admin roster or exam_routines
  await assertFails(
    spoofedDb.collection("admins").doc("attacker_uid").set({
      userId: "attacker_uid",
      email: ADMIN_EMAIL,
      role: "MASTER_ADMIN",
      createdAt: ts,
    })
  );

  // Regular student cannot self-promote or write exam_routines
  await assertFails(
    regularDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@school.edu",
      role: "MASTER_ADMIN",
      createdAt: ts,
    })
  );

  // Verified Master Admin creates routine and syllabus
  await assertSucceeds(
    adminDb.collection("exam_routines").doc("er_cloud_1").set({
      ownerId: ADMIN_UID,
      examName: "Annual Examination 2026",
      className: "Class 10",
      section: "Section A",
      subjectBn: "গণিত",
      subjectEn: "Mathematics",
      dateEn: "06 Dec 2026",
      dayEn: "Sunday",
      startTime: "10:00 AM",
      endTime: "1:00 PM",
      roomEn: "Room 203",
      instructions: "Bring geometry box",
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Draft (unpublished) routine
  await assertSucceeds(
    adminDb.collection("exam_routines").doc("er_cloud_draft").set({
      ownerId: ADMIN_UID,
      examName: "Draft Test",
      className: "Class 9",
      section: "Section A",
      subjectBn: "বাংলা",
      subjectEn: "Bangla",
      dateEn: "08 Dec 2026",
      dayEn: "Tuesday",
      startTime: "10:00 AM",
      endTime: "1:00 PM",
      roomEn: "Room 104",
      instructions: "Draft",
      published: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Shadow Update test: ghost field 'isVerified' rejected
  await assertFails(
    adminDb.collection("exam_routines").doc("er_cloud_shadow").set({
      ownerId: ADMIN_UID,
      examName: "Shadow Test",
      className: "Class 9",
      section: "Section A",
      subjectBn: "বাংলা",
      subjectEn: "Bangla",
      dateEn: "08 Dec 2026",
      dayEn: "Tuesday",
      startTime: "10:00 AM",
      endTime: "1:00 PM",
      roomEn: "Room 104",
      instructions: "Shadow",
      published: true,
      isVerified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Regular signed-in student CAN query published exam routines
  await assertSucceeds(
    regularDb.collection("exam_routines").where("published", "==", true).get()
  );

  // Regular student CANNOT run unfiltered query (would expose unpublished drafts) or read draft doc
  await assertFails(regularDb.collection("exam_routines").get());
  await assertFails(regularDb.collection("exam_routines").doc("er_cloud_draft").get());
  await assertFails(regularDb.collection("exam_routines").doc("er_cloud_1").update({ published: false, updatedAt: pastTime(500) }));

  // Admin can read all routines (published and draft) and update published state
  await assertSucceeds(adminDb.collection("exam_routines").get());
  await assertSucceeds(
    adminDb.collection("exam_routines").doc("er_cloud_draft").update({
      published: true,
      updatedAt: pastTime(500),
    })
  );
});

test("Teachers admin-only write, Students owner isolation, Blood Donors & Requests rules", async () => {
  const regularDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@school.edu",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@school.edu",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastTime(10000);

  // Regular user CANNOT write teachers; Master Admin CAN write teachers and signed-in users CAN read
  await assertFails(
    regularDb.collection("teachers").doc("t_unauth").set({
      ownerId: ALICE_UID,
      nameBn: "Test",
      nameEn: "Test",
      subjectBn: "Math",
      subjectEn: "Math",
      qualification: "BSc",
      departmentBn: "General",
      departmentEn: "General",
      phone: "01700000000",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("teachers").doc("t_admin_1").set({
      ownerId: ADMIN_UID,
      nameBn: "Md. Karim",
      nameEn: "Md. Karim",
      subjectBn: "Physics",
      subjectEn: "Physics",
      qualification: "MSc",
      departmentBn: "Science",
      departmentEn: "Science",
      phone: "01711111111",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(regularDb.collection("teachers").get());

  // Students: strictly Admin-only writes; non-admins blocked from creating/updating/deleting students
  await assertFails(
    regularDb.collection("students").doc("st_unauth").set({
      ownerId: ALICE_UID,
      studentId: "MKGS-2026-205",
      nameBn: "Alice",
      nameEn: "Alice",
      className: "Class 9",
      section: "Section A",
      roll: "205",
      bloodGroup: "O+",
      gpa: "Pending",
      dateOfBirth: "",
      gender: "Female",
      fatherName: "",
      motherName: "",
      guardianName: "Parent",
      emergencyPhone: "01722222222",
      address: "",
      admissionDate: "",
      academicYear: "2026",
      status: "Active",
      userId: "alice205",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("students").doc("st_alice").set({
      ownerId: ADMIN_UID,
      studentId: "MKGS-2026-205",
      nameBn: "Alice",
      nameEn: "Alice",
      className: "Class 9",
      section: "Section A",
      roll: "205",
      bloodGroup: "O+",
      gpa: "Pending",
      dateOfBirth: "",
      gender: "Female",
      fatherName: "",
      motherName: "",
      guardianName: "Parent",
      emergencyPhone: "01722222222",
      address: "",
      admissionDate: "",
      academicYear: "2026",
      status: "Active",
      userId: "alice205",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(bobDb.collection("students").doc("st_alice").get());
  await assertFails(regularDb.collection("students").doc("st_alice").delete());
  await assertSucceeds(adminDb.collection("students").doc("st_alice").get());

  // Blood Donors: strictly Admin-only writes; signed-in users can read available donors
  await assertFails(
    regularDb.collection("blood_donors").doc("donor_unauth").set({
      ownerId: ALICE_UID,
      nameBn: "Alice",
      nameEn: "Alice",
      bloodGroup: "O+",
      roleBn: "Student",
      roleEn: "Student",
      areaBn: "Kurigram",
      areaEn: "Kurigram",
      phone: "01722222222",
      available: true,
      consented: true,
      verified: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("blood_donors").doc("donor_1").set({
      ownerId: ADMIN_UID,
      nameBn: "Alice",
      nameEn: "Alice",
      bloodGroup: "O+",
      roleBn: "Student",
      roleEn: "Student",
      areaBn: "Kurigram",
      areaEn: "Kurigram",
      phone: "01722222222",
      available: true,
      consented: true,
      verified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("blood_donors").where("available", "==", true).get());
  await assertFails(bobDb.collection("blood_donors").doc("donor_1").delete());

  // Blood Requests: strictly Admin-only writes; signed-in users can read OPEN requests
  await assertFails(
    regularDb.collection("blood_requests").doc("breq_unauth").set({
      ownerId: ALICE_UID,
      patientName: "Karim Mia",
      bloodGroup: "AB-",
      unitsNeeded: "1 Bag",
      hospitalOrArea: "Kurigram Sadar",
      contactPhone: "01733333333",
      urgency: "Urgent",
      status: "OPEN",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("blood_requests").doc("breq_1").set({
      ownerId: ADMIN_UID,
      patientName: "Karim Mia",
      bloodGroup: "AB-",
      unitsNeeded: "1 Bag",
      hospitalOrArea: "Kurigram Sadar",
      contactPhone: "01733333333",
      urgency: "Urgent",
      status: "OPEN",
      createdAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("blood_requests").where("status", "==", "OPEN").get());
  await assertFails(bobDb.collection("blood_requests").doc("breq_1").delete());
});

test("Non-admins cannot set ADMIN/TEACHER portalMode and results/admit_cards enforce strict owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@school.edu",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@school.edu",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastTime(10000);

  // Regular user cannot create or update profile with ADMIN or TEACHER portalMode
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      portalMode: "ADMIN",
      preferredLanguage: "BN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      portalMode: "TEACHER",
      preferredLanguage: "BN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin creates a published result and admit card owned by ADMIN_UID (not Bob)
  await assertSucceeds(
    adminDb.collection("results").doc("res_104").set({
      ownerId: ADMIN_UID,
      studentId: "MKGS-2026-104",
      studentNameBn: "তাহমিদুর",
      studentNameEn: "Tahmidur",
      roll: "104",
      className: "Class 10",
      section: "Section A",
      examName: "Annual 2026",
      subjectMarksJson: "[]",
      totalMarks: 450,
      totalFullMarks: 500,
      gpa: "5.00",
      grade: "A+",
      position: "1st",
      remarksBn: "ভালো",
      remarksEn: "Good",
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("admit_cards").doc("ac_104").set({
      ownerId: ADMIN_UID,
      studentId: "MKGS-2026-104",
      studentNameBn: "তাহমিদুর",
      studentNameEn: "Tahmidur",
      className: "Class 10",
      section: "Section A",
      roll: "104",
      examName: "Annual 2026",
      examSession: "2026",
      examDateRange: "01 Dec - 09 Dec",
      examCenterEn: "Main Campus",
      instructionsEn: "Bring ID",
      published: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Another student (Bob) CANNOT read or list another student's result or admit card even when published == true
  await assertFails(bobDb.collection("results").doc("res_104").get());
  await assertFails(bobDb.collection("results").where("published", "==", true).get());
  await assertFails(bobDb.collection("admit_cards").doc("ac_104").get());
  await assertFails(bobDb.collection("admit_cards").where("published", "==", true).get());

  // Non-admins cannot mutate results or admit_cards
  await assertFails(bobDb.collection("results").doc("res_104").delete());
  await assertFails(aliceDb.collection("admit_cards").doc("ac_104").delete());

  // Admin can read both
  await assertSucceeds(adminDb.collection("results").doc("res_104").get());
  await assertSucceeds(adminDb.collection("admit_cards").doc("ac_104").get());
});

test("White-label school_config is readable by signed-in users and writable strictly by Master Admin", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const studentDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@school.edu",
    email_verified: true,
  }).firestore();
  const directorUid = "director_uid_1";
  const directorDb = testEnv.authenticatedContext(directorUid, {
    email: "director@school.edu",
    email_verified: true,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const ts = pastTime(10000);

  // Register a DIRECTOR in /admins (not MASTER_ADMIN) to verify even Directors cannot overwrite white-label school_config
  await assertSucceeds(
    adminDb.collection("admins").doc(directorUid).set({
      userId: directorUid,
      email: "director@school.edu",
      role: "DIRECTOR",
      createdAt: ts,
    })
  );

  const validConfigPayload = {
    ownerId: ADMIN_UID,
    schoolShortNameBn: "আইডিয়াল স্কুল",
    schoolShortNameEn: "Ideal School",
    schoolFullNameBn: "ঢাকা আইডিয়াল হাই স্কুল",
    schoolFullNameEn: "Dhaka Ideal High School",
    schoolCodePrefix: "DIHS",
    locationShortBn: "ঢাকা",
    locationShortEn: "Dhaka",
    eiinNumber: "108555",
    establishedYear: "1998",
    bkashNumber: "01799-112233",
    nagadNumber: "01899-445566",
    rocketNumber: "01999-7788990",
    heroTitleBn: "স্বাগতম ঢাকা আইডিয়াল হাই স্কুল",
    heroTitleEn: "Welcome to Dhaka Ideal High School",
    heroTaglineBn: "আধুনিক শিক্ষার ক্যাম্পাস",
    heroTaglineEn: "Modern education campus",
    heroBadgeBn: "স্বীকৃত শিক্ষা প্রতিষ্ঠান",
    heroBadgeEn: "Accredited Institution",
    principalNameBn: "ড. করিম উদ্দিন",
    principalNameEn: "Dr. Karim Uddin",
    principalDesignationBn: "প্রধান শিক্ষক",
    principalDesignationEn: "Principal",
    principalQuoteBn: "শিক্ষাই আলো",
    principalQuoteEn: "Education is light",
    addressBn: "মিরপুর, ঢাকা",
    addressEn: "Mirpur, Dhaka",
    officePhone: "+880 1799-000111",
    hotline: "16222",
    emergencyHelpline: "+880 1799-999111",
    email: "info@dihs.edu.bd",
    hoursBn: "রবি - বৃহঃ",
    hoursEn: "Sun - Thu",
    smsSenderId: "DIHS-SCHOOL",
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated read blocked
  await assertFails(unauthDb.collection("school_config").doc("institution").get());

  // Student and non-Master-Admin Director cannot write /school_config
  await assertFails(
    studentDb.collection("school_config").doc("institution").set({ ...validConfigPayload, ownerId: ALICE_UID })
  );
  await assertFails(
    directorDb.collection("school_config").doc("institution").set({ ...validConfigPayload, ownerId: directorUid })
  );

  // Master Admin creates /school_config/institution
  await assertSucceeds(adminDb.collection("school_config").doc("institution").set(validConfigPayload));

  // Signed-in users can read the institution config
  await assertSucceeds(studentDb.collection("school_config").doc("institution").get());

  // Non-Master-Admin Director cannot update it
  await assertFails(
    directorDb.collection("school_config").doc("institution").update({
      schoolFullNameEn: "Tampered School",
      updatedAt: pastTime(500),
    })
  );

  // Master Admin updates it cleanly
  await assertSucceeds(
    adminDb.collection("school_config").doc("institution").update({
      schoolShortNameEn: "DIHS Portal",
      updatedAt: pastTime(500),
    })
  );
});

