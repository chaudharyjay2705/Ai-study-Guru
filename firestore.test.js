const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      title: "Unauth Note",
      subject: "Math",
      topic: "Algebra",
      educationLevel: "Class 10",
      noteType: "SHORT",
      language: "ENGLISH",
      content: "Body",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and update user profile; cross-user and ghost fields fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav",
      educationLevel: "Class 10",
      preferredLanguage: "ENGLISH",
      darkMode: false,
      dailyGoalMinutes: 45,
      streakDays: 1,
      totalLessonsCompleted: 0,
      totalMinutesStudied: 0,
      lastStudyDate: "2026-12-27",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid partial update
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "HINDI",
      darkMode: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read and write
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject listing root users
  await assertFails(alice.collection("users").get());
});

test("User profile supports email and HTTPS photoUrl and blocks invalid or cross-user PII access", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Create profile including email & HTTPS Google photo URL
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav Sharma",
      email: "aarav@example.com",
      photoUrl: "https://lh3.googleusercontent.com/a/avatar123",
      educationLevel: "Class 10",
      preferredLanguage: "ENGLISH",
      darkMode: false,
      dailyGoalMinutes: 45,
      streakDays: 1,
      totalLessonsCompleted: 0,
      totalMinutesStudied: 0,
      lastStudyDate: "2026-12-27",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update of email & empty photoUrl succeeds
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      email: "aarav.sharma@example.com",
      photoUrl: "",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject non-HTTPS photoUrl
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      photoUrl: "http://insecure.example.com/avatar.png",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject oversized email (>254) and photoUrl (>1000)
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      email: "a".repeat(255),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      photoUrl: "https://example.com/" + "x".repeat(1000),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user cannot read or overwrite PII
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      email: "attacker@example.com",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Notes CRUD matches Kotlin payload and blocks id field & future timestamps", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 10000);

  // Empty subcollection list must succeed for owner
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("notes").get());

  // Create valid note (no @DocumentId `id` field)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      title: "Newton's Laws",
      subject: "Physics",
      topic: "Laws of Motion",
      educationLevel: "Class 11",
      noteType: "DETAILED",
      language: "ENGLISH",
      content: "First law states inertia...",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject extra `id` field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("notes").doc("note_2").set({
      id: "note_2",
      userId: ALICE_UID,
      title: "Bad Note",
      subject: "Physics",
      topic: "Motion",
      educationLevel: "Class 11",
      noteType: "SHORT",
      language: "ENGLISH",
      content: "Body",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("notes").doc("note_3").set({
      userId: ALICE_UID,
      title: "Future Note",
      subject: "Math",
      topic: "Calc",
      educationLevel: "Class 12",
      noteType: "SHORT",
      language: "ENGLISH",
      content: "Body",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user denied
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").delete());

  // Owner delete succeeds
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").delete());
});

test("Quiz attempts enforce bounds and immutability", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("quiz_attempts").doc("att_1").set({
      userId: ALICE_UID,
      mode: "QUIZ",
      topic: "Organic Chemistry",
      subject: "Chemistry",
      score: 4,
      totalQuestions: 5,
      timeSpentSeconds: 120,
      language: "ENGLISH",
      createdAt: past,
    })
  );

  // Score > totalQuestions must fail
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("quiz_attempts").doc("att_2").set({
      userId: ALICE_UID,
      mode: "MOCK_TEST",
      topic: "Physics",
      subject: "Physics",
      score: 12,
      totalQuestions: 10,
      timeSpentSeconds: 300,
      language: "ENGLISH",
      createdAt: past,
    })
  );

  // Updates are immutable
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("quiz_attempts").doc("att_1").update({
      score: 5,
    })
  );
});

test("Study tasks and study logs support owner create and partial updates", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("study_tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "Revise Trigonometry",
      subject: "Mathematics",
      dueDate: "2026-12-28",
      durationMinutes: 45,
      completed: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("study_tasks").doc("task_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("study_logs").doc("2026-12-27").set({
      userId: ALICE_UID,
      dateKey: "2026-12-27",
      minutesStudied: 35,
      lessonsCompleted: 2,
      quizzesCompleted: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("study_logs").doc("2026-12-27").update({
      minutesStudied: 50,
      lessonsCompleted: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid log bounds rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("study_logs").doc("2026-12-28").set({
      userId: ALICE_UID,
      dateKey: "2026-12-28",
      minutesStudied: 2000,
      lessonsCompleted: 0,
      quizzesCompleted: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
});
