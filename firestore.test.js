const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_pixel_123";
const BOB_UID = "bob_raider_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, now) {
  return {
    userId: uid,
    displayName: "پیکسل",
    level: 1,
    xp: 0,
    hp: 100.0,
    maxHp: 100.0,
    energy: 50.0,
    maxEnergy: 50.0,
    oil: 100.0,
    coins: 25,
    currentBiome: "FOREST",
    activeWeapon: "FIST",
    beltLampActive: false,
    prologueSeen: true,
    riverBridgeBuilt: false,
    repairedPortals: ["FOREST"],
    unlockedLogs: ["log_1"],
    arenaLastClearedMs: 0,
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

test("Unauthenticated user cannot read or write any player data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("inventory").get()
  );
});

test("Owner can create and partially update PlayerProfile; cross-user and ghost fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 120,
      level: 2,
      maxHp: 110.0,
      hp: 110.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field (Shadow Update)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user read/write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      coins: 99999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Inventory, structures, and craftingJobs enforce owner isolation and schema bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("WOOD_LOG").set({
      itemId: "WOOD_LOG",
      quantity: 12,
      durability: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("WOOD_LOG").update({
      quantity: 15,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId extra 'id' field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("FLINT").set({
      id: "FLINT",
      itemId: "FLINT",
      quantity: 3,
      durability: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Structure placement & relocator update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("structures").doc("st_1").set({
      structureId: "st_1",
      stationType: "WORKBENCH",
      biome: "FOREST",
      gridX: 2,
      gridZ: -3,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("structures").doc("st_1").update({
      gridX: 4,
      gridZ: -1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // CraftingJob creation & claim update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("craftingJobs").doc("job_1").set({
      recipeId: "SMELT_IRON",
      stationType: "SMELTER",
      startedAtMs: 1700000000000,
      durationMs: 120000,
      claimed: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("craftingJobs").doc("job_1").update({
      claimed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot list Alice's subcollections
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("inventory").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("structures").get()
  );
});
