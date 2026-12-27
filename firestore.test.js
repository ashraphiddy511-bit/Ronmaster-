const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator_1";
const BOB_UID = "bob_creator_2";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(userId, now) {
  return {
    userId,
    displayName: "RonMaster Creator",
    planTier: "FREE",
    storageQuotaMb: 5120,
    storageUsedMb: 420,
    defaultResolution: "UHD_4K",
    createdAt: now,
    updatedAt: now,
  };
}

function validProject(userId, now) {
  return {
    userId,
    title: "Coastal Drone Cut",
    aspectRatio: "RATIO_16_9",
    resolution: "UHD_4K",
    fps: 60,
    durationSec: 45,
    activeFilter: "TEAL_ORANGE",
    filterIntensity: 75,
    exposure: 5,
    contrast: 12,
    saturation: 8,
    activeTransition: "WHIP_PAN",
    transitionDurationMs: 450,
    masterVolume: 100,
    voiceGainDb: 2,
    musicVolume: 65,
    noiseReduction: 40,
    eqPreset: "CINEMA_WIDE",
    clipCount: 3,
    coverKey: "SUNSET",
    status: "CLOUD_SYNCED",
    cloudSizeMb: 420,
    socialTarget: "YOUTUBE_4K",
    createdAt: now,
    updatedAt: now,
  };
}

function validClip(userId, projectId, now) {
  return {
    userId,
    projectId,
    trackType: "VIDEO",
    label: "Big Sur Aerial 4K",
    sourceKey: "SUNSET",
    localUri: "",
    startMs: 0,
    durationMs: 15000,
    trimStartMs: 0,
    volume: 100,
    speedPercent: 100,
    transitionAfter: "WHIP_PAN",
    muted: false,
    orderIndex: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validExport(userId, projectId, now) {
  return {
    userId,
    projectId,
    projectTitle: "Coastal Drone Cut",
    resolution: "UHD_4K",
    codec: "H265_HEVC",
    fps: 60,
    bitrateMbps: 60,
    estimatedSizeMb: 340,
    destination: "YOUTUBE_4K",
    status: "READY",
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

test("Unauthenticated users cannot read or write any RonMaster collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("exports").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("projects").doc("p1").set(validProject(ALICE_UID, now))
  );
});

test("Owner can create, read, update, and list profile, projects, clips, and exports", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);

  // User profile
  await assertSucceeds(db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now)));
  await assertSucceeds(db.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).update({
      planTier: "PRO",
      storageQuotaMb: 25600,
      updatedAt: later,
    })
  );
  // Cannot list root users collection
  await assertFails(db.collection("users").get());

  // StudioProject
  const projRef = db.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1");
  await assertSucceeds(projRef.set(validProject(ALICE_UID, now)));
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertSucceeds(
    projRef.update({
      activeFilter: "CYBER_NEON",
      filterIntensity: 90,
      activeTransition: "GLITCH_SYNC",
      voiceGainDb: 4,
      updatedAt: later,
    })
  );

  // TimelineClip
  const clipRef = projRef.collection("clips").doc("clip_1");
  await assertSucceeds(clipRef.set(validClip(ALICE_UID, "proj_1", now)));
  await assertSucceeds(projRef.collection("clips").get());
  await assertSucceeds(
    clipRef.update({
      muted: true,
      volume: 50,
      updatedAt: later,
    })
  );

  // ExportRecord
  const expRef = db.collection("users").doc(ALICE_UID).collection("exports").doc("exp_1");
  await assertSucceeds(expRef.set(validExport(ALICE_UID, "proj_1", now)));
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("exports").get());
  await assertSucceeds(expRef.update({ status: "SHARED", updatedAt: later }));

  // Deletes
  await assertSucceeds(clipRef.delete());
  await assertSucceeds(projRef.delete());
  await assertSucceeds(expRef.delete());
});

test("Cross-user access is strictly denied across all subcollections", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, now));
    await db.collection("users").doc(BOB_UID).collection("projects").doc("bob_proj").set(validProject(BOB_UID, now));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("projects")
      .doc("bob_proj")
      .collection("clips")
      .doc("bob_clip")
      .set(validClip(BOB_UID, "bob_proj", now));
    await db.collection("users").doc(BOB_UID).collection("exports").doc("bob_exp").set(validExport(BOB_UID, "bob_proj", now));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("projects").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("projects").doc("bob_proj").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("projects").doc("bob_proj").collection("clips").get()
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("exports").get());
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("projects")
      .doc("bob_proj")
      .update({ title: "Hijacked", updatedAt: new Date(Date.now() - 1000) })
  );
});

test("Rejects extra @DocumentId field, future timestamps, immutable field edits, and invalid bounds", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 60000);

  // Ghost / @DocumentId field rejected
  await assertFails(
    db
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_bad_id")
      .set({ ...validProject(ALICE_UID, now), id: "proj_bad_id" })
  );

  // Future timestamp rejected
  await assertFails(
    db
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_future")
      .set(validProject(ALICE_UID, future))
  );

  // Out-of-bounds filterIntensity rejected
  await assertFails(
    db
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_bounds")
      .set({ ...validProject(ALICE_UID, now), filterIntensity: 200 })
  );

  // Seed valid project then try mutating createdAt / userId
  const ref = db.collection("users").doc(ALICE_UID).collection("projects").doc("proj_imm");
  await assertSucceeds(ref.set(validProject(ALICE_UID, now)));
  await assertFails(ref.update({ createdAt: new Date(Date.now() - 1000), updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(ref.update({ userId: BOB_UID, updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(ref.update({ ghostFlag: true, updatedAt: new Date(Date.now() - 1000) }));
});
