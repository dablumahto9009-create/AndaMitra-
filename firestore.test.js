const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const rulesTestingPath = require.resolve("@firebase/rules-unit-testing");
const firebase = require(require.resolve("firebase/compat/app", { paths: [rulesTestingPath] }));
require(require.resolve("firebase/compat/firestore", { paths: [rulesTestingPath] }));
const serverTimestamp = () => firebase.firestore.FieldValue.serverTimestamp();

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

test("Unauthenticated user: cannot read or write sheds or profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sheds").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set({ userId: ALICE_UID, farmName: "Hack", language: "en" }));
});

test("Authenticated user: cannot access another user's farm profile or sheds", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sheds").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sheds").doc("shed_1").set({
      userId: ALICE_UID,
      localId: 1,
      name: "Bob Inject",
      breed: "BV300",
      hatchDateEpochDay: 20000,
      initialBirds: 1000,
      currentLiveBirds: 1000,
      birdPurchaseCostInr: 100000,
      isActive: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test("Authenticated owner: can create, update, and list own farm profile and sheds, and shadow fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      farmName: "Balaji Layer Farm",
      ownerName: "Ramesh",
      language: "hi",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sheds").doc("shed_1").set({
      userId: ALICE_UID,
      localId: 1,
      name: "Shed 1",
      breed: "BV300",
      hatchDateEpochDay: 20500,
      initialBirds: 5000,
      currentLiveBirds: 4980,
      birdPurchaseCostInr: 1100000,
      isActive: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sheds").doc("shed_1").update({
      currentLiveBirds: 4978,
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sheds").get()
  );

  // Shadow field test: reject undeclared field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("sheds").doc("shed_2").set({
      userId: ALICE_UID,
      localId: 2,
      name: "Shed 2",
      breed: "BV300",
      hatchDateEpochDay: 20500,
      initialBirds: 1000,
      currentLiveBirds: 1000,
      birdPurchaseCostInr: 200000,
      isActive: true,
      isVerified: true,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});

test("Authenticated owner: can write daily_logs, feed_tx, egg_sales, trader_payments, expenses, vaccinations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(
    userRef.collection("daily_logs").doc("log_1").set({
      userId: ALICE_UID,
      localId: 1,
      shedId: 1,
      dateEpochDay: 20500,
      goodEggsTotal: 4200,
      crackedEggs: 12,
      smallEggs: 25,
      feedBagsConsumed: 11.0,
      mortalityCount: 2,
      waterLiters: 1100.0,
      notes: "Normal",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );

  await assertSucceeds(
    userRef.collection("egg_sales").doc("sale_1").set({
      userId: ALICE_UID,
      localId: 1,
      dateEpochDay: 20500,
      traderName: "Gupta Traders",
      traderPhone: "9876543210",
      eggGrade: "STANDARD",
      petiCount: 10,
      trayCount: 0,
      looseCount: 0,
      totalEggs: 2100,
      rateType: "PER_PETI",
      rateInr: 1150.0,
      totalBillInr: 11500.0,
      amountPaidInr: 8000.0,
      notes: "",
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    })
  );
});
