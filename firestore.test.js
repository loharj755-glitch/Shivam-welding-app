const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_laxmi_lal";
const OWNER_EMAIL = "loharj755@gmail.com";
const ALICE_UID = "customer_alice";
const BOB_UID = "customer_bob";
const WORKER_UID = "worker_raju";
const WORKER_EMAIL = "raju.welder@example.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ownerDb(emailVerified = true) {
  return testEnv
    .authenticatedContext(OWNER_UID, {
      email: OWNER_EMAIL,
      email_verified: emailVerified,
    })
    .firestore();
}

function userDb(uid, email = `${uid}@example.com`, emailVerified = true) {
  return testEnv
    .authenticatedContext(uid, { email, email_verified: emailVerified })
    .firestore();
}

function nowSafe() {
  return new Date(Date.now() - 5000);
}

function validDesignPayload(ownerId, overrides = {}) {
  const now = nowSafe();
  return {
    ownerId,
    title: "SS 304 Glass Balcony Railing",
    titleHi: "एसएस 304 बालकनी रेलिंग",
    category: "SS_RAILING",
    description: "Brushed stainless steel handrail with round balusters.",
    material: "Stainless Steel 304 (SS)",
    gauge: "18 Gauge (Standard)",
    ratePerSqFt: 650,
    rateUnit: "RFT",
    materialGroup: "STEEL",
    imageKey: "grill_railing",
    photoBase64: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
    status: "PUBLISHED",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validOrderPayload(customerId, overrides = {}) {
  const now = nowSafe();
  return {
    customerId,
    customerName: "Ramesh Patel",
    customerPhone: "9876543210",
    address: "Main Bazaar, Udaipur",
    category: "SHUTTER",
    designId: "design_shutter_1",
    designTitle: "Heavy Rolling Shutter",
    imageKey: "rolling_shutter",
    widthFt: 10,
    widthIn: 6,
    heightFt: 8,
    heightIn: 0,
    quantity: 1,
    areaSqFt: 84,
    material: "Galvanized Iron (GI)",
    gauge: "18 Gauge",
    customerNotes: "Need double lock ring.",
    ownerNote: "",
    quotedPrice: 0,
    advancePaid: 0,
    estimatedDays: 0,
    status: "PENDING",
    hasReferencePhoto: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validRatePayload(ownerId, overrides = {}) {
  const now = nowSafe();
  return {
    ownerId,
    nameEn: "MS Square Pipe Gate",
    nameHi: "लोहा पाइप मेन गेट",
    category: "GATE",
    materialGroup: "IRON",
    spec: "1.5\" Pipe / 16G",
    unit: "KG",
    rate: 115,
    sortOrder: 1,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validLedgerPayload(ownerId, overrides = {}) {
  const now = nowSafe();
  return {
    ownerId,
    partyName: "Mahesh Hardware",
    partyPhone: "9988776655",
    partyType: "SUPPLIER",
    entryType: "PAY_DUE",
    amount: 14500,
    note: "MS angle and pipe bill",
    linkedOrderId: "",
    dateIso: "2026-12-24",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validStockPayload(ownerId, overrides = {}) {
  const now = nowSafe();
  return {
    ownerId,
    nameEn: "MS Angle 40x40x5mm",
    nameHi: "एमएस एंगल 40x40",
    category: "IRON",
    unit: "PCS",
    quantity: 4,
    minQuantity: 10,
    lastRate: 620,
    supplierNote: "Shree Steel Mandi",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validWorkerPayload(ownerId, overrides = {}) {
  const now = nowSafe();
  return {
    ownerId,
    name: "Raju Lohar",
    phone: "9876500001",
    role: "WELDER",
    dailyWage: 650,
    email: WORKER_EMAIL,
    active: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validWorkerEntryPayload(ownerId, overrides = {}) {
  const now = nowSafe();
  return {
    ownerId,
    workerId: "w_1",
    workerName: "Raju Lohar",
    monthKey: "2026-12",
    dateIso: "2026-12-24",
    entryType: "PRESENT",
    amount: 650,
    note: "Full day shutter work",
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users denied on all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("designs").where("status", "==", "PUBLISHED").get());
  await assertFails(unauth.collection("rates").get());
  await assertFails(unauth.collection("orders").where("customerId", "==", ALICE_UID).get());
  await assertFails(unauth.collection("ledger_entries").get());
  await assertFails(unauth.collection("stock_items").get());
  await assertFails(unauth.collection("workers").get());
  await assertFails(unauth.collection("worker_entries").get());
});

test("Designs with photoBase64, SS categories, rateUnit, and access control", async () => {
  const admin = ownerDb(true);
  const alice = userDb(ALICE_UID);

  await assertSucceeds(admin.collection("designs").doc("d1").set(validDesignPayload(OWNER_UID)));
  await assertSucceeds(
    admin.collection("designs").doc("d_hidden").set(validDesignPayload(OWNER_UID, { status: "HIDDEN" }))
  );
  // Customer reads published only
  await assertSucceeds(alice.collection("designs").where("status", "==", "PUBLISHED").get());
  await assertFails(alice.collection("designs").doc("d_hidden").get());
  // Customer cannot write
  await assertFails(alice.collection("designs").doc("d2").set(validDesignPayload(ALICE_UID)));
  // Oversized photo rejected
  await assertFails(
    admin.collection("designs").doc("d_huge").set(validDesignPayload(OWNER_UID, { photoBase64: "x".repeat(360000) }))
  );
});

test("Rates card: signed-in read, owner-only write", async () => {
  const admin = ownerDb(true);
  const alice = userDb(ALICE_UID);

  await assertSucceeds(admin.collection("rates").doc("r1").set(validRatePayload(OWNER_UID)));
  await assertSucceeds(alice.collection("rates").get());
  await assertFails(alice.collection("rates").doc("r2").set(validRatePayload(ALICE_UID)));
  await assertFails(
    alice.collection("rates").doc("r1").update({ rate: 10, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertSucceeds(
    admin.collection("rates").doc("r1").update({ rate: 120, updatedAt: new Date(Date.now() - 1000) })
  );
});

test("Orders: owner profit/worker/delivery updates and customer isolation", async () => {
  const alice = userDb(ALICE_UID);
  const bob = userDb(BOB_UID);
  const admin = ownerDb(true);

  await assertSucceeds(alice.collection("orders").doc("o1").set(validOrderPayload(ALICE_UID)));
  await assertFails(bob.collection("orders").doc("o1").get());

  // Customer cannot set materialCost or assignedWorkerName
  await assertFails(
    alice.collection("orders").doc("o1").update({
      materialCost: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner updates profit, worker assignment, delivery date
  await assertSucceeds(
    admin.collection("orders").doc("o1").update({
      status: "IN_PROGRESS",
      quotedPrice: 18500,
      advancePaid: 5000,
      materialCost: 9200,
      laborCost: 2500,
      deliveryDate: "2026-12-30",
      assignedWorkerId: "w_1",
      assignedWorkerName: "Raju Lohar",
      rateUnit: "SQFT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Ledger, Stock, and Worker Entries are strictly admin-only", async () => {
  const admin = ownerDb(true);
  const alice = userDb(ALICE_UID);
  const worker = userDb(WORKER_UID, WORKER_EMAIL, true);

  // Ledger
  await assertSucceeds(admin.collection("ledger_entries").doc("l1").set(validLedgerPayload(OWNER_UID)));
  await assertFails(alice.collection("ledger_entries").get());
  await assertFails(worker.collection("ledger_entries").doc("l1").get());
  await assertFails(alice.collection("ledger_entries").doc("l2").set(validLedgerPayload(ALICE_UID)));

  // Stock
  await assertSucceeds(admin.collection("stock_items").doc("s1").set(validStockPayload(OWNER_UID)));
  await assertFails(alice.collection("stock_items").get());
  await assertFails(
    alice.collection("stock_items").doc("s1").update({ quantity: 99, updatedAt: new Date(Date.now() - 1000) })
  );
  await assertSucceeds(
    admin.collection("stock_items").doc("s1").update({ quantity: 12, updatedAt: new Date(Date.now() - 1000) })
  );

  // Worker entries
  await assertSucceeds(admin.collection("worker_entries").doc("we1").set(validWorkerEntryPayload(OWNER_UID)));
  await assertFails(worker.collection("worker_entries").get());
  await assertFails(alice.collection("worker_entries").doc("we2").set(validWorkerEntryPayload(ALICE_UID)));
});

test("Workers: admin full access; verified worker reads own record only", async () => {
  const admin = ownerDb(true);
  const alice = userDb(ALICE_UID);
  const worker = userDb(WORKER_UID, WORKER_EMAIL, true);
  const unverifiedWorker = userDb(WORKER_UID, WORKER_EMAIL, false);

  await assertSucceeds(admin.collection("workers").doc("w1").set(validWorkerPayload(OWNER_UID)));
  await assertSucceeds(worker.collection("workers").doc("w1").get());
  await assertFails(unverifiedWorker.collection("workers").doc("w1").get());
  await assertFails(alice.collection("workers").doc("w1").get());
  await assertFails(
    worker.collection("workers").doc("w1").update({ dailyWage: 5000, updatedAt: new Date(Date.now() - 1000) })
  );
});
