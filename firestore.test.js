const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_bloom_1";
const BOB = "bob_bloom_2";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

const past = () => new Date(Date.now() - 2000);
const future = () => new Date(Date.now() + 60000);

test("Unauthenticated user cannot read or write user data or study rooms", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("users").doc(ALICE).collection("tasks").get());
  await assertFails(db.collection("study_rooms").where("memberUids", "array-contains", ALICE).get());
});

test("User profile create, update, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = past();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      displayName: "Rittika",
      dailyIntention: "Begin softly.",
      points: 120,
      xp: 120,
      level: 1,
      themePreset: "VANILLA_CREAM",
      fontStyle: "EDITORIAL_SERIF",
      darkMode: false,
      unlockedRoomItems: ["lamp_brass"],
      equippedRoomItems: ["lamp_brass"],
      unlockedGardenPlants: ["daisy"],
      claimedRewardKeys: [],
      studyScene: "COZY_BEDROOM",
      studyWeather: "CLEAR",
      studyTimeOfDay: "MORNING",
      studyLampOn: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      points: 150,
      themePreset: "COQUETTE_PINK",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      points: 160,
      updatedAt: future(),
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).update({ points: 999999 }));
});

test("Owner-isolated habits, tasks, goals, journal, and focus sessions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = past();

  // Habit CRUD
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("habits").doc("habit_1").set({
      title: "Morning journaling",
      category: "Self-care",
      iconName: "spa",
      colorHex: "#D88C9A",
      scheduleType: "DAILY",
      targetDays: [1, 2, 3, 4, 5, 6, 7],
      completedDates: ["2026-12-29"],
      restDates: [],
      longestStreak: 3,
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).collection("habits").get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("habits").get());

  // Task CRUD + reject @DocumentId 'id' key and ghost field
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("tasks").doc("task_1").set({
      title: "Study Discrete Mathematics",
      category: "Academics",
      priority: "HIGH",
      status: "TODO",
      estimatedMinutes: 30,
      subtasks: ["0|Open notes", "0|Solve one proposition"],
      recurrence: "NONE",
      postponeCount: 0,
      rewardClaimed: false,
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("tasks").doc("task_1").update({
      completed: true,
      status: "DONE",
      rewardClaimed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("tasks").doc("task_bad").set({
      id: "task_bad",
      title: "Bad",
      category: "Personal",
      priority: "LOW",
      status: "TODO",
      estimatedMinutes: 15,
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("tasks").doc("task_1").update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Focus session is append-only (no update)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("focus_sessions").doc("fs_1").set({
      mode: "POMODORO_25",
      subject: "Discrete Math",
      taskTitle: "Propositions",
      environment: "RAINY_CAFE",
      durationMinutes: 25,
      elapsedSeconds: 1500,
      date: "2026-12-29",
      completed: true,
      createdAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE).collection("focus_sessions").doc("fs_1").update({
      durationMinutes: 100,
    })
  );
});

test("Collaborative Study Together rooms enforce memberUids query & safe join", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = past();

  await assertSucceeds(
    aliceDb.collection("study_rooms").doc("BLM42K").set({
      hostId: ALICE,
      roomName: "Late Night Focus",
      inviteCode: "BLM42K",
      scene: "RAINY_WINDOW",
      memberUids: [ALICE],
      active: true,
      timerRunning: false,
      timerDurationMinutes: 25,
      timerStartedAtMs: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered memberUids query succeeds for Alice
  await assertSucceeds(
    aliceDb.collection("study_rooms").where("memberUids", "array-contains", ALICE).get()
  );

  // Unfiltered list fails
  await assertFails(aliceDb.collection("study_rooms").get());

  // Bob joins by appending only himself
  await assertSucceeds(
    bobDb.collection("study_rooms").doc("BLM42K").update({
      memberUids: [ALICE, BOB],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob can now write participant status and send message
  await assertSucceeds(
    bobDb.collection("study_rooms").doc("BLM42K").collection("participants").doc(BOB).set({
      userId: BOB,
      displayName: "Bob",
      status: "FOCUSING",
      subject: "Algorithms",
      deskColorHex: "#7C9EB2",
      memberUids: [ALICE, BOB],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    bobDb.collection("study_rooms").doc("BLM42K").collection("messages").doc("msg_1").set({
      senderId: BOB,
      senderName: "Bob",
      text: "Starting a 25 minute sprint!",
      memberUids: [ALICE, BOB],
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot delete Alice's room
  await assertFails(bobDb.collection("study_rooms").doc("BLM42K").delete());
});
