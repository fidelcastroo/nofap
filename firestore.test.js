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

function getServerTimestamp(db) {
  if (db.app && db.app.firebase && db.app.firebase.firestore && db.app.firebase.firestore.FieldValue) {
    return db.app.firebase.firestore.FieldValue.serverTimestamp();
  }
  throw new Error("Could not resolve FieldValue.serverTimestamp() from @firebase/rules-unit-testing");
}

function validUserPayload(db, overrides = {}) {
  return {
    cleanDates: ["2026-12-22", "2026-12-23"],
    relapseDates: [],
    relapseHistory: [],
    currentStreak: 2,
    longestStreak: 2,
    goalDays: 90,
    dailyIntention: "Telefonu yatak odasının dışında bırakacağım.",
    intentionDate: "2026-12-23",
    urgeTimestamps: [1766500000000],
    urgesOvercomeCount: 1,
    unlockedBadges: { streak_1: "2026-12-22", urge_1: "2026-12-23" },
    trustedContactName: "Mehmet",
    trustedContactPhone: "+905551112233",
    bedtimeReminderTime: "22:30",
    updatedAt: getServerTimestamp(db),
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read, write, list, or delete users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(unauthDb))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).delete());
});

test("Authenticated owner can create, read, update with serverTimestamp, and delete own doc", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(docRef.set(validUserPayload(aliceDb)));
  await assertSucceeds(docRef.get());

  // Partial update preserving schema + serverTimestamp
  await assertSucceeds(
    docRef.update({
      dailyIntention: "Erken uyuyacağım.",
      updatedAt: getServerTimestamp(aliceDb),
    })
  );

  // Separate delete rule allows owner to delete own document
  await assertSucceeds(docRef.delete());
});

test("Authenticated user cannot list /users or access another user's document", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validUserPayload(db));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set(validUserPayload(aliceDb))
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
});

test("Client clock timestamp (non-serverTimestamp) is rejected by updatedAt == request.time", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserPayload(aliceDb, {
        updatedAt: new Date(Date.now() - 5000),
      })
    )
  );
});

test("Ghost field and invalid relapseHistory.note (>500 chars) are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserPayload(aliceDb, {
        isAdmin: true,
      })
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserPayload(aliceDb, {
        relapseDates: ["2026-12-23"],
        streakResetAt: 1766500100000,
        relapseHistory: [
          {
            date: "2026-12-23",
            timestamp: 1766500100000,
            note: "Geç saatte telefonla kaldım.",
            previousStreak: 5,
          },
        ],
      })
    )
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserPayload(aliceDb, {
        relapseDates: ["2026-12-23"],
        relapseHistory: [
          {
            date: "2026-12-23",
            timestamp: 1766500100000,
            note: "a".repeat(501),
            previousStreak: 5,
          },
        ],
      })
    )
  );
});

test("Optional bedtimeReminderTime accepts null or HH:mm, rejects invalid format", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserPayload(aliceDb, { bedtimeReminderTime: null })
    )
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserPayload(aliceDb, { bedtimeReminderTime: "25:99" })
    )
  );
});
