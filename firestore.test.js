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
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx1")
      .set({
        userId: ALICE_UID,
        title: "Coffee",
        amount: 150,
        type: "EXPENSE",
        categoryId: "food_dining",
        categoryName: "Food & Dining",
        dateMillis: Date.now(),
        paymentMethod: "UPI",
        createdAt: pastDate(),
        updatedAt: pastDate(),
      })
  );
});

test("User profile: owner create/update works; cross-user read/write and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set({
        userId: ALICE_UID,
        displayName: "Alice",
        email: "alice@example.com",
        currencyCode: "INR",
        monthlyBudgetLimit: 50000,
        paymentMethods: ["UPI", "Credit Card"],
        seededDefaults: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Partial update allowed fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      monthlyBudgetLimit: 60000,
      currencyCode: "USD",
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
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

test("Transactions: Kotlin-aligned create, optional fields, update, delete, and security checks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);
  const txRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("transactions")
    .doc("tx_1");

  await assertSucceeds(
    txRef.set({
      userId: ALICE_UID,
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
    })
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
      .set({
        id: "tx_bad_id",
        userId: ALICE_UID,
        title: "Bad",
        amount: 100,
        type: "EXPENSE",
        categoryId: "others",
        categoryName: "Others",
        dateMillis: Date.now(),
        paymentMethod: "Cash",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject negative/zero amount and future timestamp
  await assertFails(
    txRef.update({
      amount: -50,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    txRef.update({
      amount: 500,
      updatedAt: futureDate(),
    })
  );

  // Cross-user access denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_1")
      .delete()
  );
});

test("Categories, Budgets, SavingsGoals, RecurringTransactions, Notifications CRUD & isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Category
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("categories")
      .doc("food_dining")
      .set({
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

  // Budget
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("budgets")
      .doc("budget_food")
      .set({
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
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("budgets")
      .doc("budget_food")
      .update({
        alertThreshold80Sent: true,
        updatedAt: pastDate(500),
      })
  );

  // Savings Goal
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("savingsGoals")
      .doc("goal_laptop")
      .set({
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
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("savingsGoals")
      .doc("goal_laptop")
      .update({
        savedAmount: 25000,
        updatedAt: pastDate(500),
      })
  );

  // Recurring Transaction
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("recurringTransactions")
      .doc("rec_netflix")
      .set({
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

  // Notification
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .set({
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
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .update({
        read: true,
        updatedAt: pastDate(500),
      })
  );

  // Cross-user isolation checks
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("budgets").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("savingsGoals").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("recurringTransactions")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notifications").get()
  );
});
