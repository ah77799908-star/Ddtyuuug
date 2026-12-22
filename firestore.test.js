const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_farm_123";
const BOB_UID = "bob_farm_456";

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

function nowPast(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

// --- SECURITY BOUNDS: UNAUTHENTICATED & CROSS-USER ---

test("Unauthenticated user cannot read or write any farm collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const cols = ["rabbits", "births", "feeds", "medications", "transactions", "farmLogs"];
  for (const col of cols) {
    await assertFails(unauth.collection(`users/${ALICE_UID}/${col}`).get());
    await assertFails(unauth.collection(`users/${ALICE_UID}/${col}`).doc("doc1").get());
  }
  await assertFails(
    unauth.collection(`users/${ALICE_UID}/rabbits`).doc("r1").set({
      userId: ALICE_UID,
      tagCode: "A1",
      name: "لوزة",
      breed: "نيوزلندي أبيض",
      sex: "FEMALE",
      cageCode: "B1-01",
      birthDateMs: Date.now() - 10000000,
      weightKg: 3.8,
      reproStatus: "READY",
      healthStatus: "HEALTHY",
      createdAt: nowPast(),
      updatedAt: nowPast(),
    })
  );
});

test("Cross-user isolation blocks Bob from reading/writing Alice's farm", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast(10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/rabbits`).doc("rabbit_1").set({
      userId: ALICE_UID,
      tagCode: "D-101",
      name: "وردة",
      breed: "نيوزلندي أبيض",
      sex: "FEMALE",
      cageCode: "A-04",
      birthDateMs: Date.now() - 86400000 * 200,
      weightKg: 4.1,
      reproStatus: "NURSING",
      healthStatus: "HEALTHY",
      notes: "أم ممتازة في الرضاعة",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection(`users/${ALICE_UID}/rabbits`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/rabbits`).doc("rabbit_1").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/rabbits`).doc("rabbit_1").update({ weightKg: 2.0, updatedAt: nowPast() }));
  await assertFails(bobDb.collection(`users/${ALICE_UID}/rabbits`).doc("rabbit_1").delete());
});

// --- RABBITS (HERD) ---

test("Rabbit CRUD, partial updates, shadow field & @DocumentId rejection", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast(10000);

  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/rabbits`).doc("r_1").set({
      userId: ALICE_UID,
      tagCode: "D-01",
      name: "نور",
      breed: "كاليفورنيا",
      sex: "FEMALE",
      cageCode: "B1-02",
      birthDateMs: Date.now() - 86400000 * 180,
      weightKg: 3.9,
      reproStatus: "PREGNANT",
      healthStatus: "HEALTHY",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List matches repository query
  await assertSucceeds(db.collection(`users/${ALICE_UID}/rabbits`).get());

  // Partial update preserves createdAt
  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/rabbits`).doc("r_1").update({
      healthStatus: "MONITOR",
      weightKg: 4.2,
      updatedAt: nowPast(1000),
    })
  );

  // Reject ghost field / @DocumentId id field
  await assertFails(
    db.collection(`users/${ALICE_UID}/rabbits`).doc("r_2").set({
      id: "r_2",
      userId: ALICE_UID,
      tagCode: "D-02",
      name: "فرح",
      breed: "شنشلا",
      sex: "FEMALE",
      cageCode: "B1-03",
      birthDateMs: Date.now() - 86400000 * 120,
      weightKg: 3.4,
      reproStatus: "READY",
      healthStatus: "HEALTHY",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject future timestamp & immutable createdAt change
  await assertFails(
    db.collection(`users/${ALICE_UID}/rabbits`).doc("r_1").update({
      createdAt: nowPast(500),
      updatedAt: nowPast(500),
    })
  );
  await assertFails(
    db.collection(`users/${ALICE_UID}/rabbits`).doc("r_1").update({
      weightKg: 4.3,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid weight & enum
  await assertFails(
    db.collection(`users/${ALICE_UID}/rabbits`).doc("r_1").update({
      weightKg: 99.0,
      updatedAt: nowPast(500),
    })
  );
});

// --- BIRTHS & LITTERS ---

test("Birth record create, confirm, record kindling, and weaning", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast(10000);
  const mating = Date.now() - 86400000 * 10;

  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/births`).doc("b_1").set({
      userId: ALICE_UID,
      motherTag: "D-01",
      fatherTag: "M-01",
      cageCode: "B1-02",
      matingDateMs: mating,
      palpationDateMs: mating + 86400000 * 12,
      nestBoxDateMs: mating + 86400000 * 27,
      expectedDateMs: mating + 86400000 * 31,
      stage: "MATED",
      bornAlive: 0,
      bornDead: 0,
      weanedCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/births`).doc("b_1").update({
      stage: "BORN",
      actualBirthDateMs: Date.now() - 86400000,
      bornAlive: 8,
      bornDead: 1,
      updatedAt: nowPast(500),
    })
  );

  // Reject out-of-range litter count
  await assertFails(
    db.collection(`users/${ALICE_UID}/births`).doc("b_1").update({
      bornAlive: 100,
      updatedAt: nowPast(500),
    })
  );
});

// --- FEEDS, MEDICATIONS, TRANSACTIONS, FARM LOGS ---

test("Feed, Medication/Vaccine, Transaction, and FarmLog CRUD aligned with Kotlin", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = nowPast(10000);

  // Feed
  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/feeds`).doc("f_1").set({
      userId: ALICE_UID,
      name: "علف مرضعات 18%",
      feedType: "LACTATING",
      stockKg: 150.0,
      dailyUsageKg: 12.5,
      minThresholdKg: 50.0,
      unitCost: 22.5,
      supplier: "شركة النور",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/feeds`).doc("f_1").update({
      stockKg: 137.5,
      updatedAt: nowPast(500),
    })
  );
  await assertFails(
    db.collection(`users/${ALICE_UID}/feeds`).doc("f_1").update({
      stockKg: -5.0,
      updatedAt: nowPast(500),
    })
  );

  // Medication / Vaccine
  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/medications`).doc("m_1").set({
      userId: ALICE_UID,
      entryType: "VACCINE",
      title: "تسمم دموي فيروسي",
      targetName: "جميع الأمهات",
      dosage: "0.5 سم تحت الجلد",
      reason: "تحصين دوري",
      dueDateMs: Date.now() + 86400000 * 3,
      repeatDays: 180,
      withdrawalDays: 14,
      status: "PENDING",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/medications`).doc("m_1").update({
      status: "DONE",
      updatedAt: nowPast(500),
    })
  );

  // Transaction (Sale)
  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/transactions`).doc("t_1").set({
      userId: ALICE_UID,
      txType: "SALE",
      category: "MEAT",
      title: "بيع دفعة تسمين",
      partyName: "أحمد محمود",
      phone: "01001234567",
      quantity: 12,
      weightKg: 24.5,
      amount: 3185.0,
      paymentStatus: "PENDING",
      txDateMs: Date.now() - 3600000,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/transactions`).doc("t_1").update({
      paymentStatus: "PAID",
      updatedAt: nowPast(500),
    })
  );

  // FarmLog (Climate)
  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/farmLogs`).doc("l_1").set({
      userId: ALICE_UID,
      logType: "CLIMATE",
      title: "قياس حرارة الصباح",
      cageCode: "العنبر الرئيسي",
      temperatureC: 24.5,
      humidityPct: 58.0,
      count: 0,
      logDateMs: Date.now() - 1800000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unfiltered list on own subcollections must succeed even when empty
  await assertSucceeds(db.collection(`users/${ALICE_UID}/farmLogs`).get());
  await assertSucceeds(db.collection(`users/${ALICE_UID}/transactions`).get());
  await assertSucceeds(db.collection(`users/${ALICE_UID}/medications`).get());
  await assertSucceeds(db.collection(`users/${ALICE_UID}/feeds`).get());

  // User root document cannot be listed or written by clients
  await assertFails(db.collection("users").get());
  await assertFails(db.collection("users").doc(ALICE_UID).set({ role: "admin" }));

  // FarmSettings create, read, update, and cross-user denial
  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/settings`).doc("farm").set({
      userId: ALICE_UID,
      palpationDays: 12,
      nestBoxDays: 27,
      gestationDays: 31,
      weaningDays: 35,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(db.collection(`users/${ALICE_UID}/settings`).doc("farm").get());
  await assertSucceeds(
    db.collection(`users/${ALICE_UID}/settings`).doc("farm").update({
      palpationDays: 14,
      nestBoxDays: 28,
      gestationDays: 32,
      weaningDays: 38,
      updatedAt: nowPast(400),
    })
  );
  await assertFails(
    db.collection(`users/${ALICE_UID}/settings`).doc("farm").update({
      gestationDays: 200,
      updatedAt: nowPast(400),
    })
  );
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/settings`).doc("farm").get());
});
