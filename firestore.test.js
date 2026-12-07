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

function validCircuitPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Rangkaian DOL Kontaktor",
    description: "Starter motor 1 fasa dengan self-holding",
    category: "INDUSTRIAL",
    componentCount: 4,
    wireCount: 5,
    components: [
      { id: "c1", type: "POWER_1P", label: "PLN 220V", x: 100.0, y: 80.0, active: true },
      { id: "c2", type: "MCB_1P", label: "MCB 16A", x: 240.0, y: 80.0, active: true },
    ],
    wires: [
      { id: "w1", fromComponentId: "c1", fromTerminalId: "L", toComponentId: "c2", toTerminalId: "IN", colorType: "PHASE_L1" },
    ],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validLabPayload(uid, labId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    labId: labId,
    completed: true,
    score: 100,
    attempts: 1,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user: cannot read or write circuits or labProgress", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("circuits").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("labProgress").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("circuits").doc("circuit_1")
      .set(validCircuitPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("labProgress").doc("lab_1")
      .set(validLabPayload(ALICE_UID, "lab_1"))
  );
});

test("Authenticated owner: valid circuit create, list, partial update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const circuitsRef = aliceDb.collection("users").doc(ALICE_UID).collection("circuits");

  await assertSucceeds(circuitsRef.doc("circuit_1").set(validCircuitPayload(ALICE_UID)));
  await assertSucceeds(circuitsRef.get());

  await assertSucceeds(
    circuitsRef.doc("circuit_1").update({
      title: "Rangkaian DOL Revisi",
      wireCount: 6,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(circuitsRef.doc("circuit_1").delete());
});

test("Authenticated owner: valid labProgress create and update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const labsRef = aliceDb.collection("users").doc(ALICE_UID).collection("labProgress");

  await assertSucceeds(labsRef.doc("lab_1_saklar").set(validLabPayload(ALICE_UID, "lab_1_saklar")));
  await assertSucceeds(labsRef.get());
  await assertSucceeds(
    labsRef.doc("lab_1_saklar").update({
      score: 95,
      attempts: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read, create, update, or delete Alice data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("circuits").doc("c_alice")
      .set(validCircuitPayload(ALICE_UID));
    await db.collection("users").doc(ALICE_UID).collection("labProgress").doc("lab_1")
      .set(validLabPayload(ALICE_UID, "lab_1"));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("circuits").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("circuits").doc("c_alice").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("circuits").doc("c_alice")
      .update({ title: "Hijacked", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("circuits").doc("c_alice").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("labProgress").doc("lab_1").get());
});

test("Security bounds: reject ghost fields, extra @DocumentId id, future timestamps, immutable createdAt changes, and invalid enums", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const circuitsRef = aliceDb.collection("users").doc(ALICE_UID).collection("circuits");

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    circuitsRef.doc("bad_id").set(validCircuitPayload(ALICE_UID, { id: "bad_id" }))
  );

  // Ghost field rejected
  await assertFails(
    circuitsRef.doc("bad_ghost").set(validCircuitPayload(ALICE_UID, { isAdmin: true }))
  );

  // Invalid category enum rejected
  await assertFails(
    circuitsRef.doc("bad_cat").set(validCircuitPayload(ALICE_UID, { category: "UNKNOWN" }))
  );

  // Future timestamp rejected
  await assertFails(
    circuitsRef.doc("bad_time").set(validCircuitPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Create valid doc, then try mutating createdAt or userId
  await assertSucceeds(circuitsRef.doc("c_immut").set(validCircuitPayload(ALICE_UID)));
  await assertFails(
    circuitsRef.doc("c_immut").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    circuitsRef.doc("c_immut").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
