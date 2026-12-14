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

test("Unauthenticated user cannot read or write any FocusFlow collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("study_sessions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("daily_todos").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("subjects").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("chapters").get());
});

test("Owner can create, list, edit duration, and delete study_sessions; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const sessionsRef = aliceDb.collection("users").doc(ALICE_UID).collection("study_sessions");

  await assertSucceeds(sessionsRef.get());
  await assertSucceeds(
    sessionsRef.doc("sess_1").set({
      userId: ALICE_UID,
      subject: "Thermodynamics",
      note: "Stopwatch session",
      durationMinutes: 45,
      dateKey: "2026-12-14",
      linkedTaskTitle: "Review flashcards",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    sessionsRef.doc("sess_1").update({
      durationMinutes: 60,
      note: "Extended review",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    sessionsRef.doc("sess_2").set({
      id: "sess_2",
      userId: ALICE_UID,
      subject: "Physics",
      note: "",
      durationMinutes: 25,
      dateKey: "2026-12-14",
      linkedTaskTitle: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(sessionsRef.doc("sess_1").delete());
});

test("Owner can manage custom subjects and chapters/topics; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const subjectsRef = aliceDb.collection("users").doc(ALICE_UID).collection("subjects");
  const chaptersRef = aliceDb.collection("users").doc(ALICE_UID).collection("chapters");

  await assertSucceeds(
    subjectsRef.doc("sub_1").set({
      userId: ALICE_UID,
      name: "Linear Algebra",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    chaptersRef.doc("chap_1").set({
      userId: ALICE_UID,
      subjectId: "sub_1",
      title: "Eigenvalues and Eigenvectors",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    chaptersRef.doc("chap_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating parent subjectId on chapter update
  await assertFails(
    chaptersRef.doc("chap_1").update({
      subjectId: "sub_other",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("subjects").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("chapters").get());
});

test("Owner can manage daily_todos and settings with notepadText", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").set({
      userId: ALICE_UID,
      dailyGoalMinutes: 120,
      notepadText: "Remember Gauss's law integral",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("preferences").update({
      notepadText: "Updated quick note",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_todos").doc("todo_1").set({
      userId: ALICE_UID,
      title: "Finish problem set",
      subject: "Linear Algebra",
      targetMinutes: 30,
      completed: false,
      dateKey: "2026-12-14",
      createdAt: created,
      updatedAt: created,
    })
  );
});
