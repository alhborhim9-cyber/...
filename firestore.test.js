const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_study_123";
const BOB_UID = "bob_study_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validTask(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Mathematics: Algebra exercises",
    subject: "Mathematics",
    priority: "HIGH",
    status: "TODO",
    targetMinutes: 112,
    currentStageIndex: 0,
    completedStagesCount: 0,
    stages: [
      {
        id: "stage_1",
        title: "Preparation",
        description: "Organize materials and understand the goal.",
        durationMinutes: 2,
        type: "PREP",
        done: false,
      },
      {
        id: "stage_2",
        title: "Study Session 1",
        description: "Focused learning.",
        durationMinutes: 25,
        type: "STUDY",
        done: false,
      },
    ],
    notes: "Review quadratic equations first.",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validSession(uid, overrides = {}) {
  return {
    userId: uid,
    taskId: "task_1",
    taskTitle: "Mathematics: Algebra exercises",
    subject: "Mathematics",
    stageType: "STUDY",
    durationMinutes: 25,
    dayKey: "2026-12-23",
    createdAt: new Date(Date.now() - 2000),
    ...overrides,
  };
}

function validPrefs(uid, overrides = {}) {
  return {
    userId: uid,
    prepMinutes: 2,
    studyMinutes: 25,
    shortBreakMinutes: 5,
    longBreakMinutes: 15,
    reviewMinutes: 10,
    dailyGoalMinutes: 120,
    autoAdvance: true,
    soundEnabled: true,
    darkMode: true,
    updatedAt: new Date(Date.now() - 2000),
    ...overrides,
  };
}

function validQuiz(uid, overrides = {}) {
  return {
    userId: uid,
    topic: "Ohm's Law & Circuits",
    subject: "Physics",
    score: 4,
    totalQuestions: 5,
    createdAt: new Date(Date.now() - 2000),
    ...overrides,
  };
}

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any StudyFlow collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(db.doc(`users/${ALICE_UID}/tasks/task_1`).set(validTask(ALICE_UID)));
  await assertFails(db.collection(`users/${ALICE_UID}/sessions`).get());
  await assertFails(db.doc(`users/${ALICE_UID}/settings/preferences`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/quizzes`).get());
});

test("Owner can create, list, update, and delete study tasks; rejects ghost keys and immutable changes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const taskRef = aliceDb.doc(`users/${ALICE_UID}/tasks/task_1`);

  await assertSucceeds(taskRef.set(validTask(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/tasks`).get());

  // Valid partial update preserving createdAt & userId
  await assertSucceeds(
    taskRef.update({
      status: "IN_PROGRESS",
      currentStageIndex: 1,
      completedStagesCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field ("id" or "isAdmin")
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/tasks/task_2`).set({
      ...validTask(ALICE_UID),
      id: "task_2",
    })
  );
  await assertFails(taskRef.update({ isAdmin: true, updatedAt: new Date(Date.now() - 500) }));

  // Reject mutating createdAt
  await assertFails(
    taskRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/tasks/task_3`).set(
      validTask(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Reject cross-user access
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.doc(`users/${ALICE_UID}/tasks/task_1`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/tasks/task_1`).delete());

  await assertSucceeds(taskRef.delete());
});

test("Sessions, preferences, and quiz results enforce schema bounds and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Sessions
  const sessionRef = aliceDb.doc(`users/${ALICE_UID}/sessions/sess_1`);
  await assertSucceeds(sessionRef.set(validSession(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/sessions`).get());
  await assertFails(sessionRef.update({ durationMinutes: 90 }));
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/sessions/sess_bad`).set(
      validSession(ALICE_UID, { dayKey: "23-12-2026" })
    )
  );
  await assertFails(bobDb.doc(`users/${ALICE_UID}/sessions/sess_1`).get());

  // Preferences
  const prefsRef = aliceDb.doc(`users/${ALICE_UID}/settings/preferences`);
  await assertSucceeds(prefsRef.set(validPrefs(ALICE_UID)));
  await assertSucceeds(prefsRef.get());
  await assertSucceeds(
    prefsRef.update({
      studyMinutes: 45,
      darkMode: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.doc(`users/${ALICE_UID}/settings/other`).set(validPrefs(ALICE_UID)));
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/settings`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/settings/preferences`).get());

  // Quizzes
  const quizRef = aliceDb.doc(`users/${ALICE_UID}/quizzes/quiz_1`);
  await assertSucceeds(quizRef.set(validQuiz(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/quizzes`).get());
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/quizzes/quiz_bad`).set(
      validQuiz(ALICE_UID, { score: 6, totalQuestions: 5 })
    )
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/quizzes`).get());
});
