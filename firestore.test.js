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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function futureDate(offsetMs = 60000) {
  return new Date(Date.now() + offsetMs);
}

function validUserProfile(userId, overrides = {}) {
  const created = pastDate(10000);
  return {
    userId,
    displayName: "Alice",
    email: "alice@example.com",
    currencyCode: "INR",
    monthlyBudgetLimit: 50000,
    paymentMethods: ["UPI", "Credit Card", "Debit Card", "Cash", "Net Banking"],
    seededDefaults: true,
    createdAt: created,
    updatedAt: created,
    ...overrides,
  };
}

function validTransaction(userId, overrides = {}) {
  const created = pastDate(10000);
  return {
    userId,
    title: "Grocery Run",
    amount: 1250.5,
    type: "EXPENSE",
    categoryId: "groceries",
    categoryName: "Groceries",
    dateMillis: Date.now() - 2000,
    paymentMethod: "UPI",
    notes: "Weekly veggies",
    createdAt: created,
    updatedAt: created,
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("categories").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("budgets").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("savingsGoals").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("recurringTransactions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx1")
      .set(validTransaction(ALICE_UID))
  );
});

test("User profile: owner create/update works; cross-user read/write, ghost fields, and seededDefaults revert fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(aliceRef.set(validUserProfile(ALICE_UID)));

  // Partial update allowed fields
  await assertSucceeds(
    aliceRef.update({
      monthlyBudgetLimit: 60000,
      currencyCode: "USD",
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field on update
  await assertFails(
    aliceRef.update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject unsupported currency
  await assertFails(
    aliceRef.update({
      currencyCode: "BTC",
      updatedAt: pastDate(500),
    })
  );

  // Reject negative monthlyBudgetLimit
  await assertFails(
    aliceRef.update({
      monthlyBudgetLimit: -10,
      updatedAt: pastDate(500),
    })
  );

  // Reject reverting seededDefaults from true to false
  await assertFails(
    aliceRef.update({
      seededDefaults: false,
      updatedAt: pastDate(500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceRef.update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject userId spoofing
  await assertFails(
    aliceRef.update({
      userId: BOB_UID,
      updatedAt: pastDate(500),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      monthlyBudgetLimit: 100,
      updatedAt: pastDate(500),
    })
  );

  // Reject list on top-level users collection
  await assertFails(aliceDb.collection("users").get());
});

test("User profile paymentMethods: strictly validates size (1..20) and every element type/length", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(aliceRef.set(validUserProfile(ALICE_UID)));

  // Valid 20-element list succeeds
  const twentyMethods = Array.from({ length: 20 }, (_, i) => `Method ${i + 1}`);
  await assertSucceeds(
    aliceRef.update({
      paymentMethods: twentyMethods,
      updatedAt: pastDate(1000),
    })
  );

  // Reject empty list
  await assertFails(
    aliceRef.update({
      paymentMethods: [],
      updatedAt: pastDate(900),
    })
  );

  // Reject > 20 items
  const twentyOneMethods = Array.from({ length: 21 }, (_, i) => `Method ${i + 1}`);
  await assertFails(
    aliceRef.update({
      paymentMethods: twentyOneMethods,
      updatedAt: pastDate(800),
    })
  );

  // Reject empty string at index 0
  await assertFails(
    aliceRef.update({
      paymentMethods: ["", "UPI"],
      updatedAt: pastDate(700),
    })
  );

  // Reject non-string element beyond index 0 (slot 1 and slot 19)
  await assertFails(
    aliceRef.update({
      paymentMethods: ["UPI", 12345],
      updatedAt: pastDate(600),
    })
  );
  const badLastSlot = [...twentyMethods.slice(0, 19), { injected: true }];
  await assertFails(
    aliceRef.update({
      paymentMethods: badLastSlot,
      updatedAt: pastDate(500),
    })
  );

  // Reject oversized string (> 40 chars) beyond index 0
  await assertFails(
    aliceRef.update({
      paymentMethods: ["UPI", "A".repeat(41)],
      updatedAt: pastDate(400),
    })
  );

  // Reject non-list type
  await assertFails(
    aliceRef.update({
      paymentMethods: "UPI",
      updatedAt: pastDate(300),
    })
  );
});

test("Transactions: Kotlin-aligned create, optional fields, update, delete, bounds, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);
  const txRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("transactions")
    .doc("tx_1");

  await assertSucceeds(txRef.set(validTransaction(ALICE_UID)));

  // Create without optional fields + with recurringSourceId (matching Kotlin filterValues { it != null })
  const cleanRecurringTx = validTransaction(ALICE_UID, {
    recurringSourceId: "rec_netflix",
    receiptLocalPath: "/data/user/0/app/files/receipts/receipt_1.jpg",
  });
  delete cleanRecurringTx.notes;
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("rec_netflix_12345")
      .set(cleanRecurringTx)
  );

  // List subcollection succeeds for owner even with orderBy
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .orderBy("dateMillis", "desc")
      .get()
  );

  // Update succeeds
  await assertSucceeds(
    txRef.update({
      amount: 1300,
      notes: "Weekly veggies + fruit",
      updatedAt: pastDate(1000),
    })
  );

  // Reject @DocumentId `id` field in payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_bad_id")
      .set(validTransaction(ALICE_UID, { id: "tx_bad_id", createdAt: created, updatedAt: created }))
  );

  // Reject ghost field, invalid type, zero/negative/oversized amount, and future timestamp
  await assertFails(
    txRef.update({
      extraField: "bad",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    txRef.update({
      type: "TRANSFER",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    txRef.update({
      amount: 0,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    txRef.update({
      amount: -50,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    txRef.update({
      amount: 100000001,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    txRef.update({
      amount: NaN,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    txRef.update({
      amount: 500,
      updatedAt: futureDate(),
    })
  );

  // Reject explicit null on optional string field (Kotlin must filter nulls or delete)
  await assertFails(
    txRef.update({
      notes: null,
      updatedAt: pastDate(500),
    })
  );

  // Reject future createdAt on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_future")
      .set(validTransaction(ALICE_UID, { createdAt: futureDate(), updatedAt: futureDate() }))
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      amount: 1,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").delete()
  );
});

test("Categories, Budgets, SavingsGoals, RecurringTransactions, Notifications CRUD, bounds & isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Category
  const catRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("categories")
    .doc("food_dining");
  await assertSucceeds(
    catRef.set({
      userId: ALICE_UID,
      name: "Food & Dining",
      type: "EXPENSE",
      iconKey: "restaurant",
      colorHex: 4294934852,
      custom: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Cannot mutate `custom` flag after creation
  await assertFails(
    catRef.update({
      custom: true,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    catRef.update({
      name: "Dining Out",
      updatedAt: pastDate(500),
    })
  );

  // Budget (valid monthKey succeeds; invalid monthKey fails)
  const budgetRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("budgets")
    .doc("2026-12_food_dining");
  await assertSucceeds(
    budgetRef.set({
      userId: ALICE_UID,
      categoryId: "food_dining",
      categoryName: "Food & Dining",
      monthlyLimit: 8000,
      monthKey: "2026-12",
      alertThreshold80Sent: false,
      alertThreshold90Sent: false,
      alertThreshold100Sent: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    budgetRef.update({
      alertThreshold80Sent: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("budgets")
      .doc("bad_month_budget")
      .set({
        userId: ALICE_UID,
        categoryId: "food_dining",
        categoryName: "Food & Dining",
        monthlyLimit: 8000,
        monthKey: "2026-13",
        alertThreshold80Sent: false,
        alertThreshold90Sent: false,
        alertThreshold100Sent: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Savings Goal
  const goalRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("savingsGoals")
    .doc("goal_laptop");
  await assertSucceeds(
    goalRef.set({
      userId: ALICE_UID,
      title: "Buy a laptop",
      targetAmount: 85000,
      savedAmount: 15000,
      targetDateMillis: Date.now() + 86400000 * 90,
      iconKey: "laptop",
      colorHex: 4278556265,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    goalRef.update({
      savedAmount: 25000,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    goalRef.update({
      savedAmount: -100,
      updatedAt: pastDate(400),
    })
  );

  // Recurring Transaction
  const recRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("recurringTransactions")
    .doc("rec_netflix");
  await assertSucceeds(
    recRef.set({
      userId: ALICE_UID,
      title: "Netflix",
      amount: 649,
      type: "EXPENSE",
      categoryId: "entertainment",
      categoryName: "Entertainment",
      paymentMethod: "Credit Card",
      frequency: "MONTHLY",
      nextDueMillis: Date.now() + 86400000 * 10,
      subscription: true,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    recRef.update({
      frequency: "BIANNUAL",
      updatedAt: pastDate(400),
    })
  );

  // Notification
  const notifRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("notifications")
    .doc("notif_1");
  await assertSucceeds(
    notifRef.set({
      userId: ALICE_UID,
      title: "Budget Alert (80%)",
      message: "Food & Dining reached 80% of your monthly budget.",
      kind: "BUDGET_WARNING",
      read: false,
      eventKey: "budget_2026_12_food_dining_80",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    notifRef.update({
      read: true,
      updatedAt: pastDate(500),
    })
  );
  // Cannot tamper with notification title/message after creation
  await assertFails(
    notifRef.update({
      title: "Spoofed Alert",
      updatedAt: pastDate(400),
    })
  );

  // Cross-user isolation checks (list, get, update, delete)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("categories").doc("food_dining").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("categories").doc("food_dining").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("budgets").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("budgets").doc("2026-12_food_dining").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savingsGoals").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savingsGoals").doc("goal_laptop").update({ savedAmount: 0, updatedAt: pastDate(400) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("recurringTransactions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("recurringTransactions").doc("rec_netflix").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").doc("notif_1").update({ read: true, updatedAt: pastDate(400) }));
});
