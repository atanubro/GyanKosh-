const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_quiz_123";
const BOB_UID = "bob_quiz_456";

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

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

test("Unauthenticated user cannot read or write any QuizArena collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("questions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("history").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("competitions").get()
  );
  await assertFails(
    unauthDb.collection("leaderboard").where("publicVisible", "==", true).get()
  );
});

test("UserProfile: owner can create and update; cross-user and shadow fields denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      role: "QUIZMASTER",
      uiLanguage: "en",
      questionLanguage: "bn",
      totalQuizzes: 0,
      bestScore: 0,
      totalPoints: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalQuizzes: 1,
      bestScore: 540,
      totalPoints: 540,
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: pastDate(1000),
    })
  );

  // Ghost field & future timestamp denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bestScore: 999,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("CloudQuestion: owner CRUD succeeds; cross-user & invalid payloads denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("questions")
      .doc("q_101")
      .set({
        userId: ALICE_UID,
        topic: "Indian Constitution",
        subtopic: "Fundamental Rights",
        category: "Defence, Polity & Govt. Bodies",
        language: "en",
        difficulty: "MEDIUM",
        questionText: "Which Article guarantees Equality before Law in India?",
        optionA: "Article 12",
        optionB: "Article 14",
        optionC: "Article 19",
        optionD: "Article 21",
        correctIndex: 1,
        explanation: "Article 14 of the Indian Constitution guarantees equality before law.",
        sourceReference: "Constitution of India, Part III",
        verificationStatus: "VERIFIED",
        origin: "CUSTOM",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("questions").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("questions")
      .doc("q_101")
      .update({
        verificationStatus: "REPORTED",
        updatedAt: pastDate(1000),
      })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("questions").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("questions")
      .doc("q_101")
      .delete()
  );

  // Invalid correctIndex (>3) and @DocumentId `id` field denied
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("questions")
      .doc("q_bad")
      .set({
        id: "q_bad",
        userId: ALICE_UID,
        topic: "Geography",
        subtopic: "Rivers",
        category: "India, Geography & States",
        language: "en",
        difficulty: "EASY",
        questionText: "Longest river in India?",
        optionA: "Ganga",
        optionB: "Yamuna",
        optionC: "Godavari",
        optionD: "Narmada",
        correctIndex: 5,
        explanation: "Ganga is the longest river in India.",
        sourceReference: "Survey of India",
        verificationStatus: "VERIFIED",
        origin: "CUSTOM",
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

test("CompetitionHistory & ManagedCompetition: terminal state locking & ownership enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("history")
      .doc("hist_1")
      .set({
        userId: ALICE_UID,
        competitionName: "National GK Cup",
        topic: "Indian Independence",
        mode: "KBC_CHALLENGE",
        difficulty: "PROGRESSIVE",
        language: "en",
        totalQuestions: 60,
        attemptedCount: 58,
        correctCount: 52,
        incorrectCount: 6,
        skippedCount: 2,
        score: 500,
        accuracyPercent: 89.6,
        timeTakenSeconds: 740,
        rankLabel: "Grandmaster",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("competitions")
      .doc("comp_1")
      .set({
        userId: ALICE_UID,
        name: "Inter-College Quiz",
        topic: "General Science",
        mode: "HOST",
        difficulty: "MIXED",
        language: "en",
        questionCount: 60,
        timePerQuestionSec: 30,
        marksCorrect: 10,
        marksIncorrect: 2,
        negativeMarkingEnabled: true,
        lifelinesEnabled: true,
        status: "LIVE",
        participantNames: ["Team Alpha", "Team Beta"],
        participantScores: [20, 10],
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Transition LIVE -> COMPLETED succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("competitions")
      .doc("comp_1")
      .update({
        status: "COMPLETED",
        participantScores: [120, 90],
        updatedAt: pastDate(1000),
      })
  );

  // Terminal state lock: updating COMPLETED competition fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("competitions")
      .doc("comp_1")
      .update({
        participantScores: [999, 0],
        updatedAt: pastDate(500),
      })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("competitions").get()
  );
});

test("Leaderboard: filtered public query succeeds; unfiltered query & cross-user edit fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc("lb_alice_1").set({
      userId: ALICE_UID,
      displayName: "Alice",
      topic: "Geography",
      mode: "COMPETITION",
      score: 580,
      accuracyPercent: 96.7,
      totalQuestions: 60,
      publicVisible: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered query matching Kotlin repository succeeds for Bob
  await assertSucceeds(
    bobDb.collection("leaderboard").where("publicVisible", "==", true).get()
  );

  // Unfiltered query must fail
  await assertFails(bobDb.collection("leaderboard").get());

  // Bob cannot update or delete Alice's leaderboard entry
  await assertFails(
    bobDb.collection("leaderboard").doc("lb_alice_1").update({
      score: 0,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("leaderboard").doc("lb_alice_1").delete());
});
