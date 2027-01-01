const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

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

function validBackupPayload(uid, createdAt = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    version: 1,
    saltBase64: "c2FsdF92YWx1ZV8xMjM0",
    ivBase64: "aXZfdmFsdWVfMTIzNDU2",
    cipherBase64: "ZW5jcnlwdGVkX3BheWxvYWRfYnl0ZXM=",
    taskCount: 5,
    entryCount: 12,
    photoCount: 3,
    currentStreak: 4,
    highestRank: "MOTIVATED",
    createdAt,
    updatedAt: createdAt,
  };
}

function validPhotoPayload(uid, dateKey, createdAt = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    dateKey,
    saltBase64: "c2FsdF92YWx1ZV8xMjM0",
    ivBase64: "aXZfdmFsdWVfMTIzNDU2",
    cipherBase64: "ZW5jcnlwdGVkX2pwZWdfYnl0ZXM=",
    createdAt,
    updatedAt: createdAt,
  };
}

test("Unauthenticated users cannot read or write backups or photos", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/backups`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/backups`).doc("latest").set(validBackupPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/photo_backups`).doc("2027-01-01").set(validPhotoPayload(ALICE_UID, "2027-01-01"))
  );
});

test("Owner can create, read, list, update, and delete encrypted backup", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection(`users/${ALICE_UID}/backups`).doc("latest");
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(ref.set(validBackupPayload(ALICE_UID, created)));
  await assertSucceeds(ref.get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/backups`).get());
  await assertSucceeds(
    ref.update({
      taskCount: 8,
      currentStreak: 10,
      highestRank: "DISCIPLINED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(ref.delete());
});

test("Cross-user access and privilege/shadow fields are rejected", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection(`users/${BOB_UID}/backups`).doc("latest").set(validBackupPayload(BOB_UID));
    await ctx.firestore().collection(`users/${BOB_UID}/photo_backups`).doc("2027-01-01").set(validPhotoPayload(BOB_UID, "2027-01-01"));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/backups`).doc("latest").get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/backups`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/photo_backups`).doc("2027-01-01").get());

  // Shadow extra field
  const shadow = { ...validBackupPayload(ALICE_UID), isAdmin: true };
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/backups`).doc("latest").set(shadow));

  // Invalid rank enum
  const badRank = { ...validBackupPayload(ALICE_UID), highestRank: "GODLIKE" };
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/backups`).doc("latest").set(badRank));

  // Tampered future timestamp
  const future = validBackupPayload(ALICE_UID, new Date(Date.now() + 60000));
  await assertFails(aliceDb.collection(`users/${ALICE_UID}/backups`).doc("latest").set(future));

  // Immutable createdAt mutation on update
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/backups`).doc("latest").set(validBackupPayload(ALICE_UID)));
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/backups`).doc("latest").update({
      createdAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Photo backup enforces YYYY-MM-DD key parity and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/photo_backups`).doc("2027-01-01").set(validPhotoPayload(ALICE_UID, "2027-01-01"))
  );
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/photo_backups`).get());
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/photo_backups`).doc("bad-date").set(validPhotoPayload(ALICE_UID, "bad-date"))
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/photo_backups`).doc("2027-01-02").set(validPhotoPayload(ALICE_UID, "2027-01-01"))
  );
});
