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

test("Unauthenticated user: cannot read, list, create, or delete catches", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("catches").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("catches").doc("catch_1").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("catches").doc("catch_1").set({
      userId: ALICE_UID,
      speciesName: "Levrek",
      thumbnailBase64: "dGVzdA==",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("catches").doc("catch_1").delete());
});

test("Authenticated owner: valid Kotlin catch create, list, get, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 1000);

  // Empty list query succeeds without undefined existing() property errors
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("catches").get()
  );

  // Valid create payload mirroring Kotlin CatchRepository (NO @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("catches").doc("catch_1").set({
      userId: ALICE_UID,
      speciesName: "Levrek",
      thumbnailBase64: "dGVzdA==",
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("catches").doc("catch_1").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("catches").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("catches").doc("catch_1").delete()
  );
});

test("Authenticated user: cannot access or modify another user's catches", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(BOB_UID).collection("catches").doc("bob_catch").set({
      userId: BOB_UID,
      speciesName: "Çipura",
      thumbnailBase64: "dGVzdA==",
      createdAt: new Date(Date.now() - 1000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("catches").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("catches").doc("bob_catch").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("catches").doc("alice_forged").set({
      userId: ALICE_UID,
      speciesName: "Levrek",
      thumbnailBase64: "dGVzdA==",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("catches").doc("bob_catch").delete());
});

test("Validation bounds: rejects extra id/shadow fields, future timestamps, empty or oversized strings, and updates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const validTime = new Date(Date.now() - 1000);

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("catches").doc("catch_bad_id").set({
      id: "catch_bad_id",
      userId: ALICE_UID,
      speciesName: "Levrek",
      thumbnailBase64: "dGVzdA==",
      createdAt: validTime,
    })
  );

  // Reject shadow field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("catches").doc("catch_shadow").set({
      userId: ALICE_UID,
      speciesName: "Levrek",
      thumbnailBase64: "dGVzdA==",
      createdAt: validTime,
      isAdmin: true,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("catches").doc("catch_future").set({
      userId: ALICE_UID,
      speciesName: "Levrek",
      thumbnailBase64: "dGVzdA==",
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Reject mismatched userId inside document body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("catches").doc("catch_spoof").set({
      userId: BOB_UID,
      speciesName: "Levrek",
      thumbnailBase64: "dGVzdA==",
      createdAt: validTime,
    })
  );

  // Reject empty speciesName
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("catches").doc("catch_empty_species").set({
      userId: ALICE_UID,
      speciesName: "",
      thumbnailBase64: "dGVzdA==",
      createdAt: validTime,
    })
  );

  // Reject oversized thumbnailBase64 (> 120000)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("catches").doc("catch_big_thumb").set({
      userId: ALICE_UID,
      speciesName: "Levrek",
      thumbnailBase64: "a".repeat(120001),
      createdAt: validTime,
    })
  );

  // Create valid doc and confirm update is rejected
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("catches").doc("catch_ok").set({
      userId: ALICE_UID,
      speciesName: "Palamut",
      thumbnailBase64: "dGVzdA==",
      createdAt: validTime,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("catches").doc("catch_ok").update({
      speciesName: "Hamsi",
    })
  );
});
