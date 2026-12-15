const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";

const MASTER_UID = "master_uid";
const MASTER_EMAIL = "mijanurrahmanmiraj2006@gmail.com";

const PORI_A_UID = "porichalok_a_uid";
const PORI_A_EMAIL = "porichalok.a@school.edu";

const PORI_B_UID = "porichalok_b_uid";
const PORI_B_EMAIL = "porichalok.b@school.edu";

const TEACHER_A_UID = "teacher_a_uid";
const TEACHER_A_EMAIL = "teacher.a@school.edu";

const USER_A_UID = "user_a_uid";
const USER_A_EMAIL = "student.a@school.edu";

const USER_B_UID = "user_b_uid";
const USER_B_EMAIL = "student.b@school.edu";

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

async function seedTwoSchoolsAndRoles() {
  const ts = pastTime(15000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(MASTER_UID).set({
      userId: MASTER_UID,
      name: "Miraj Master",
      emailOrPhone: MASTER_EMAIL,
      emailLower: MASTER_EMAIL,
      role: "master_admin",
      schoolId: "ALL",
      schoolName: "All Schools",
      assignmentId: "",
      createdBy: MASTER_UID,
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("schools").doc("sch_alpha").set({
      schoolName: "Alpha High School",
      schoolCode: "101001",
      address: "Dhaka",
      directorUid: PORI_A_UID,
      directorName: "Porichalok Alpha",
      directorEmail: PORI_A_EMAIL,
      isActive: true,
      createdBy: MASTER_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("schools").doc("sch_beta").set({
      schoolName: "Beta Academy",
      schoolCode: "202002",
      address: "Kurigram",
      directorUid: PORI_B_UID,
      directorName: "Porichalok Beta",
      directorEmail: PORI_B_EMAIL,
      isActive: true,
      createdBy: MASTER_UID,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(PORI_A_UID).set({
      userId: PORI_A_UID,
      name: "Porichalok Alpha",
      emailOrPhone: PORI_A_EMAIL,
      emailLower: PORI_A_EMAIL,
      role: "porichalok",
      schoolId: "sch_alpha",
      schoolName: "Alpha High School",
      assignmentId: "asg_pori_a",
      createdBy: MASTER_UID,
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(PORI_B_UID).set({
      userId: PORI_B_UID,
      name: "Porichalok Beta",
      emailOrPhone: PORI_B_EMAIL,
      emailLower: PORI_B_EMAIL,
      role: "porichalok",
      schoolId: "sch_beta",
      schoolName: "Beta Academy",
      assignmentId: "asg_pori_b",
      createdBy: MASTER_UID,
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(TEACHER_A_UID).set({
      userId: TEACHER_A_UID,
      name: "Teacher Alpha",
      emailOrPhone: TEACHER_A_EMAIL,
      emailLower: TEACHER_A_EMAIL,
      role: "teacher_admin",
      schoolId: "sch_alpha",
      schoolName: "Alpha High School",
      assignmentId: "asg_teacher_a",
      createdBy: PORI_A_UID,
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(USER_A_UID).set({
      userId: USER_A_UID,
      name: "Student Alpha",
      emailOrPhone: USER_A_EMAIL,
      emailLower: USER_A_EMAIL,
      role: "user",
      schoolId: "sch_alpha",
      schoolName: "Alpha High School",
      assignmentId: "asg_user_a",
      createdBy: PORI_A_UID,
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(USER_B_UID).set({
      userId: USER_B_UID,
      name: "Student Beta",
      emailOrPhone: USER_B_EMAIL,
      emailLower: USER_B_EMAIL,
      role: "user",
      schoolId: "sch_beta",
      schoolName: "Beta Academy",
      assignmentId: "asg_user_b",
      createdBy: PORI_B_UID,
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("schools").doc("sch_alpha").collection("students").doc("st_a1").set({
      ownerId: PORI_A_UID,
      schoolId: "sch_alpha",
      name: "Rafi Ahmed",
      roll: "101",
      className: "Class 10",
      section: "A",
      idCardCode: "ALPHA-101",
      parentPhone: "+8801711000111",
      guardianName: "Kamal Ahmed",
      bloodGroup: "O+",
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("schools").doc("sch_beta").collection("students").doc("st_b1").set({
      ownerId: PORI_B_UID,
      schoolId: "sch_beta",
      name: "Nusrat Jahan",
      roll: "201",
      className: "Class 9",
      section: "B",
      idCardCode: "BETA-201",
      parentPhone: "+8801811000222",
      guardianName: "Halima Khatun",
      bloodGroup: "A+",
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("schools").doc("sch_alpha").collection("notices").doc("nt_a_pub").set({
      ownerId: PORI_A_UID,
      schoolId: "sch_alpha",
      title: "Alpha Holiday",
      body: "Closed tomorrow",
      category: "Admin",
      dateLabel: "2026-11-30",
      urgent: false,
      published: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("schools").doc("sch_alpha").collection("notices").doc("nt_a_draft").set({
      ownerId: PORI_A_UID,
      schoolId: "sch_alpha",
      title: "Alpha Draft",
      body: "Internal",
      category: "Admin",
      dateLabel: "2026-11-30",
      urgent: false,
      published: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

test("Unauthenticated users cannot read or write any collection or school subtree", async () => {
  await seedTwoSchoolsAndRoles();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("schools").get());
  await assertFails(unauthDb.collection("schools").doc("sch_alpha").get());
  await assertFails(unauthDb.collection("schools").doc("sch_alpha").collection("students").get());
  await assertFails(unauthDb.collection("schools").doc("sch_alpha").collection("attendance").get());
  await assertFails(unauthDb.collection("users").doc(USER_A_UID).get());
});

test("Master Admin can create multiple schools, assign Porichaloks, and read/manage all schools", async () => {
  const masterDb = testEnv.authenticatedContext(MASTER_UID, { email: MASTER_EMAIL, email_verified: true }).firestore();
  const ts = pastTime(5000);

  await assertSucceeds(
    masterDb.collection("schools").doc("sch_gamma").set({
      schoolName: "Gamma Collegiate School",
      schoolCode: "303003",
      address: "Rangpur",
      directorUid: "",
      directorName: "Dr. Hasan",
      directorEmail: "hasan.porichalok@gmail.com",
      isActive: true,
      createdBy: MASTER_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    masterDb.collection("role_assignments").doc("asg_gamma_pori").set({
      name: "Dr. Hasan",
      emailLower: "hasan.porichalok@gmail.com",
      emailOrPhone: "hasan.porichalok@gmail.com",
      role: "porichalok",
      schoolId: "sch_gamma",
      schoolName: "Gamma Collegiate School",
      teacherDocId: "",
      claimedUid: "",
      createdBy: MASTER_UID,
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(masterDb.collection("schools").get());
  await assertSucceeds(masterDb.collection("schools").doc("sch_gamma").collection("students").get());
});

test("Email assignment claiming allows verified invitee to claim exact assigned role and blocks spoofing/escalation", async () => {
  const masterDb = testEnv.authenticatedContext(MASTER_UID, { email: MASTER_EMAIL, email_verified: true }).firestore();
  const ts = pastTime(5000);

  await assertSucceeds(
    masterDb.collection("role_assignments").doc("asg_new_pori").set({
      name: "Karim Director",
      emailLower: "karim@school.edu",
      emailOrPhone: "karim@school.edu",
      role: "porichalok",
      schoolId: "sch_alpha",
      schoolName: "Alpha High School",
      teacherDocId: "",
      claimedUid: "",
      createdBy: MASTER_UID,
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const spoofedDb = testEnv.authenticatedContext("spoof_uid", { email: "karim@school.edu", email_verified: false }).firestore();
  const wrongEmailDb = testEnv.authenticatedContext("wrong_uid", { email: "attacker@school.edu", email_verified: true }).firestore();
  const validKarimDb = testEnv.authenticatedContext("karim_uid", { email: "karim@school.edu", email_verified: true }).firestore();

  // Unverified email cannot claim
  await assertFails(
    spoofedDb.collection("users").doc("spoof_uid").set({
      userId: "spoof_uid",
      name: "Karim Director",
      emailOrPhone: "karim@school.edu",
      emailLower: "karim@school.edu",
      role: "porichalok",
      schoolId: "sch_alpha",
      schoolName: "Alpha High School",
      assignmentId: "asg_new_pori",
      createdBy: "spoof_uid",
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Different email cannot claim Karim's assignment or self-assign teacher_admin/porichalok
  await assertFails(
    wrongEmailDb.collection("users").doc("wrong_uid").set({
      userId: "wrong_uid",
      name: "Attacker",
      emailOrPhone: "attacker@school.edu",
      emailLower: "attacker@school.edu",
      role: "porichalok",
      schoolId: "sch_alpha",
      schoolName: "Alpha High School",
      assignmentId: "asg_new_pori",
      createdBy: "wrong_uid",
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    wrongEmailDb.collection("users").doc("wrong_uid").set({
      userId: "wrong_uid",
      name: "Attacker",
      emailOrPhone: "attacker@school.edu",
      emailLower: "attacker@school.edu",
      role: "teacher_admin",
      schoolId: "sch_alpha",
      schoolName: "Alpha High School",
      assignmentId: "",
      createdBy: "wrong_uid",
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Verified Karim queries his assignment and claims his profile
  await assertSucceeds(validKarimDb.collection("role_assignments").where("emailLower", "==", "karim@school.edu").get());
  await assertSucceeds(
    validKarimDb.collection("users").doc("karim_uid").set({
      userId: "karim_uid",
      name: "Karim Director",
      emailOrPhone: "karim@school.edu",
      emailLower: "karim@school.edu",
      role: "porichalok",
      schoolId: "sch_alpha",
      schoolName: "Alpha High School",
      assignmentId: "asg_new_pori",
      createdBy: "karim_uid",
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Porichalok is strictly locked to own schoolId, can create 20+ Teacher Admins, and is blocked from other schools", async () => {
  await seedTwoSchoolsAndRoles();
  const poriADb = testEnv.authenticatedContext(PORI_A_UID, { email: PORI_A_EMAIL, email_verified: true }).firestore();
  const ts = pastTime(5000);

  // Can read own school, cannot list all schools or read sch_beta
  await assertSucceeds(poriADb.collection("schools").doc("sch_alpha").get());
  await assertFails(poriADb.collection("schools").get());
  await assertFails(poriADb.collection("schools").doc("sch_beta").get());
  await assertFails(poriADb.collection("schools").doc("sch_beta").collection("students").get());
  await assertFails(poriADb.collection("schools").doc("sch_beta").collection("teachers").get());
  await assertFails(poriADb.collection("schools").doc("sch_beta").collection("attendance").get());

  // Can create 20 Teacher Admins inside sch_alpha
  for (let i = 1; i <= 20; i++) {
    const tEmail = `teacher${i}@alpha.edu`;
    await assertSucceeds(
      poriADb.collection("schools").doc("sch_alpha").collection("teachers").doc(`t_${i}`).set({
        ownerId: PORI_A_UID,
        schoolId: "sch_alpha",
        userId: "",
        assignmentId: `asg_t_${i}`,
        name: `Teacher ${i}`,
        emailOrPhone: tEmail,
        subject: "CSE",
        phone: "01700000000",
        qualification: "B.Sc",
        isActive: true,
        createdBy: PORI_A_UID,
        createdAt: ts,
        updatedAt: ts,
      })
    );
    await assertSucceeds(
      poriADb.collection("role_assignments").doc(`asg_t_${i}`).set({
        name: `Teacher ${i}`,
        emailLower: tEmail,
        emailOrPhone: tEmail,
        role: "teacher_admin",
        schoolId: "sch_alpha",
        schoolName: "Alpha High School",
        teacherDocId: `t_${i}`,
        claimedUid: "",
        createdBy: PORI_A_UID,
        isActive: true,
        createdAt: ts,
        updatedAt: ts,
      })
    );
  }

  // Porichalok CANNOT create a porichalok or master_admin assignment, or a teacher in sch_beta
  await assertFails(
    poriADb.collection("role_assignments").doc("asg_escalate").set({
      name: "Bad Pori",
      emailLower: "bad@alpha.edu",
      emailOrPhone: "bad@alpha.edu",
      role: "porichalok",
      schoolId: "sch_alpha",
      schoolName: "Alpha High School",
      teacherDocId: "",
      claimedUid: "",
      createdBy: PORI_A_UID,
      isActive: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    poriADb.collection("schools").doc("sch_beta").collection("teachers").doc("t_bad").set({
      ownerId: PORI_A_UID,
      schoolId: "sch_beta",
      userId: "",
      assignmentId: "",
      name: "Intruder",
      emailOrPhone: "intruder@beta.edu",
      subject: "Math",
      phone: "017",
      qualification: "MSc",
      isActive: true,
      createdBy: PORI_A_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Teacher Admin can scan/create attendance and mark smsSent=true inside own school only; blocked from teachers CRUD and other schools", async () => {
  await seedTwoSchoolsAndRoles();
  const teacherADb = testEnv.authenticatedContext(TEACHER_A_UID, { email: TEACHER_A_EMAIL, email_verified: true }).firestore();
  const ts = pastTime(5000);

  await assertSucceeds(teacherADb.collection("schools").doc("sch_alpha").collection("students").get());
  await assertFails(teacherADb.collection("schools").doc("sch_beta").collection("students").get());

  // Cannot create/delete teachers
  await assertFails(
    teacherADb.collection("schools").doc("sch_alpha").collection("teachers").doc("t_unauth").set({
      ownerId: TEACHER_A_UID,
      schoolId: "sch_alpha",
      userId: "",
      assignmentId: "",
      name: "Rogue",
      emailOrPhone: "rogue@alpha.edu",
      subject: "Art",
      phone: "017",
      qualification: "BA",
      isActive: true,
      createdBy: TEACHER_A_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Can record attendance and update smsSent=true
  await assertSucceeds(
    teacherADb.collection("schools").doc("sch_alpha").collection("attendance").doc("att_1").set({
      ownerId: TEACHER_A_UID,
      schoolId: "sch_alpha",
      studentId: "st_a1",
      studentName: "Rafi Ahmed",
      roll: "101",
      className: "Class 10",
      idCardCode: "ALPHA-101",
      parentPhone: "+8801711000111",
      date: "2026-11-30",
      time: "09:15 AM",
      status: "Present",
      scannedBy: TEACHER_A_UID,
      scannedByName: "Teacher Alpha",
      smsSent: false,
      smsStatusNote: "Dispatching SIM SMS",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    teacherADb.collection("schools").doc("sch_alpha").collection("attendance").doc("att_1").update({
      smsSent: true,
      smsStatusNote: "SIM SMS sent to +8801711000111",
      updatedAt: pastTime(1000),
    })
  );

  // Cannot delete attendance or write to sch_beta attendance
  await assertFails(teacherADb.collection("schools").doc("sch_alpha").collection("attendance").doc("att_1").delete());
  await assertFails(
    teacherADb.collection("schools").doc("sch_beta").collection("attendance").doc("att_b").set({
      ownerId: TEACHER_A_UID,
      schoolId: "sch_beta",
      studentId: "st_b1",
      studentName: "Nusrat",
      roll: "201",
      className: "Class 9",
      idCardCode: "BETA-201",
      parentPhone: "+8801811000222",
      date: "2026-11-30",
      time: "09:15 AM",
      status: "Present",
      scannedBy: TEACHER_A_UID,
      scannedByName: "Teacher Alpha",
      smsSent: false,
      smsStatusNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("General User sees only own school published notices/records and cannot view other schools or mutate data", async () => {
  await seedTwoSchoolsAndRoles();
  const userADb = testEnv.authenticatedContext(USER_A_UID, { email: USER_A_EMAIL, email_verified: true }).firestore();

  await assertSucceeds(userADb.collection("schools").doc("sch_alpha").get());
  await assertSucceeds(
    userADb.collection("schools").doc("sch_alpha").collection("notices").where("published", "==", true).get()
  );

  // Draft notice and other school completely hidden
  await assertFails(userADb.collection("schools").doc("sch_alpha").collection("notices").doc("nt_a_draft").get());
  await assertFails(userADb.collection("schools").doc("sch_beta").get());
  await assertFails(userADb.collection("schools").doc("sch_beta").collection("students").get());
  await assertFails(userADb.collection("schools").doc("sch_beta").collection("notices").where("published", "==", true).get());

  // User cannot mutate school students or notices
  await assertFails(userADb.collection("schools").doc("sch_alpha").collection("students").doc("st_a1").delete());
  await assertFails(userADb.collection("schools").doc("sch_alpha").collection("notices").doc("nt_a_pub").delete());
});

test("User-scoped cloud workspace_docs: owner CRUD succeeds, cross-user and invalid payloads fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const userADb = testEnv.authenticatedContext(USER_A_UID, { email: USER_A_EMAIL, email_verified: true }).firestore();
  const userBDb = testEnv.authenticatedContext(USER_B_UID, { email: USER_B_EMAIL, email_verified: true }).firestore();
  const ts = pastTime(5000);

  const validIndexPayload = {
    userId: USER_A_UID,
    docType: "schools_index",
    path: "schools_index.json",
    payload: {
      schools: [{ schoolId: "sch_mkghs", schoolName: "Mogoal Basha K.G School" }],
      credentials: [],
    },
    sizeBytes: 128,
    createdAt: ts,
    updatedAt: ts,
  };

  // Unauthenticated cannot read or write
  await assertFails(unauthDb.collection("users").doc(USER_A_UID).collection("workspace_docs").get());
  await assertFails(
    unauthDb.collection("users").doc(USER_A_UID).collection("workspace_docs").doc("schools_index").set(validIndexPayload)
  );

  // Owner create, list, get, update succeed
  await assertSucceeds(
    userADb.collection("users").doc(USER_A_UID).collection("workspace_docs").doc("schools_index").set(validIndexPayload)
  );
  await assertSucceeds(
    userADb.collection("users").doc(USER_A_UID).collection("workspace_docs").get()
  );
  await assertSucceeds(
    userADb.collection("users").doc(USER_A_UID).collection("workspace_docs").doc("schools_index").get()
  );
  await assertSucceeds(
    userADb.collection("users").doc(USER_A_UID).collection("workspace_docs").doc("schools_index").update({
      payload: {
        schools: [
          { schoolId: "sch_mkghs", schoolName: "Mogoal Basha K.G School" },
          { schoolId: "sch_progoti", schoolName: "Progoti Model School" },
        ],
        credentials: [],
      },
      sizeBytes: 256,
      updatedAt: pastTime(1000),
    })
  );

  // Cross-user read, list, create, update, delete MUST fail
  await assertFails(userBDb.collection("users").doc(USER_A_UID).collection("workspace_docs").get());
  await assertFails(userBDb.collection("users").doc(USER_A_UID).collection("workspace_docs").doc("schools_index").get());
  await assertFails(
    userBDb.collection("users").doc(USER_A_UID).collection("workspace_docs").doc("schools_index").update({
      payload: { hijacked: true },
      sizeBytes: 20,
      updatedAt: pastTime(500),
    })
  );
  await assertFails(userBDb.collection("users").doc(USER_A_UID).collection("workspace_docs").doc("schools_index").delete());

  // Invalid payloads MUST fail (tampered future timestamp, immutable createdAt change, ghost key, invalid docType)
  await assertFails(
    userADb.collection("users").doc(USER_A_UID).collection("workspace_docs").doc("bad_ts").set({
      ...validIndexPayload,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  await assertFails(
    userADb.collection("users").doc(USER_A_UID).collection("workspace_docs").doc("schools_index").update({
      createdAt: pastTime(200),
      updatedAt: pastTime(200),
    })
  );
  await assertFails(
    userADb.collection("users").doc(USER_A_UID).collection("workspace_docs").doc("bad_type").set({
      ...validIndexPayload,
      docType: "unknown_type",
    })
  );
  await assertFails(
    userADb.collection("users").doc(USER_A_UID).collection("workspace_docs").doc("ghost_key").set({
      ...validIndexPayload,
      isAdmin: true,
    })
  );

  // Owner delete succeeds
  await assertSucceeds(
    userADb.collection("users").doc(USER_A_UID).collection("workspace_docs").doc("schools_index").delete()
  );
});

