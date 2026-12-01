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

test("Unauthenticated user cannot read or write any user profile or logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("hydrationLogs").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      language: "en",
      age: 22,
      aiConsentGranted: true,
      onboardingCompleted: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid Kotlin-aligned UserProfile create and partial update succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Ayesha",
      age: 17,
      gender: "female",
      heightCm: 160.0,
      weightKg: 54.0,
      language: "bn",
      countryCulture: "Bangladesh",
      dietType: "balanced",
      allergies: ["peanuts"],
      favoriteFoods: ["Rice", "Dal"],
      restrictions: [],
      activityPattern: "moderately_active",
      bedtimeTarget: "22:30",
      wakeTarget: "06:30",
      waterGoalMl: 2000,
      aiConsentGranted: true,
      saveChatHistory: true,
      onboardingCompleted: true,
      darkModePreference: "dark",
      dailyAiUsageCount: 0,
      dailyAiUsageDate: "2026-12-01",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update: toggle language & consent while preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "en",
      aiConsentGranted: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field ("isAdmin") or immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's profile or subcollections", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("hydrationLogs").doc("log1").set({
      userId: ALICE_UID,
      amountMl: 250,
      dateKey: "2026-12-01",
      drinkType: "Water",
      createdAt: new Date(Date.now() - 5000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("hydrationLogs").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("hydrationLogs").doc("log1").delete());
});

test("Subcollections: Kotlin-aligned payloads for BMI, Hydration, Sleep, Activity, Habits, Meals, Plans, AI, Notifications succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bmiLogs").doc("bmi_1").set({
      userId: ALICE_UID,
      weightKg: 62.0,
      heightCm: 170.0,
      bmiValue: 21.5,
      ageAtEntry: 25,
      categoryLabel: "18.5–24.9 (Standard Adult Range)",
      unitSystem: "metric",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("hydrationLogs").doc("hyd_1").set({
      userId: ALICE_UID,
      amountMl: 250,
      dateKey: "2026-12-01",
      drinkType: "Water",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sleepLogs").doc("slp_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-01",
      bedtime: "22:30",
      wakeTime: "06:30",
      durationMinutes: 480,
      qualityRating: 5,
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activityLogs").doc("act_1").set({
      userId: ALICE_UID,
      dateKey: "2026-12-01",
      activityType: "walking",
      title: "Park Walk",
      durationMinutes: 30,
      enjoymentRating: 5,
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("hab_1").set({
      userId: ALICE_UID,
      title: "Morning Hydration",
      titleBn: "সকালে ১ গ্লাস পানি পান",
      iconKey: "water",
      completedDates: [],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("habits").doc("hab_1").update({
      completedDates: ["2026-12-01"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favoriteMeals").doc("fav_1").set({
      userId: ALICE_UID,
      foodId: "bd_rice_dal_rui",
      nameEn: "Steamed Rice, Masoor Dal & Rui Fish",
      nameBn: "ভাত, মসুর ডাল ও রুই মাছ",
      mealSlot: "lunch",
      vegetarian: false,
      ingredients: ["Rice", "Masoor Dal", "Rui Fish"],
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("weeklyPlans").doc("wp_1").set({
      userId: ALICE_UID,
      title: "7-Day Wellness Plan",
      weekStartDate: "2026-12-01",
      daysJson: "[]",
      sleepRoutine: "22:30 to 06:30",
      activityPlan: "Daily 30m walk",
      hydrationNote: "Drink to thirst",
      habitsList: ["Morning Hydration"],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("aiMessages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      content: "আমার জন্য স্বাস্থ্যকর সকালের নাস্তা সাজেস্ট করো।",
      language: "bn",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notificationSettings").doc("default").set({
      userId: ALICE_UID,
      hydrationRemindersEnabled: true,
      bedtimeReminderEnabled: true,
      movementBreaksEnabled: false,
      mealRemindersEnabled: false,
      hydrationIntervalHours: 2,
      bedtimeHour: 22,
      bedtimeMinute: 30,
      updatedAt: ts,
    })
  );

  // Reject future timestamp & @DocumentId `id` injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("hydrationLogs").doc("bad_future").set({
      userId: ALICE_UID,
      amountMl: 250,
      dateKey: "2026-12-01",
      drinkType: "Water",
      createdAt: new Date(Date.now() + 120000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("hydrationLogs").doc("bad_id").set({
      id: "bad_id",
      userId: ALICE_UID,
      amountMl: 250,
      dateKey: "2026-12-01",
      drinkType: "Water",
      createdAt: ts,
    })
  );

  // List subcollections as owner succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("habits").get());
});
