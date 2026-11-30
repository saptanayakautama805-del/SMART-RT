const test = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const { createRequire } = require('node:module');

const globalRequire = createRequire('/usr/local/lib/node_modules/@firebase/rules-unit-testing/package.json');
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require('/usr/local/lib/node_modules/@firebase/rules-unit-testing');
const {
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  getDocs,
  query,
  orderBy,
  serverTimestamp,
  Timestamp,
} = globalRequire('firebase/firestore');

const PROJECT_ID = 'gen-lang-client-0505911389';
const RULES = fs.readFileSync('firestore.rules', 'utf8');

let testEnv;

test.before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: '127.0.0.1',
      port: 8085,
      rules: RULES,
    },
  });
});

test.after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

test.beforeEach(async () => {
  await testEnv.clearFirestore();
});

function adminPayload(overrides = {}) {
  return {
    email: 'saptanayakautama805@gmail.com',
    displayName: 'Raden Mahendra',
    role: 'super_admin',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

function memberPayload(ownerId, overrides = {}) {
  return {
    ownerId,
    username: 'ketuart32',
    nama: 'Hendra Wijaya',
    noHp: '08122701003',
    wargaId: 'WRG-003',
    role: 'ketua_rt',
    status: 'aktif',
    passwordHash: 'a1b2c3d4e5f6a1b2c3d4e5f6a1b2c3d4',
    passwordSalt: 'salt12345678',
    tanggalDaftar: '2026-11-30',
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

test('unauthenticated requests are denied on all paths', async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(unauthDb, 'admins', 'alice')));
  await assertFails(setDoc(doc(unauthDb, 'users', 'alice', 'rt_settings', 'BRAND_SUBTITLE'), {
    ownerId: 'alice',
    kunci: 'BRAND_SUBTITLE',
    nilai: 'RT 32 RW 07',
    updatedAt: serverTimestamp(),
  }));
  await assertFails(getDocs(collection(unauthDb, 'users', 'alice', 'kas_transaksi')));
  await assertFails(getDocs(collection(unauthDb, 'users', 'alice', 'warga')));
  await assertFails(getDoc(doc(unauthDb, 'random', 'doc')));
});

test('verified owner can write and query rt_settings, warga, kas_transaksi (no delete), and rt_modules', async () => {
  const aliceDb = testEnv.authenticatedContext('alice', {
    email: 'saptanayakautama805@gmail.com',
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext('bob', {
    email: 'bob@example.com',
    email_verified: true,
  }).firestore();

  // Admin + Member
  await assertSucceeds(setDoc(doc(aliceDb, 'admins', 'alice'), adminPayload()));
  await assertSucceeds(setDoc(doc(aliceDb, 'users', 'alice', 'member_accounts', 'USR-002'), memberPayload('alice')));

  // Editable branding setting
  await assertSucceeds(setDoc(doc(aliceDb, 'users', 'alice', 'rt_settings', 'BRAND_SUBTITLE'), {
    ownerId: 'alice',
    kunci: 'BRAND_SUBTITLE',
    nilai: 'RT 32 RW 07',
    keterangan: 'Sub-judul branding',
    updatedAt: serverTimestamp(),
  }));

  // Warga record
  await assertSucceeds(setDoc(doc(aliceDb, 'users', 'alice', 'warga', 'WRG-001'), {
    ownerId: 'alice',
    wargaId: 'WRG-001',
    nama: 'Budi Santoso',
    noHp: '08122701001',
    alamat: 'Jl. Kricak Kidul No. 12',
    blok: 'Blok A-01',
    statusKependudukan: 'Tetap',
    tanggalInput: '2026-01-10',
    updatedAt: serverTimestamp(),
  }));

  // Kas transaction (audit trail: delete must be denied!)
  await assertSucceeds(setDoc(doc(aliceDb, 'users', 'alice', 'kas_transaksi', 'KAS-001'), {
    ownerId: 'alice',
    transaksiId: 'KAS-001',
    tanggal: '2026-11-30',
    jenis: 'Masuk',
    kategori: 'Iuran Warga',
    keterangan: 'Iuran rutin',
    keteranganPublik: 'Iuran Warga',
    nominal: 4250000,
    petugas: 'Bendahara',
    status: 'Disetujui',
    diperiksaOleh: 'Ketua RT',
    diperiksaPada: '2026-11-30',
    createdAtMillis: 1732924800000,
    updatedAt: serverTimestamp(),
  }));
  await assertFails(deleteDoc(doc(aliceDb, 'users', 'alice', 'kas_transaksi', 'KAS-001')));

  // Reject invalid nominal <= 0
  await assertFails(setDoc(doc(aliceDb, 'users', 'alice', 'kas_transaksi', 'KAS-BAD'), {
    ownerId: 'alice',
    transaksiId: 'KAS-BAD',
    tanggal: '2026-11-30',
    jenis: 'Masuk',
    kategori: 'Iuran',
    nominal: 0,
    status: 'Menunggu',
    updatedAt: serverTimestamp(),
  }));

  // Module doc
  await assertSucceeds(setDoc(doc(aliceDb, 'users', 'alice', 'rt_modules', 'pengumuman_PNG-001'), {
    ownerId: 'alice',
    moduleType: 'pengumuman',
    recordId: 'PNG-001',
    payload: { judul: 'Kerja Bakti', isi: 'Minggu pagi', status: 'Terbit' },
    updatedAt: serverTimestamp(),
  }));

  // Cross-user isolation
  await assertFails(getDocs(collection(bobDb, 'users', 'alice', 'warga')));
  await assertFails(getDocs(collection(bobDb, 'users', 'alice', 'rt_settings')));
  await assertFails(getDocs(collection(bobDb, 'users', 'alice', 'kas_transaksi')));
  await assertFails(setDoc(doc(bobDb, 'users', 'alice', 'rt_modules', 'sos_SOS-1'), {
    ownerId: 'bob',
    moduleType: 'sos',
    recordId: 'SOS-1',
    payload: {},
    updatedAt: serverTimestamp(),
  }));

  // Query alignment
  const kasSnap = await assertSucceeds(
    getDocs(query(collection(aliceDb, 'users', 'alice', 'kas_transaksi'), orderBy('tanggal')))
  );
  assert.equal(kasSnap.size, 1);
});

test('partial updates and immutable field guards work on admin and member accounts', async () => {
  const aliceDb = testEnv.authenticatedContext('alice', {
    email: 'saptanayakautama805@gmail.com',
    email_verified: true,
  }).firestore();

  await assertSucceeds(setDoc(doc(aliceDb, 'admins', 'alice'), adminPayload()));
  await assertSucceeds(setDoc(doc(aliceDb, 'users', 'alice', 'member_accounts', 'USR-002'), memberPayload('alice')));

  await assertSucceeds(updateDoc(doc(aliceDb, 'users', 'alice', 'member_accounts', 'USR-002'), {
    status: 'nonaktif',
    updatedAt: serverTimestamp(),
  }));
  await assertFails(updateDoc(doc(aliceDb, 'admins', 'alice'), {
    createdAt: Timestamp.fromMillis(1000),
    updatedAt: serverTimestamp(),
  }));
});
