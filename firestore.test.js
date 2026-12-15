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

function validProfilePayload(uid, created = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    displayName: "Arixo Creator",
    email: "creator@example.com",
    preferredAspectRatio: "9:16",
    defaultExportResolution: "4K",
    defaultExportFps: 60,
    autoSaveEnabled: true,
    createdAt: created,
    updatedAt: created,
  };
}

function validProjectPayload(uid, created = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    title: "Cyberpunk Neon Reel",
    aspectRatio: "9:16",
    durationMs: 15000,
    activeLut: "cyberpunk_neon",
    lutIntensity: 0.85,
    activeFilter: "vivid_cyan",
    activeEffect: "neon_glow",
    activeTransition: "whip_pan",
    playbackSpeed: 1.0,
    volume: 1.0,
    aiVoiceClean: true,
    beatSyncEnabled: true,
    stabilizationLevel: 0.5,
    motionBlurAmount: 0.3,
    exportResolution: "4K",
    exportFps: 60,
    exportFormat: "MP4_H264",
    clips: [
      {
        clipId: "clip_1",
        label: "Intro Shot",
        mediaUri: "",
        startMs: 0,
        endMs: 5000,
        trimStartMs: 0,
        trimEndMs: 5000,
        speed: 1.0,
        reversed: false,
        frozen: false,
        rotationDeg: 0,
        scale: 1.0,
        maskShape: "NONE",
      },
    ],
    captions: [
      {
        captionId: "cap_1",
        startMs: 500,
        endMs: 2500,
        text: "Welcome to Arixocut",
        style: "NEON_KINETIC",
      },
    ],
    keyframes: [
      {
        keyframeId: "kf_1",
        timeMs: 1000,
        scale: 1.15,
        opacity: 1.0,
        rotationDeg: 0.0,
      },
    ],
    beatMarkersMs: [500, 1250, 2000, 2750],
    versionNumber: 1,
    templateId: "tpl_neon_reels",
    coverPreset: "neon_reels",
    createdAt: created,
    updatedAt: created,
  };
}

function validVersionPayload(uid, projectId, created = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    projectId: projectId,
    versionNumber: 1,
    label: "Initial Cut",
    activeLut: "cyberpunk_neon",
    activeEffect: "neon_glow",
    clipCount: 1,
    captionCount: 1,
    clips: [{ clipId: "clip_1", label: "Intro Shot" }],
    captions: [{ captionId: "cap_1", text: "Welcome to Arixocut" }],
    createdAt: created,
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

test("Unauthenticated users cannot read or write profiles, projects, or versions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set(validProjectPayload(ALICE_UID))
  );
});

test("Authenticated owner can create and update own UserProfile; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial preferences update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      defaultExportResolution: "2K",
      defaultExportFps: 120,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user get and update denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijacked" })
  );

  // Shadow field injection denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner can CRUD own VideoProjects, list them, and partial update; invalid payloads & cross-user rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Create project (mirrors Kotlin StudioRepository.createProject — NO `id` field)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set(validProjectPayload(ALICE_UID))
  );

  // List own projects succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );

  // Rename action succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .update({
        title: "Cyberpunk Director Cut",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Full studio save succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .update({
        activeLut: "kodak_2383",
        playbackSpeed: 1.5,
        versionNumber: 2,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .update({
        createdAt: new Date(Date.now() - 200),
        updatedAt: new Date(Date.now() - 200),
      })
  );

  // Reject extra @DocumentId `id` key on create
  const badWithId = { ...validProjectPayload(ALICE_UID), id: "proj_bad" };
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_bad")
      .set(badWithId)
  );

  // Reject future tampered timestamp
  const futurePayload = validProjectPayload(ALICE_UID, new Date(Date.now() + 120000));
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_future")
      .set(futurePayload)
  );

  // Reject out-of-bounds playback speed
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .update({
        playbackSpeed: 25.0,
        updatedAt: new Date(Date.now() - 100),
      })
  );

  // Cross-user read/list/delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").delete()
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").delete()
  );
});

test("ProjectVersion enforces parent gate, immutability, and user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Orphaned version without existing parent project must fail
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("missing_proj")
      .collection("versions")
      .doc("ver_1")
      .set(validVersionPayload(ALICE_UID, "missing_proj"))
  );

  // Create parent project first
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_v")
      .set(validProjectPayload(ALICE_UID))
  );

  // Now creating version snapshot succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_v")
      .collection("versions")
      .doc("ver_1")
      .set(validVersionPayload(ALICE_UID, "proj_v"))
  );

  // List versions succeeds for owner
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_v")
      .collection("versions")
      .get()
  );

  // Updating immutable version snapshot fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_v")
      .collection("versions")
      .doc("ver_1")
      .update({ label: "Tampered" })
  );

  // Cross-user list denied
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_v")
      .collection("versions")
      .get()
  );
});

function validCustomLutPayload(uid, created = new Date(Date.now() - 3000)) {
  return {
    userId: uid,
    name: "Kodak 2383 Custom",
    category: "Imported",
    format: "CUBE_3D",
    gridSize: 33,
    sourceFileName: "kodak_2383_d65.cube",
    redScale: 1.08,
    greenScale: 1.01,
    blueScale: 0.92,
    contrast: 0.16,
    saturation: 0.12,
    brightnessOffset: -4.0,
    swatchHex: 0xFFE8A44A,
    shadowHex: 0xFF14222E,
    midtoneHex: 0xFF8C6B4F,
    highlightHex: 0xFFFFE1B3,
    latticeRgb: [0.02, 0.04, 0.08, 0.5, 0.48, 0.44, 0.98, 0.92, 0.84],
    favorite: false,
    createdAt: created,
    updatedAt: created,
  };
}

test("CustomLut: owner CRUD & list succeed; invalid payloads, unauth, and cross-user access denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Unauthenticated access denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("customLuts").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customLuts")
      .doc("clut_unauth")
      .set(validCustomLutPayload(ALICE_UID))
  );

  // Owner create succeeds (mirrors StudioRepository.saveCustomLut)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customLuts")
      .doc("clut_a1b2c3d4")
      .set(validCustomLutPayload(ALICE_UID))
  );

  // Owner list & get succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("customLuts").get()
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customLuts")
      .doc("clut_a1b2c3d4")
      .get()
  );

  // Owner favorite / rename update succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customLuts")
      .doc("clut_a1b2c3d4")
      .update({
        favorite: true,
        name: "Kodak 2383 Master",
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject immutable createdAt tamper or unexpected @DocumentId `id` key
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customLuts")
      .doc("clut_a1b2c3d4")
      .update({
        createdAt: new Date(Date.now() - 200),
        updatedAt: new Date(Date.now() - 200),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customLuts")
      .doc("clut_bad_id")
      .set({ ...validCustomLutPayload(ALICE_UID), id: "clut_bad_id" })
  );

  // Reject oversized lattice (> 375 floats) or invalid format enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customLuts")
      .doc("clut_oversized")
      .set({
        ...validCustomLutPayload(ALICE_UID),
        latticeRgb: new Array(376).fill(0.5),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customLuts")
      .doc("clut_bad_fmt")
      .set({
        ...validCustomLutPayload(ALICE_UID),
        format: "UNKNOWN_LUT",
      })
  );

  // Cross-user list, get, update, delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("customLuts").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customLuts")
      .doc("clut_a1b2c3d4")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customLuts")
      .doc("clut_a1b2c3d4")
      .update({ favorite: false, updatedAt: new Date(Date.now() - 200) })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customLuts")
      .doc("clut_a1b2c3d4")
      .delete()
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("customLuts")
      .doc("clut_a1b2c3d4")
      .delete()
  );
});
