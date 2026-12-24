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

function userDb(uid, email = `${uid}@example.com`) {
  return testEnv
    .authenticatedContext(uid, { email, email_verified: true })
    .firestore();
}

function validDesignPayload(ownerId, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    ownerId,
    title: "Heavy Rolling Shutter",
    titleHi: "हैवी रोलिंग शटर",
    category: "SHUTTER",
    description: "Galvanized interlocking steel slats with heavy guide channels.",
    material: "Galvanized Iron (GI)",
    gauge: "18 Gauge",
    ratePerSqFt: 165,
    imageKey: "rolling_shutter",
    status: "PUBLISHED",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validOrderPayload(customerId, overrides = {}) {
  const now = new Date(Date.now() - 5000);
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
    customerNotes: "Need double lock ring and side guide paint.",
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

// --- AUTHENTICATION & UNFILTERED ACCESS ---

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("designs").where("status", "==", "PUBLISHED").get());
  await assertFails(unauthDb.collection("orders").where("customerId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("orders").doc("order_1").set(validOrderPayload(ALICE_UID))
  );
});

// --- USERS COLLECTION ---

test("User profile isolation and strict schema validation", async () => {
  const aliceDb = userDb(ALICE_UID);
  const bobDb = userDb(BOB_UID);
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Sharma",
      phone: "9988776655",
      address: "Sector 5",
      preferredLanguage: "HI",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "EN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot inject role / isAdmin field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
});

// --- DESIGNS COLLECTION ---

test("Only verified owner admin can create/update/delete designs; customers read published", async () => {
  const admin = ownerDb(true);
  const spoofedAdmin = ownerDb(false);
  const aliceDb = userDb(ALICE_UID);

  // Unverified email spoof rejected
  await assertFails(
    spoofedAdmin.collection("designs").doc("design_1").set(validDesignPayload(OWNER_UID))
  );

  // Regular customer cannot create design
  await assertFails(
    aliceDb.collection("designs").doc("design_1").set(validDesignPayload(ALICE_UID))
  );

  // Verified owner creates published and hidden designs
  await assertSucceeds(
    admin.collection("designs").doc("design_1").set(validDesignPayload(OWNER_UID))
  );
  await assertSucceeds(
    admin
      .collection("designs")
      .doc("design_hidden")
      .set(validDesignPayload(OWNER_UID, { status: "HIDDEN" }))
  );

  // Customer query aligned with rule (status == PUBLISHED) succeeds
  await assertSucceeds(
    aliceDb.collection("designs").where("status", "==", "PUBLISHED").get()
  );

  // Unfiltered designs query by customer fails
  await assertFails(aliceDb.collection("designs").get());
  // Hidden design direct get by customer fails
  await assertFails(aliceDb.collection("designs").doc("design_hidden").get());
  // Owner can list all designs including hidden
  await assertSucceeds(admin.collection("designs").get());

  // Owner updates rate
  await assertSucceeds(
    admin.collection("designs").doc("design_1").update({
      ratePerSqFt: 175,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Customer cannot update design
  await assertFails(
    aliceDb.collection("designs").doc("design_1").update({
      ratePerSqFt: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

// --- ORDERS COLLECTION ---

test("Customer order creation, measurement edit while pending, cancel, and PII isolation", async () => {
  const aliceDb = userDb(ALICE_UID);
  const bobDb = userDb(BOB_UID);
  const admin = ownerDb(true);

  // Customer cannot create an order with fake @DocumentId id field
  await assertFails(
    aliceDb.collection("orders").doc("ord_bad_id").set({
      ...validOrderPayload(ALICE_UID),
      id: "ord_bad_id",
    })
  );

  // Customer cannot self-quote or mark order COMPLETED on create
  await assertFails(
    aliceDb
      .collection("orders")
      .doc("ord_bad_quote")
      .set(validOrderPayload(ALICE_UID, { quotedPrice: 100 }))
  );
  await assertFails(
    aliceDb
      .collection("orders")
      .doc("ord_bad_status")
      .set(validOrderPayload(ALICE_UID, { status: "COMPLETED" }))
  );

  // Customer cannot submit future timestamp
  await assertFails(
    aliceDb
      .collection("orders")
      .doc("ord_future")
      .set(validOrderPayload(ALICE_UID, { createdAt: new Date(Date.now() + 120000) }))
  );

  // Valid customer create succeeds
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set(validOrderPayload(ALICE_UID))
  );

  // Customer can update measurements while PENDING
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      widthFt: 12,
      areaSqFt: 100,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer CANNOT set quotedPrice or ownerNote
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      quotedPrice: 500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer CANNOT inject ghost field
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob CANNOT read or update Alice's order (PII isolation)
  await assertFails(bobDb.collection("orders").doc("ord_1").get());
  await assertFails(
    bobDb.collection("orders").doc("ord_1").update({
      customerNotes: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice's scoped query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("orders").where("customerId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("orders").get());

  // Verified owner can list ALL orders and send quote + status update
  await assertSucceeds(admin.collection("orders").get());
  await assertSucceeds(
    admin.collection("orders").doc("ord_1").update({
      status: "QUOTED",
      quotedPrice: 16500,
      estimatedDays: 7,
      ownerNote: "Material available, can start tomorrow.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Once QUOTED, customer cannot silently alter measurements
  await assertFails(
    aliceDb.collection("orders").doc("ord_1").update({
      widthFt: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Once QUOTED, customer CAN cancel their own order
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner updates status cannot mutate immutable customerId or createdAt
  await assertFails(
    admin.collection("orders").doc("ord_1").update({
      customerId: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
