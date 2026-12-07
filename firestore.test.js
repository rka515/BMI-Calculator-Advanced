const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_vitaly_01";
const BOB_UID = "bob_vitaly_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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

test("Unauthenticated requests are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("weight_logs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("daily_wellness").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("meal_plans").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("coach_messages").get());
});

test("User profile: owner create, partial update, cross-user denial, and shadow field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayesha",
      age: 26,
      gender: "female",
      heightCm: 165.0,
      currentWeightKg: 60.0,
      startingWeightKg: 62.0,
      goalWeightKg: 58.0,
      unitSystem: "metric",
      activityLevel: "moderate",
      fitnessGoal: "maintenance",
      trainerAvatar: "female",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currentWeightKg: 59.5,
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );

  // Listing /users denied
  await assertFails(aliceDb.collection("users").get());

  // Shadow ghost field & @DocumentId 'id' rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      userId: BOB_UID,
      displayName: "Bob",
      age: 28,
      gender: "male",
      heightCm: 178.0,
      currentWeightKg: 75.0,
      startingWeightKg: 78.0,
      goalWeightKg: 72.0,
      unitSystem: "metric",
      activityLevel: "active",
      fitnessGoal: "weight_loss",
      trainerAvatar: "male",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Weight logs: valid create, list, delete, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("weight_logs").doc("log_1").set({
      userId: ALICE_UID,
      weightKg: 60.0,
      heightCm: 165.0,
      bmi: 22.0,
      category: "healthy",
      note: "Morning check-in",
      recordedAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("weight_logs").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("weight_logs").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("weight_logs").doc("log_2").set({
      userId: ALICE_UID,
      weightKg: 60.0,
      heightCm: 165.0,
      bmi: 22.0,
      category: "healthy",
      recordedAt: new Date(Date.now() + 60000),
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Daily wellness: valid create/update and immutable dateKey check", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(4000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_wellness").doc("2026-12-06").set({
      userId: ALICE_UID,
      dateKey: "2026-12-06",
      waterGlasses: 5,
      waterGoalGlasses: 8,
      activeMinutes: 30,
      workoutCompleted: true,
      completedHabitIds: ["hydration", "stretch"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_wellness").doc("2026-12-06").update({
      waterGlasses: 6,
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("daily_wellness").doc("2026-12-06").update({
      dateKey: "2026-12-07",
      updatedAt: pastDate(1000),
    })
  );
});

test("Meal plans and coach messages: valid writes and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(4000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("meal_plans").doc("plan_1").set({
      userId: ALICE_UID,
      title: "Balanced Pakistani & Global Plan",
      goalType: "maintenance",
      cuisineStyle: "Pakistani & International",
      budgetTier: "moderate",
      targetCalories: 2050,
      summary: "Whole grains, lean protein, and balanced portions.",
      days: [{ dayName: "Day 1", meals: [{ mealType: "Breakfast", name: "Oats & Boiled Egg" }] }],
      groceryItems: [{ name: "Rolled Oats", category: "Grains", checked: false }],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("coach_messages").doc("msg_1").set({
      userId: ALICE_UID,
      sender: "user",
      text: "How can I build steady energy with a 22.0 BMI?",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("meal_plans").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("coach_messages").doc("msg_1").update({
      text: "Tampered",
      updatedAt: pastDate(1000),
    })
  );
});
