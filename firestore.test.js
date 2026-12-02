const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const WORKSPACE_ID = "rt32_rw07";

const ADMIN_UID = "admin_rt32";
const STAFF_UID = "ketua_rt32";
const WARGA_UID = "warga_budi";
const OUTSIDER_UID = "outsider_999";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function verifiedAuth(uid, email) {
  return testEnv
    .authenticatedContext(uid, { email, email_verified: true })
    .firestore();
}

function unverifiedAuth(uid, email) {
  return testEnv
    .authenticatedContext(uid, { email, email_verified: false })
    .firestore();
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

async function seedWorkspaceAndRoles() {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const wsRef = db.collection("workspaces").doc(WORKSPACE_ID);
    await wsRef.set({
      ownerId: ADMIN_UID,
      namaRt: "RT 32 / RW 07",
      createdAt: past,
      updatedAt: past,
    });
    await wsRef.collection("members").doc(ADMIN_UID).set({
      ownerId: ADMIN_UID,
      memberUid: ADMIN_UID,
      displayName: "Super Admin RT 32",
      role: "super_admin",
      status: "aktif",
      createdAt: past,
      updatedAt: past,
    });
    await wsRef.collection("members").doc(STAFF_UID).set({
      ownerId: ADMIN_UID,
      memberUid: STAFF_UID,
      displayName: "Hendra Wijaya (Ketua RT)",
      role: "ketua_rt",
      status: "aktif",
      createdAt: past,
      updatedAt: past,
    });
    await wsRef.collection("members").doc(WARGA_UID).set({
      ownerId: ADMIN_UID,
      memberUid: WARGA_UID,
      displayName: "Budi Santoso",
      role: "warga",
      status: "aktif",
      createdAt: past,
      updatedAt: past,
    });
  });
}

test("Unauthenticated users cannot read or write workspace or personal collections", async () => {
  await seedWorkspaceAndRoles();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("workspaces").doc(WORKSPACE_ID).get());
  await assertFails(
    unauthDb.collection("workspaces").doc(WORKSPACE_ID).collection("live").doc("kas").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ADMIN_UID).collection("kas_transaksi").get()
  );
});

test("Email spoofing (email_verified=false) is rejected", async () => {
  const spoofDb = unverifiedAuth(ADMIN_UID, "admin@rt32.id");
  const past = new Date(Date.now() - 2000);
  await assertFails(
    spoofDb.collection("workspaces").doc(WORKSPACE_ID).set({
      ownerId: ADMIN_UID,
      namaRt: "RT 32 / RW 07",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Super Admin creates workspace, pushes live section, and citizen reads it", async () => {
  const adminDb = verifiedAuth(ADMIN_UID, "admin@rt32.id");
  const wargaDb = verifiedAuth(WARGA_UID, "budi@gmail.com");
  const outsiderDb = verifiedAuth(OUTSIDER_UID, "stranger@gmail.com");
  const past = new Date(Date.now() - 2000);

  // Admin creates workspace & own membership
  const wsRef = adminDb.collection("workspaces").doc(WORKSPACE_ID);
  await assertSucceeds(
    wsRef.set({
      ownerId: ADMIN_UID,
      namaRt: "RT 32 / RW 07",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    wsRef.collection("members").doc(ADMIN_UID).set({
      ownerId: ADMIN_UID,
      memberUid: ADMIN_UID,
      displayName: "Super Admin RT 32",
      role: "super_admin",
      status: "aktif",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Admin writes live kas section
  await assertSucceeds(
    wsRef.collection("live").doc("kas").set({
      ownerId: ADMIN_UID,
      sectionId: "kas",
      updatedByUid: ADMIN_UID,
      updatedByName: "Super Admin RT 32",
      items: [{ transaksiId: "KAS-001", nominal: 4250000, status: "Disetujui" }],
      meta: { publik: true },
      updatedAt: past,
    })
  );

  // Non-member outsider CANNOT read live section
  await assertFails(
    outsiderDb.collection("workspaces").doc(WORKSPACE_ID).collection("live").doc("kas").get()
  );

  // Citizen joins ONLY with role='warga' and status='aktif'
  await assertSucceeds(
    wargaDb.collection("workspaces").doc(WORKSPACE_ID).collection("members").doc(WARGA_UID).set({
      ownerId: ADMIN_UID,
      memberUid: WARGA_UID,
      displayName: "Budi Santoso",
      role: "warga",
      status: "aktif",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Now citizen CAN read live kas updates
  await assertSucceeds(
    wargaDb.collection("workspaces").doc(WORKSPACE_ID).collection("live").doc("kas").get()
  );
});

test("Privilege escalation blocked: citizen cannot self-assign staff/admin role or read staff_sync PII", async () => {
  await seedWorkspaceAndRoles();
  const wargaDb = verifiedAuth(WARGA_UID, "budi@gmail.com");
  const outsiderDb = verifiedAuth(OUTSIDER_UID, "stranger@gmail.com");
  const past = new Date(Date.now() - 2000);

  // Outsider cannot join as ketua_rt or super_admin
  await assertFails(
    outsiderDb.collection("workspaces").doc(WORKSPACE_ID).collection("members").doc(OUTSIDER_UID).set({
      ownerId: ADMIN_UID,
      memberUid: OUTSIDER_UID,
      displayName: "Attacker",
      role: "ketua_rt",
      status: "aktif",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Existing citizen cannot escalate own role via update
  await assertFails(
    wargaDb.collection("workspaces").doc(WORKSPACE_ID).collection("members").doc(WARGA_UID).update({
      role: "super_admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Citizen cannot write live broadcast sections
  await assertFails(
    wargaDb.collection("workspaces").doc(WORKSPACE_ID).collection("live").doc("kas").set({
      ownerId: ADMIN_UID,
      sectionId: "kas",
      updatedByUid: WARGA_UID,
      updatedByName: "Budi",
      items: [],
      meta: {},
      updatedAt: past,
    })
  );

  // Citizen CANNOT read PII-isolated staff_sync bundle
  await assertFails(
    wargaDb.collection("workspaces").doc(WORKSPACE_ID).collection("staff_sync").doc("warga").get()
  );
});

test("Promoted staff can update live sections and read/write staff_sync bundles; ghost fields & future timestamps fail", async () => {
  await seedWorkspaceAndRoles();
  const staffDb = verifiedAuth(STAFF_UID, "ketua@rt32.id");
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    staffDb.collection("workspaces").doc(WORKSPACE_ID).collection("live").doc("community").set({
      ownerId: ADMIN_UID,
      sectionId: "community",
      updatedByUid: STAFF_UID,
      updatedByName: "Hendra Wijaya",
      items: [{ pengumumanId: "PNG-001", judul: "Kerja Bakti" }],
      meta: { kind: "pengumuman" },
      updatedAt: past,
    })
  );

  await assertSucceeds(
    staffDb.collection("workspaces").doc(WORKSPACE_ID).collection("staff_sync").doc("warga").set({
      ownerId: ADMIN_UID,
      bundleId: "warga",
      updatedByUid: STAFF_UID,
      items: [{ wargaId: "WRG-001", nama: "Budi Santoso", noHp: "0812" }],
      updatedAt: past,
    })
  );

  // Ghost field rejection (Shadow Update test)
  await assertFails(
    staffDb.collection("workspaces").doc(WORKSPACE_ID).collection("live").doc("settings").set({
      ownerId: ADMIN_UID,
      sectionId: "settings",
      updatedByUid: STAFF_UID,
      updatedByName: "Hendra Wijaya",
      items: [],
      meta: {},
      ghostAdminFlag: true,
      updatedAt: past,
    })
  );

  // Future timestamp rejection
  await assertFails(
    staffDb.collection("workspaces").doc(WORKSPACE_ID).collection("live").doc("umkm").set({
      ownerId: ADMIN_UID,
      sectionId: "umkm",
      updatedByUid: STAFF_UID,
      updatedByName: "Hendra Wijaya",
      items: [],
      meta: {},
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Citizen submits citizen_request and queries only own submissions; admin and staff query requests and write resolution", async () => {
  await seedWorkspaceAndRoles();
  const wargaDb = verifiedAuth(WARGA_UID, "budi@gmail.com");
  const adminDb = verifiedAuth(ADMIN_UID, "admin@rt32.id");
  const staffDb = verifiedAuth(STAFF_UID, "ketua@rt32.id");
  const past = new Date(Date.now() - 2000);

  const reqRef = wargaDb
    .collection("workspaces")
    .doc(WORKSPACE_ID)
    .collection("citizen_requests")
    .doc("REQ-001");

  // Citizen cannot pre-forge recordStatus on create
  await assertFails(
    reqRef.set({
      ownerId: ADMIN_UID,
      submittedByUid: WARGA_UID,
      requestType: "surat",
      recordId: "SRT-001",
      payload: { jenisSurat: "Domisili" },
      status: "pending",
      recordStatus: "Disetujui",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    reqRef.set({
      ownerId: ADMIN_UID,
      submittedByUid: WARGA_UID,
      requestType: "surat",
      recordId: "SRT-001",
      payload: { jenisSurat: "Domisili" },
      status: "pending",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Filtered query by submittedByUid succeeds; unfiltered list fails for citizen
  await assertSucceeds(
    wargaDb
      .collection("workspaces")
      .doc(WORKSPACE_ID)
      .collection("citizen_requests")
      .where("submittedByUid", "==", WARGA_UID)
      .get()
  );
  await assertFails(
    wargaDb.collection("workspaces").doc(WORKSPACE_ID).collection("citizen_requests").get()
  );

  // Admin and promoted staff query by ownerId and write resolution status/note
  await assertSucceeds(
    adminDb
      .collection("workspaces")
      .doc(WORKSPACE_ID)
      .collection("citizen_requests")
      .where("ownerId", "==", ADMIN_UID)
      .get()
  );
  await assertSucceeds(
    staffDb
      .collection("workspaces")
      .doc(WORKSPACE_ID)
      .collection("citizen_requests")
      .where("ownerId", "==", ADMIN_UID)
      .get()
  );
  await assertSucceeds(
    staffDb
      .collection("workspaces")
      .doc(WORKSPACE_ID)
      .collection("citizen_requests")
      .doc("REQ-001")
      .update({
        status: "processed",
        recordStatus: "Disetujui",
        staffNote: "Surat siap diambil di rumah Ketua RT.",
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

test("Active member can read expanded live sections (demografi, service, security, complaints, votes, accounts) while outsider and arbitrary sections fail", async () => {
  await seedWorkspaceAndRoles();
  const adminDb = verifiedAuth(ADMIN_UID, "admin@rt32.id");
  const wargaDb = verifiedAuth(WARGA_UID, "budi@gmail.com");
  const outsiderDb = verifiedAuth(OUTSIDER_UID, "stranger@gmail.com");
  const past = new Date(Date.now() - 2000);

  const sections = ["demografi", "service", "security", "complaints", "votes", "accounts"];
  for (const sec of sections) {
    await assertSucceeds(
      adminDb.collection("workspaces").doc(WORKSPACE_ID).collection("live").doc(sec).set({
        ownerId: ADMIN_UID,
        sectionId: sec,
        updatedByUid: ADMIN_UID,
        updatedByName: "Super Admin RT 32",
        items: [{ id: `${sec}_1` }],
        meta: { count: 1 },
        updatedAt: past,
      })
    );

    await assertSucceeds(
      wargaDb.collection("workspaces").doc(WORKSPACE_ID).collection("live").doc(sec).get()
    );

    await assertFails(
      outsiderDb.collection("workspaces").doc(WORKSPACE_ID).collection("live").doc(sec).get()
    );

    await assertFails(
      wargaDb.collection("workspaces").doc(WORKSPACE_ID).collection("live").doc(sec).set({
        ownerId: ADMIN_UID,
        sectionId: sec,
        updatedByUid: WARGA_UID,
        updatedByName: "Budi",
        items: [],
        meta: {},
        updatedAt: past,
      })
    );
  }

  // Arbitrary unknown sectionId must be rejected
  await assertFails(
    adminDb.collection("workspaces").doc(WORKSPACE_ID).collection("live").doc("unknown_section").set({
      ownerId: ADMIN_UID,
      sectionId: "unknown_section",
      updatedByUid: ADMIN_UID,
      updatedByName: "Super Admin RT 32",
      items: [],
      meta: {},
      updatedAt: past,
    })
  );
});

