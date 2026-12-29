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

function sampleTrip(userId, now) {
  return {
    userId,
    title: "Jaipur Heritage & Sports",
    region: "Rajasthan",
    durationDays: 4,
    budgetLimitInr: 15000,
    estimatedCostInr: 12500,
    focus: "BALANCED",
    summary: "Four days covering forts, stepwells, and youth cycling trails.",
    youthNote: "Use youth hostel passes and student monument discounts.",
    itinerary: [
      {
        day: 1,
        title: "Amber Fort Morning Trail",
        category: "CULTURE",
        location: "Jaipur",
        estimatedCostInr: 1200,
        duration: "3 hours",
        guidanceScript: "Welcome to Amber Fort overlooking Maota Lake.",
        completed: false,
      },
    ],
    createdAt: now,
    updatedAt: now,
  };
}

function sampleExpense(userId, now) {
  return {
    userId,
    tripId: "trip_1",
    title: "Youth Hostel Dorm",
    category: "STAY",
    amountInr: 850,
    note: "Near Sindhi Camp",
    createdAt: now,
    updatedAt: now,
  };
}

function sampleGuide(userId, now) {
  return {
    userId,
    title: "Hawa Mahal Wind Architecture",
    mode: "CULTURE_STORY",
    script: "Built in 1799 with 953 honeycomb jharokha windows for cooling breezes.",
    language: "English (IN)",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("trips").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("trips").doc("trip_1").set(sampleTrip(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1").set(sampleExpense(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("guides").doc("g_1").set(sampleGuide(ALICE_UID, now))
  );
});

test("Owner can create, list (including empty), partially update, and delete trips", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const tripsRef = aliceDb.collection("users").doc(ALICE_UID).collection("trips");
  const now = new Date(Date.now() - 5000);

  // Empty collection list query must succeed
  await assertSucceeds(tripsRef.get());

  // Valid create (no @DocumentId `id` field)
  await assertSucceeds(tripsRef.doc("trip_1").set(sampleTrip(ALICE_UID, now)));

  // Reject ghost field / @DocumentId `id` field
  await assertFails(
    tripsRef.doc("trip_2").set({ ...sampleTrip(ALICE_UID, now), id: "trip_2" })
  );

  // Reject future timestamp
  await assertFails(
    tripsRef.doc("trip_3").set(sampleTrip(ALICE_UID, new Date(Date.now() + 60000)))
  );

  // Valid partial update (preserves createdAt and userId)
  await assertSucceeds(
    tripsRef.doc("trip_1").update({
      budgetLimitInr: 18000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    tripsRef.doc("trip_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid focus enum
  await assertFails(
    tripsRef.doc("trip_1").update({
      focus: "INVALID",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(tripsRef.doc("trip_1").delete());
});

test("Owner can create, update without optional note, and list expenses & guides", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const expensesRef = aliceDb.collection("users").doc(ALICE_UID).collection("expenses");
  const guidesRef = aliceDb.collection("users").doc(ALICE_UID).collection("guides");
  const now = new Date(Date.now() - 5000);

  // Optional note omitted
  const minimalExpense = sampleExpense(ALICE_UID, now);
  delete minimalExpense.note;
  await assertSucceeds(expensesRef.doc("exp_1").set(minimalExpense));

  // Negative/zero amount rejected
  await assertFails(
    expensesRef.doc("exp_bad").set({ ...minimalExpense, amountInr: 0 })
  );

  await assertSucceeds(
    expensesRef.doc("exp_1").update({
      amountInr: 950,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(expensesRef.get());
  await assertSucceeds(guidesRef.doc("guide_1").set(sampleGuide(ALICE_UID, now)));
  await assertSucceeds(guidesRef.get());

  // Reject oversized title
  await assertFails(
    guidesRef.doc("guide_bad").set({ ...sampleGuide(ALICE_UID, now), title: "A".repeat(121) })
  );
});

test("Cross-user access is denied across trips, expenses, and guides", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).collection("trips").doc("bob_trip").set(sampleTrip(BOB_UID, now));
    await db.collection("users").doc(BOB_UID).collection("expenses").doc("bob_exp").set(sampleExpense(BOB_UID, now));
    await db.collection("users").doc(BOB_UID).collection("guides").doc("bob_guide").set(sampleGuide(BOB_UID, now));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("trips").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("trips").doc("bob_trip").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("trips").doc("bob_trip").delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("expenses").doc("bob_exp").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("guides").doc("bob_guide").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("trips").doc("spoof_trip").set(sampleTrip(BOB_UID, now))
  );
});
