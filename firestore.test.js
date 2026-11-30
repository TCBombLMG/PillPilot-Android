const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validMedicationPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "Lisinopril",
    dosage: "10 mg",
    form: "TABLET",
    stockCount: 30,
    refillThreshold: 7,
    doseAmount: 1,
    reminderTimes: ["08:00", "20:00"],
    colorKey: "BLUE",
    notes: "Take with water",
    active: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validDoseLogPayload(uid, medId = "med_1", overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    medicationId: medId,
    medicationName: "Lisinopril",
    dosage: "10 mg",
    dateKey: "2026-11-29",
    slotTime: "08:00",
    doseAmount: 1,
    status: "TAKEN",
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

test("Unauthenticated users cannot read or write medications or doseLogs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("medications").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("medications").doc("med_1").set(
      validMedicationPayload(ALICE_UID)
    )
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("doseLogs").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("doseLogs").doc("2026-11-29_med_1_0800").set(
      validDoseLogPayload(ALICE_UID)
    )
  );
});

test("Owner can create, list, partial update stock/details, and delete medications", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const medsCol = aliceDb.collection("users").doc(ALICE_UID).collection("medications");

  // Empty collection list succeeds (no resource.data reference in allow list)
  await assertSucceeds(medsCol.get());

  // Create medication
  await assertSucceeds(medsCol.doc("med_1").set(validMedicationPayload(ALICE_UID)));

  // List populated collection succeeds
  await assertSucceeds(medsCol.get());

  // Quick stock update succeeds
  await assertSucceeds(
    medsCol.doc("med_1").update({
      stockCount: 29,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Full medication details update succeeds
  await assertSucceeds(
    medsCol.doc("med_1").update({
      name: "Lisinopril XR",
      dosage: "20 mg",
      stockCount: 60,
      refillThreshold: 10,
      reminderTimes: ["09:00"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete succeeds
  await assertSucceeds(medsCol.doc("med_1").delete());
});

test("Owner can create, list, update, and delete doseLogs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const logsCol = aliceDb.collection("users").doc(ALICE_UID).collection("doseLogs");
  const logId = "2026-11-29_med_1_0800";

  await assertSucceeds(logsCol.get());
  await assertSucceeds(logsCol.doc(logId).set(validDoseLogPayload(ALICE_UID)));
  await assertSucceeds(
    logsCol.where("dateKey", "==", "2026-11-29").get()
  );

  // Toggle status from TAKEN to SKIPPED
  await assertSucceeds(
    logsCol.doc(logId).update({
      status: "SKIPPED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Undo log via delete
  await assertSucceeds(logsCol.doc(logId).delete());
});

test("Cross-user access is strictly denied for medications and doseLogs", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const bobDb = context.firestore();
    await bobDb.collection("users").doc(BOB_UID).collection("medications").doc("bob_med").set(
      validMedicationPayload(BOB_UID)
    );
    await bobDb.collection("users").doc(BOB_UID).collection("doseLogs").doc("2026-11-29_bob_med_0800").set(
      validDoseLogPayload(BOB_UID, "bob_med")
    );
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("medications").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("medications").doc("bob_med").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("medications").doc("bob_med").update({
      stockCount: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("doseLogs").get()
  );
});

test("Validation & shadow update protections reject malformed or tampered payloads", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const medsCol = aliceDb.collection("users").doc(ALICE_UID).collection("medications");
  const logsCol = aliceDb.collection("users").doc(ALICE_UID).collection("doseLogs");

  // Reject @DocumentId 'id' field in payload
  await assertFails(
    medsCol.doc("med_bad_id").set(validMedicationPayload(ALICE_UID, { id: "med_bad_id" }))
  );

  // Reject ghost/shadow field
  await assertFails(
    medsCol.doc("med_ghost").set(validMedicationPayload(ALICE_UID, { isVerified: true }))
  );

  // Reject negative stockCount
  await assertFails(
    medsCol.doc("med_neg").set(validMedicationPayload(ALICE_UID, { stockCount: -1 }))
  );

  // Reject invalid time format
  await assertFails(
    medsCol.doc("med_bad_time").set(validMedicationPayload(ALICE_UID, { reminderTimes: ["25:99"] }))
  );

  // Reject future timestamp
  await assertFails(
    medsCol.doc("med_future").set(
      validMedicationPayload(ALICE_UID, { createdAt: new Date(Date.now() + 120000) })
    )
  );

  // Create valid doc, then test immutable createdAt & ghost field on update
  await assertSucceeds(medsCol.doc("med_1").set(validMedicationPayload(ALICE_UID)));
  await assertFails(
    medsCol.doc("med_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    medsCol.doc("med_1").update({
      stockCount: 25,
      ghostField: "bad",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid doseLog status and dateKey
  await assertFails(
    logsCol.doc("bad_log").set(validDoseLogPayload(ALICE_UID, "med_1", { status: "UNKNOWN" }))
  );
  await assertFails(
    logsCol.doc("bad_date").set(validDoseLogPayload(ALICE_UID, "med_1", { dateKey: "11-29-2026" }))
  );
});
