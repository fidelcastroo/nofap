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
    streakStartAt: 1766500000000,
    favoriteTipIds: [0, 1, 60, 365],
    bedtimeReminderTime: "22:30",
    updatedAt: getServerTimestamp(db),
    ...overrides,
  };
}

function validNotePayload(db, overrides = {}) {
  const ts = getServerTimestamp(db);
  return {
    title: "Bugün sakin geçti",
    content: "Akşam yürüyüşü iyi geldi.",
    dateIso: "2026-12-24",
    clientCreatedAtMs: 1766550000000,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user cannot read, write, list, or delete users or notes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(unauthDb)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).delete());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").doc("n1").set(validNotePayload(unauthDb)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").doc("n1").delete());
});

test("Authenticated owner can CRUD users doc (without legacy contact fields) and delete own doc", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(docRef.set(validUserPayload(aliceDb)));
  await assertSucceeds(docRef.get());
  await assertSucceeds(
    docRef.update({
      dailyIntention: "Erken uyuyacağım.",
      streakResetAt: null,
      updatedAt: getServerTimestamp(aliceDb),
    })
  );
  await assertSucceeds(docRef.delete());
});

test("Authenticated owner can CRUD notes, save quick quote without title, and delete note", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const notesRef = aliceDb.collection("users").doc(ALICE_UID).collection("notes");

  // Full note
  await assertSucceeds(notesRef.doc("note_1").set(validNotePayload(aliceDb)));
  // Empty title quick quote allowed
  await assertSucceeds(notesRef.doc("note_2").set(validNotePayload(aliceDb, { title: "", content: "Sadece bugüne odaklan." })));
  // List on user-scoped subcollection works
  await assertSucceeds(notesRef.orderBy("createdAt", "desc").get());
  // Update preserves createdAt
  await assertSucceeds(
    notesRef.doc("note_1").update({
      title: "Güncellenmiş başlık",
      content: "Yeni içerik",
      updatedAt: getServerTimestamp(aliceDb),
    })
  );
  // Owner can delete note
  await assertSucceeds(notesRef.doc("note_1").delete());
});

test("Notes reject blank title+content, oversized fields, and createdAt tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const notesRef = aliceDb.collection("users").doc(ALICE_UID).collection("notes");

  await assertFails(notesRef.doc("bad_blank").set(validNotePayload(aliceDb, { title: "", content: "" })));
  await assertFails(notesRef.doc("bad_title").set(validNotePayload(aliceDb, { title: "a".repeat(121) })));
  await assertFails(notesRef.doc("bad_content").set(validNotePayload(aliceDb, { content: "a".repeat(4001) })));

  await assertSucceeds(notesRef.doc("note_ok").set(validNotePayload(aliceDb)));
  await assertFails(
    notesRef.doc("note_ok").update({
      createdAt: new Date(Date.now() - 60000),
      updatedAt: getServerTimestamp(aliceDb),
    })
  );
});

test("Cross-user access and deletion are blocked for both users and notes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validUserPayload(db));
    await db.collection("users").doc(BOB_UID).collection("notes").doc("bob_n1").set(validNotePayload(db));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("notes").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("notes").doc("bob_n1").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("notes").doc("bob_n1").delete());
});

test("Client clock timestamp, ghost fields, and >500-char relapse note are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserPayload(aliceDb, { updatedAt: new Date(Date.now() - 5000) })
    )
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(aliceDb, { isAdmin: true }))
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserPayload(aliceDb, {
        relapseDates: ["2026-12-23"],
        relapseHistory: [
          { date: "2026-12-23", timestamp: 1766500100000, note: "a".repeat(501), previousStreak: 5 },
        ],
      })
    )
  );
});

test("streakStartAt and favoriteTipIds enforce bounds and types", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("users").doc(ALICE_UID);

  // Valid update with boundary IDs 0 and 365
  await assertSucceeds(docRef.set(validUserPayload(aliceDb, { favoriteTipIds: [0, 365], streakStartAt: 1766500000000 })));
  await assertSucceeds(docRef.update({ favoriteTipIds: [], streakStartAt: null, updatedAt: getServerTimestamp(aliceDb) }));

  // Invalid streakStartAt
  await assertFails(docRef.set(validUserPayload(aliceDb, { streakStartAt: -1 })));
  await assertFails(docRef.set(validUserPayload(aliceDb, { streakStartAt: "12345" })));

  // Invalid favoriteTipIds: out-of-range, negative, non-int, oversized list
  await assertFails(docRef.set(validUserPayload(aliceDb, { favoriteTipIds: [366] })));
  await assertFails(docRef.set(validUserPayload(aliceDb, { favoriteTipIds: [-1] })));
  await assertFails(docRef.set(validUserPayload(aliceDb, { favoriteTipIds: ["1"] })));
  await assertFails(
    docRef.set(
      validUserPayload(aliceDb, {
        favoriteTipIds: Array.from({ length: 367 }, (_, i) => i % 366),
      })
    )
  );
});

