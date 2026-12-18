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

test("Unauthenticated user: denied read and write on all paths", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("category_stats").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("game_sessions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      totalScore: 0,
      highScore: 0,
      gamesPlayed: 0,
      totalCorrect: 0,
      totalAnswered: 0,
      bestStreak: 0,
      dailyChallengesCompleted: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner: create, update, and get UserProfile with Kotlin-mirrored payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      totalScore: 0,
      highScore: 0,
      gamesPlayed: 0,
      totalCorrect: 0,
      totalAnswered: 0,
      bestStreak: 0,
      dailyChallengesCompleted: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update mirroring Kotlin after completing a daily challenge
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalScore: 950,
      highScore: 950,
      gamesPlayed: 1,
      totalCorrect: 8,
      totalAnswered: 10,
      bestStreak: 5,
      dailyChallengesCompleted: 1,
      lastDailyDate: "2026-12-17",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject tampering with createdAt or userId or extra ghost fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalCorrect: 12,
      totalAnswered: 10,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Alice cannot read or write Bob's profile, stats, or sessions", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const now = new Date(Date.now() - 5000);
    await db.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      totalScore: 500,
      highScore: 500,
      gamesPlayed: 1,
      totalCorrect: 5,
      totalAnswered: 10,
      bestStreak: 3,
      dailyChallengesCompleted: 0,
      createdAt: now,
      updatedAt: now,
    });
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("category_stats")
      .doc("HISTORY")
      .set({
        categoryId: "HISTORY",
        bestScore: 500,
        gamesPlayed: 1,
        totalCorrect: 5,
        totalAnswered: 10,
        bestStreak: 3,
        createdAt: now,
        updatedAt: now,
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      totalScore: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("category_stats").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("game_sessions").get()
  );
});

test("CategoryStat & GameSession: valid Kotlin writes, list queries, and validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // CategoryStat create & update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("category_stats")
      .doc("FOOTBALL")
      .set({
        categoryId: "FOOTBALL",
        bestScore: 840,
        gamesPlayed: 1,
        totalCorrect: 7,
        totalAnswered: 10,
        bestStreak: 4,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("category_stats")
      .doc("FOOTBALL")
      .update({
        bestScore: 1020,
        gamesPlayed: 2,
        totalCorrect: 16,
        totalAnswered: 20,
        bestStreak: 6,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // List category_stats succeeds for owner (including empty or populated)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("category_stats").get()
  );

  // Reject mismatched categoryId or invalid enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("category_stats")
      .doc("INVALID_CAT")
      .set({
        categoryId: "INVALID_CAT",
        bestScore: 100,
        gamesPlayed: 1,
        totalCorrect: 1,
        totalAnswered: 1,
        bestStreak: 1,
        createdAt: now,
        updatedAt: now,
      })
  );

  // GameSession create & query (matches Kotlin repository query)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("game_sessions")
      .doc("sess_1")
      .set({
        mode: "DAILY_CHALLENGE",
        categoryId: "DAILY",
        score: 950,
        correctCount: 8,
        totalQuestions: 10,
        maxStreak: 5,
        avgTimeLeftSec: 11.4,
        dailyDateKey: "2026-12-17",
        createdAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("game_sessions")
      .orderBy("createdAt", "desc")
      .limit(15)
      .get()
  );

  // Reject @DocumentId `id` field in payload, future timestamp, or session mutation
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("game_sessions")
      .doc("sess_2")
      .set({
        id: "sess_2",
        mode: "QUICK_PLAY",
        categoryId: "ALL",
        score: 500,
        correctCount: 5,
        totalQuestions: 10,
        maxStreak: 2,
        avgTimeLeftSec: 8.0,
        createdAt: now,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("game_sessions")
      .doc("sess_3")
      .set({
        mode: "QUICK_PLAY",
        categoryId: "ALL",
        score: 500,
        correctCount: 5,
        totalQuestions: 10,
        maxStreak: 2,
        avgTimeLeftSec: 8.0,
        createdAt: new Date(Date.now() + 60000),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("game_sessions")
      .doc("sess_1")
      .update({ score: 9999 })
  );
});
