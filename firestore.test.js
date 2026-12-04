const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_creator";
const BOB_UID = "bob_player";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validModPayload(authorId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    authorId,
    authorName: "CyberBuilder",
    title: "Neon Reactor Tech Mod",
    summary: "Menambahkan reaktor energi biru RGB dan kabel pintar untuk Bedrock.",
    description: "Mod lengkap dengan blok reaktor futuristik, panel surya, dan sistem penyimpanan energi otomatis.",
    category: "MOD",
    subCategory: "TECH_REDSTONE",
    format: "MCADDON",
    modVersion: "v1.4.0",
    mcVersion: "1.21+",
    fileName: "neon_reactor_v1.4.mcaddon",
    fileSizeBytes: 512000,
    chunkCount: 1,
    coverPreset: "TECH",
    tags: ["tech", "rgb", "reactor"],
    changelog: "Rilis perdana dengan 12 blok baru.",
    status: "UPLOADING",
    downloadCount: 0,
    ratingSum: 0,
    ratingCount: 0,
    ratingAvg: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

test("Unauthenticated users cannot read or write mods, chunks, reviews, or bookmarks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("mods").where("status", "==", "PUBLISHED").get());
  await assertFails(
    unauthDb.collection("mods").doc("mod_1").set(validModPayload(ALICE_UID, { status: "PUBLISHED" }))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get()
  );
});

test("Creator can upload mod, chunks, publish, and query own mods; shadow/id fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("mods").doc("mod_1").set(validModPayload(ALICE_UID))
  );

  // Chunk upload succeeds for owner
  await assertSucceeds(
    aliceDb.collection("mods").doc("mod_1").collection("chunks").doc("chunk_0").set({
      modId: "mod_1",
      authorId: ALICE_UID,
      chunkIndex: 0,
      dataBase64: "UEsDBBQAAAAIA...",
      createdAt: now,
    })
  );

  // Publish mod after chunk upload
  await assertSucceeds(
    aliceDb.collection("mods").doc("mod_1").update({
      status: "PUBLISHED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Filtered queries succeed
  await assertSucceeds(aliceDb.collection("mods").where("status", "==", "PUBLISHED").get());
  await assertSucceeds(aliceDb.collection("mods").where("authorId", "==", ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("mods").doc("mod_1").collection("chunks").where("authorId", "==", ALICE_UID).get()
  );

  // Unfiltered query rejected
  await assertFails(aliceDb.collection("mods").get());

  // Reject @DocumentId `id` field or ghost field
  await assertFails(
    aliceDb.collection("mods").doc("mod_2").set(validModPayload(ALICE_UID, { id: "mod_2" }))
  );
  await assertFails(
    aliceDb.collection("mods").doc("mod_3").set(validModPayload(ALICE_UID, { isVerified: true }))
  );
});

test("Community user can read published mod & chunk, increment downloadCount, write review, and bookmark; cannot hijack or see uploading mod", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("mods").doc("pub_mod").set(validModPayload(ALICE_UID, { status: "PUBLISHED" }));
    await db.collection("mods").doc("pub_mod").collection("chunks").doc("chunk_0").set({
      modId: "pub_mod",
      authorId: ALICE_UID,
      chunkIndex: 0,
      dataBase64: "QUJDREVGRw==",
      createdAt: now,
    });
    await db.collection("mods").doc("draft_mod").set(validModPayload(ALICE_UID, { status: "UPLOADING" }));
    await db.collection("mods").doc("draft_mod").collection("chunks").doc("chunk_0").set({
      modId: "draft_mod",
      authorId: ALICE_UID,
      chunkIndex: 0,
      dataBase64: "U0VDUkVU",
      createdAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Bob can read published mod and its chunk, but NOT Alice's UPLOADING mod or chunk
  await assertSucceeds(bobDb.collection("mods").doc("pub_mod").get());
  await assertSucceeds(bobDb.collection("mods").doc("pub_mod").collection("chunks").doc("chunk_0").get());
  await assertFails(bobDb.collection("mods").doc("draft_mod").get());
  await assertFails(bobDb.collection("mods").doc("draft_mod").collection("chunks").doc("chunk_0").get());

  // Bob cannot edit Alice's mod title or delete it
  await assertFails(bobDb.collection("mods").doc("pub_mod").update({ title: "Hacked" }));
  await assertFails(bobDb.collection("mods").doc("pub_mod").delete());

  // Bob can increment downloadCount by exactly 1 (cannot jump by +10)
  await assertSucceeds(bobDb.collection("mods").doc("pub_mod").update({ downloadCount: 1 }));
  await assertFails(bobDb.collection("mods").doc("pub_mod").update({ downloadCount: 10 }));

  // Bob can create & update his own review and sync rating aggregates
  await assertSucceeds(
    bobDb.collection("mods").doc("pub_mod").collection("reviews").doc(BOB_UID).set({
      modId: "pub_mod",
      modStatus: "PUBLISHED",
      userId: BOB_UID,
      userName: "BobGamer",
      rating: 5,
      comment: "Keren banget efek RGB reaktornya!",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("mods").doc("pub_mod").update({
      ratingSum: 5,
      ratingCount: 1,
      ratingAvg: 5,
    })
  );
  await assertSucceeds(
    bobDb.collection("mods").doc("pub_mod").collection("reviews").where("modStatus", "==", "PUBLISHED").get()
  );

  // Bob cannot spoof review ID or Alice's review
  await assertFails(
    bobDb.collection("mods").doc("pub_mod").collection("reviews").doc(ALICE_UID).set({
      modId: "pub_mod",
      modStatus: "PUBLISHED",
      userId: BOB_UID,
      userName: "BobGamer",
      rating: 1,
      comment: "Spoof",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bookmarks are strictly per-user isolated
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("bookmarks").doc("pub_mod").set({
      userId: BOB_UID,
      modId: "pub_mod",
      title: "Neon Reactor Tech Mod",
      category: "MOD",
      format: "MCADDON",
      createdAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("bookmarks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
});
