const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_teacher_1";
const BOB_UID = "bob_teacher_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

const pastDate = (offsetMs = 5000) => new Date(Date.now() - offsetMs);

test("Unauthenticated users cannot read or write any teacher collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("plans").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("students")
      .doc("stu_1")
      .set({
        userId: ALICE_UID,
        fullName: "Unauthorized Student",
        rollNumber: "101",
        classSection: "Grade 10-A",
        parentName: "Parent",
        mobileNumber: "+15550100",
        notes: "",
        createdAt: pastDate(),
        updatedAt: pastDate(),
      })
  );
});

test("Teacher profile: owner CRUD succeeds, cross-user PII read fails, ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Prof. Alice Carter",
      email: "alice@school.edu",
      schoolName: "Oakridge High",
      subject: "Mathematics",
      mobileNumber: "+1555019922",
      mobileVerified: true,
      notificationChannelPref: "WHATSAPP",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subject: "Calculus",
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field & createdAt tampering
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
});

test("Categories and PlannerItems: Kotlin-mirrored create, update, list, and @DocumentId guard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("categories")
      .doc("cat_lecture")
      .set({
        userId: ALICE_UID,
        name: "Lecture",
        colorHex: "#14534B",
        iconKey: "lecture",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("plans")
      .doc("plan_1")
      .set({
        userId: ALICE_UID,
        title: "Linear Algebra Intro",
        notes: "Cover matrices and determinants",
        dateKey: "2026-12-07",
        startTime: "09:30",
        durationMinutes: 60,
        categoryId: "cat_lecture",
        categoryName: "Lecture",
        categoryColorHex: "#14534B",
        classSection: "Grade 11-B",
        planType: "LECTURE",
        status: "PLANNED",
        reminderEnabled: true,
        reminderMinutesBefore: 15,
        createdAt: created,
        updatedAt: created,
      })
  );

  // List subcollection works for owner, fails for Bob
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("plans").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("plans").get()
  );

  // Partial status update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("plans")
      .doc("plan_1")
      .update({
        status: "COMPLETED",
        updatedAt: pastDate(1000),
      })
  );

  // Reject @DocumentId 'id' in payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("plans")
      .doc("plan_bad")
      .set({
        id: "plan_bad",
        userId: ALICE_UID,
        title: "Invalid ID field",
        notes: "",
        dateKey: "2026-12-07",
        startTime: "10:00",
        durationMinutes: 45,
        categoryId: "cat_lecture",
        categoryName: "Lecture",
        categoryColorHex: "#14534B",
        classSection: "Grade 11-B",
        planType: "LECTURE",
        status: "PLANNED",
        reminderEnabled: false,
        reminderMinutesBefore: 15,
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Students, Attendance, Assessments, and Grades: full lifecycle & validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("students")
      .doc("stu_1")
      .set({
        userId: ALICE_UID,
        fullName: "Maya Lin",
        rollNumber: "A-04",
        classSection: "Grade 11-B",
        parentName: "Wei Lin",
        mobileNumber: "+1555024411",
        notes: "Strong in calculus",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("attendance")
      .doc("2026-12-07_stu_1")
      .set({
        userId: ALICE_UID,
        studentId: "stu_1",
        studentName: "Maya Lin",
        classSection: "Grade 11-B",
        dateKey: "2026-12-07",
        status: "PRESENT",
        remark: "",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("assessments")
      .doc("asm_1")
      .set({
        userId: ALICE_UID,
        title: "Unit 3 Quiz",
        classSection: "Grade 11-B",
        dateKey: "2026-12-07",
        maxScore: 100,
        categoryName: "Quiz",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("grades")
      .doc("asm_1_stu_1")
      .set({
        userId: ALICE_UID,
        assessmentId: "asm_1",
        assessmentTitle: "Unit 3 Quiz",
        studentId: "stu_1",
        studentName: "Maya Lin",
        classSection: "Grade 11-B",
        score: 92.5,
        maxScore: 100,
        feedback: "Excellent matrix proofs",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Score exceeding maxScore must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("grades")
      .doc("asm_1_stu_bad")
      .set({
        userId: ALICE_UID,
        assessmentId: "asm_1",
        assessmentTitle: "Unit 3 Quiz",
        studentId: "stu_1",
        studentName: "Maya Lin",
        classSection: "Grade 11-B",
        score: 150,
        maxScore: 100,
        feedback: "",
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("Notification logs: scheduled transitions to DISPATCHED and locks terminal state", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .set({
        userId: ALICE_UID,
        studentId: "stu_1",
        studentName: "Maya Lin",
        recipientPhone: "+1555024411",
        channel: "WHATSAPP",
        message: "Maya scored 92.5/100 on Unit 3 Quiz and was present today.",
        scheduledAtMillis: Date.now() + 3600000,
        status: "SCHEDULED",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .update({
        status: "DISPATCHED",
        updatedAt: pastDate(1000),
      })
  );

  // Terminal state lock: cannot revert DISPATCHED back to SCHEDULED
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .update({
        status: "SCHEDULED",
        updatedAt: pastDate(500),
      })
  );
});
