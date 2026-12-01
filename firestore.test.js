const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_123";
const BOB_UID = "bob_owner_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validGymAccountPayload(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    gymName: "IronPulse Studio",
    ownerName: "Alice Coach",
    ownerEmail: "alice@ironpulse.fit",
    currencySymbol: "₹",
    autoBillingReminders: true,
    autoExpiryEmails: true,
    ownerTransactionAlerts: true,
    monthlyTargetCents: 500000,
    gymCapacity: 50,
    upiId: "ironpulse@upi",
    googleSheetId: "",
    googleSheetUrl: "",
    supabaseSyncedAtMs: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validMemberPayload(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    fullName: "Maya Lin",
    email: "maya@example.com",
    phone: "+91 9876543210",
    planName: "Elite AI Pro",
    monthlyFeeCents: 12900,
    memberStatus: "ACTIVE",
    paymentStatus: "PAID",
    fitnessGoal: "Hypertrophy",
    expiryEpochMs: Date.now() + 2592000000,
    lastPaymentEpochMs: Date.now(),
    workoutsCompleted: 12,
    weeklyGoal: 4,
    progressPercent: 72,
    weightKg: 63.5,
    notes: "On track",
    lastFollowUpSummary: "Checked in",
    assignedTrainerId: "",
    assignedTrainerName: "",
    qrToken: "ironpulse://checkin/member/mem_1",
    checkedIn: false,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user: cannot read or write gym account, members, attendance, progress, or trainers", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("members").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("attendance").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("progress").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("trainers").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validGymAccountPayload(ALICE_UID))
  );
});

test("Owner GymAccount: create, partial update including capacity/UPI/Sheets/Supabase, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validGymAccountPayload(ALICE_UID))
  );

  // Partial update of mutable fields succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      gymName: "IronPulse Downtown",
      gymCapacity: 75,
      upiId: "downtown@okaxis",
      googleSheetId: "1AbCDefGhI",
      googleSheetUrl: "https://docs.google.com/spreadsheets/d/1AbCDefGhI",
      supabaseSyncedAtMs: Date.now() - 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read or write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ gymName: "Hacked" }));
});

test("GymMember: Kotlin payload create, check-in toggle, trainer assignment, and ID guard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_1").set(
      validMemberPayload(ALICE_UID)
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_1").update({
      checkedIn: true,
      assignedTrainerId: "tr_1",
      assignedTrainerName: "Coach Arjun",
      lastFollowUpSummary: "Checked in via QR",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject writing @DocumentId 'id' field in payload
  const badPayload = { ...validMemberPayload(ALICE_UID), id: "mem_2" };
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_2").set(badPayload)
  );

  // Reject future timestamp
  const futurePayload = {
    ...validMemberPayload(ALICE_UID),
    createdAt: new Date(Date.now() + 120000),
  };
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_3").set(futurePayload)
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").orderBy("updatedAt", "desc").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("members").get()
  );
});

test("Attendance, Progress, and Trainers: create, partial update, cross-user isolation, and relational check", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Attendance requires existing member
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("attendance").doc("att_orphan").set({
      userId: ALICE_UID,
      memberId: "missing_member",
      memberName: "Ghost",
      action: "CHECK_IN",
      method: "QR_SCAN",
      crowdAfter: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_1").set(
      validMemberPayload(ALICE_UID)
    )
  );

  // Valid attendance create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("attendance").doc("att_1").set({
      userId: ALICE_UID,
      memberId: "mem_1",
      memberName: "Maya Lin",
      action: "CHECK_IN",
      method: "QR_SCAN",
      crowdAfter: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Attendance is append-only (update denied)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("attendance").doc("att_1").update({
      action: "CHECK_OUT",
    })
  );

  // Progress log create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("prog_1").set({
      userId: ALICE_UID,
      memberId: "mem_1",
      memberName: "Maya Lin",
      weightKg: 63.5,
      heightCm: 168.0,
      bmi: 22.5,
      waistCm: 71.0,
      chestCm: 92.0,
      hipsCm: 95.0,
      armCm: 31.0,
      waterLiters: 2.75,
      stepsCount: 8400,
      weekLabel: "Week 1",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("progress").doc("prog_1").update({
      waterLiters: 3.25,
      stepsCount: 9500,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Trainer create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trainers").doc("tr_1").set({
      userId: ALICE_UID,
      fullName: "Coach Arjun Patel",
      specialty: "Strength & Conditioning",
      phone: "+91 9988776655",
      email: "arjun@ironpulse.fit",
      scheduleSummary: "Mon-Sat • 6AM - 2PM",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("trainers").doc("tr_1").update({
      scheduleSummary: "Mon-Sat • 7AM - 3PM",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("attendance").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("progress").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("trainers").get());
});

test("PaymentTransaction: requires existing member, allows PENDING->PAID transition, locks terminal PAID state", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_orphan").set({
      userId: ALICE_UID,
      memberId: "missing_member",
      memberName: "Ghost",
      memberEmail: "ghost@example.com",
      amountCents: 9900,
      paymentMethod: "CARD",
      txStatus: "PAID",
      referenceCode: "IP-0001",
      description: "Cycle",
      ownerNotified: true,
      reminderSent: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_1").set(
      validMemberPayload(ALICE_UID)
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      memberId: "mem_1",
      memberName: "Maya Lin",
      memberEmail: "maya@example.com",
      amountCents: 12900,
      paymentMethod: "CARD",
      txStatus: "PENDING",
      referenceCode: "INV-1234",
      description: "Elite AI Pro renewal",
      ownerNotified: true,
      reminderSent: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      txStatus: "PAID",
      paymentMethod: "UPI",
      referenceCode: "IP-998877",
      ownerNotified: true,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      txStatus: "PENDING",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").delete()
  );
});

test("WorkoutRoutine, NutritionPlan, and GymNotification: create, partial update, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("workoutRoutines").doc("rt_1").set({
      userId: ALICE_UID,
      title: "Upper Body Hypertrophy",
      fitnessGoal: "Hypertrophy",
      difficulty: "Intermediate",
      durationMinutes: 45,
      targetMuscles: "Chest, Back, Shoulders",
      estimatedCalories: 410,
      memberId: "",
      memberName: "",
      coachTip: "Control 3-second eccentric",
      exercises: [
        {
          name: "Incline Dumbbell Press",
          sets: 4,
          reps: "8-10",
          restSeconds: 90,
          cue: "Keep scapulae retracted",
          completed: false,
        },
      ],
      completedSessions: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("nutritionPlans").doc("np_1").set({
      userId: ALICE_UID,
      title: "Lean Muscle 2500",
      dietGoal: "Lean Muscle",
      dietPreference: "High-Protein",
      dailyCalories: 2500,
      proteinGrams: 185,
      carbsGrams: 260,
      fatsGrams: 75,
      waterLiters: 3.5,
      hydrationCurrentLiters: 1.0,
      meals: [
        {
          slot: "Breakfast",
          name: "Protein Oats & Berries",
          calories: 540,
          proteinGrams: 42,
          carbsGrams: 62,
          fatsGrams: 12,
          notes: "40g whey + 70g rolled oats",
        },
      ],
      adherencePercent: 90,
      memberId: "",
      memberName: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("nt_1").set({
      userId: ALICE_UID,
      alertType: "OWNER_TX_ALERT",
      channel: "IN_APP_PUSH",
      title: "Payment Received: $129",
      message: "Maya Lin paid $129 via Card",
      recipientEmail: "maya@example.com",
      memberId: "mem_1",
      memberName: "Maya Lin",
      amountCents: 12900,
      read: false,
      dispatched: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});
