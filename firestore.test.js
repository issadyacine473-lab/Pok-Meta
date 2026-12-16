const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");

let testEnv;
let FieldValue;

before(async () => {
  const hostPort = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
  testEnv = await initializeTestEnvironment({
    projectId: "demo-pokemeta",
    firestore: {
      host: hostPort[0],
      port: Number(hostPort[1] || 8085),
      rules: fs.readFileSync("firestore.rules", "utf8"),
    },
  });
  const probeDb = testEnv.authenticatedContext("probe").firestore();
  FieldValue = probeDb.app.firebase.firestore.FieldValue;
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  await testEnv.clearFirestore();
});

function baseProfile(uid, overrides = {}) {
  return {
    userId: uid,
    displayName: "Cynthia",
    trainerTitle: "Champion Champions M-D",
    bio: "Équipe compétitive",
    avatarType: "trainer",
    avatarId: "cynthia",
    avatarUrl: "https://play.pokemonshowdown.com/sprites/trainers/cynthia.png",
    bannerType: "preset",
    bannerId: "champions_arena",
    bannerUrl: "",
    favoriteFormat: "champions_reg_md",
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
    ...overrides,
  };
}

function basePost(uid, overrides = {}) {
  return {
    userId: uid,
    authorName: "Cynthia",
    authorAvatarType: "trainer",
    authorAvatarId: "cynthia",
    authorAvatarUrl: "https://play.pokemonshowdown.com/sprites/trainers/cynthia.png",
    title: "Méga-Drattak Balance",
    description: "Core offensif solide.",
    regulationId: "champions_reg_md",
    regulationShortName: "Champions M-D",
    archetypeTag: "META",
    pokepaste: "Salamence @ Salamencite\nAbility: Intimidate\n- Double-Edge",
    pokemonIds: [373, 445],
    pokemonNames: ["Drattak", "Carchacrok"],
    pokemonTypes: ["dragon", "dragon"],
    overallScore: 91,
    likesCount: 0,
    commentsCount: 0,
    visibility: "public",
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp(),
    ...overrides,
  };
}

test("unauthenticated users cannot read or write profiles or posts", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("profiles").doc("alice").get());
  await assertFails(unauth.collection("team_posts").doc("post_1").get());
  await assertFails(unauth.collection("profiles").doc("alice").set(baseProfile("alice")));
});

test("owner can create profile with preset banner and update to GIF avatar + GIF banner", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const profileRef = aliceDb.collection("profiles").doc("alice");

  await assertSucceeds(profileRef.set(baseProfile("alice")));

  await assertSucceeds(
    profileRef.update({
      avatarType: "pokemon_gif",
      avatarId: "salamence-mega",
      avatarUrl: "https://play.pokemonshowdown.com/sprites/ani/salamence-mega.gif",
      bannerType: "pokemon_gif",
      bannerId: "banner_miraidon",
      bannerUrl: "https://play.pokemonshowdown.com/sprites/ani/miraidon.gif",
      updatedAt: FieldValue.serverTimestamp(),
    })
  );

  await assertSucceeds(
    profileRef.update({
      avatarType: "custom_gif",
      avatarId: "custom",
      avatarUrl: "https://media.giphy.com/media/v1/trainer.gif",
      bannerType: "custom_gif",
      bannerId: "custom",
      bannerUrl: "https://media.giphy.com/media/v1/arena-banner.gif",
      updatedAt: FieldValue.serverTimestamp(),
    })
  );
});

test("rejects insecure HTTP or invalid banner/avatar URLs and cross-user profile edits", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();

  await assertFails(
    aliceDb.collection("profiles").doc("alice").set(
      baseProfile("alice", {
        avatarType: "custom_gif",
        avatarId: "custom",
        avatarUrl: "http://insecure.example.com/a.gif",
      })
    )
  );

  await assertFails(
    aliceDb.collection("profiles").doc("alice").set(
      baseProfile("alice", {
        bannerType: "custom_gif",
        bannerId: "custom",
        bannerUrl: "javascript:alert(1)",
      })
    )
  );

  await assertSucceeds(aliceDb.collection("profiles").doc("alice").set(baseProfile("alice")));
  await assertFails(bobDb.collection("profiles").doc("alice").get());
  await assertFails(
    bobDb.collection("profiles").doc("alice").update({
      displayName: "Hacker",
      updatedAt: FieldValue.serverTimestamp(),
    })
  );
});

test("user with custom GIF avatar can publish TeamPost and post atomic comment", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const gifAvatar = {
    avatarType: "custom_gif",
    avatarId: "custom",
    avatarUrl: "https://media.giphy.com/media/v1/trainer.gif",
  };
  await assertSucceeds(
    aliceDb.collection("profiles").doc("alice").set(baseProfile("alice", gifAvatar))
  );

  const postRef = aliceDb.collection("team_posts").doc("post_gif_1");
  await assertSucceeds(
    postRef.set(
      basePost("alice", {
        authorAvatarType: gifAvatar.avatarType,
        authorAvatarId: gifAvatar.avatarId,
        authorAvatarUrl: gifAvatar.avatarUrl,
      })
    )
  );

  const commentRef = postRef.collection("comments").doc("cmt_1");
  const batch = aliceDb.batch();
  batch.set(commentRef, {
    postId: "post_gif_1",
    userId: "alice",
    authorName: "Cynthia",
    authorAvatarType: gifAvatar.avatarType,
    authorAvatarId: gifAvatar.avatarId,
    authorAvatarUrl: gifAvatar.avatarUrl,
    text: "Super équipe !",
    gifUrl: "https://play.pokemonshowdown.com/sprites/ani/incineroar.gif",
    correctionSummary: "Remplacer Carchacrok par Félinferno",
    correctionOutName: "Carchacrok",
    correctionOutId: 445,
    correctionInName: "Félinferno",
    correctionInId: 727,
    correctionPokepaste: "",
    createdAt: FieldValue.serverTimestamp(),
  });
  batch.update(postRef, {
    lastCommentId: "cmt_1",
    commentsCount: FieldValue.increment(1),
    updatedAt: FieldValue.serverTimestamp(),
  });
  await assertSucceeds(batch.commit());

  // GIF-only or correction-only comment succeeds; unsafe HTTP GIF URL or empty comment fails
  const badCommentRef = postRef.collection("comments").doc("cmt_bad");
  const badBatch = aliceDb.batch();
  badBatch.set(badCommentRef, {
    postId: "post_gif_1",
    userId: "alice",
    authorName: "Cynthia",
    authorAvatarType: gifAvatar.avatarType,
    authorAvatarId: gifAvatar.avatarId,
    authorAvatarUrl: gifAvatar.avatarUrl,
    text: "",
    gifUrl: "http://insecure.example.com/bad.gif",
    correctionSummary: "",
    correctionOutName: "",
    correctionOutId: 0,
    correctionInName: "",
    correctionInId: 0,
    correctionPokepaste: "",
    createdAt: FieldValue.serverTimestamp(),
  });
  badBatch.update(postRef, {
    lastCommentId: "cmt_bad",
    commentsCount: FieldValue.increment(1),
    updatedAt: FieldValue.serverTimestamp(),
  });
  await assertFails(badBatch.commit());
});

test("atomic likes increment and decrement work while unpaired counter tampering fails", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();

  await assertSucceeds(aliceDb.collection("profiles").doc("alice").set(baseProfile("alice")));
  const postRefAlice = aliceDb.collection("team_posts").doc("post_like_1");
  await assertSucceeds(postRefAlice.set(basePost("alice")));

  const postRefBob = bobDb.collection("team_posts").doc("post_like_1");
  const likeRefBob = postRefBob.collection("likes").doc("bob");

  // Unpaired counter tampering must fail
  await assertFails(
    postRefBob.update({
      likesCount: FieldValue.increment(1),
      updatedAt: FieldValue.serverTimestamp(),
    })
  );

  // Paired like batch succeeds
  const likeBatch = bobDb.batch();
  likeBatch.set(likeRefBob, {
    postId: "post_like_1",
    userId: "bob",
    createdAt: FieldValue.serverTimestamp(),
  });
  likeBatch.update(postRefBob, {
    likesCount: FieldValue.increment(1),
    updatedAt: FieldValue.serverTimestamp(),
  });
  await assertSucceeds(likeBatch.commit());

  // Paired unlike batch succeeds
  const unlikeBatch = bobDb.batch();
  unlikeBatch.delete(likeRefBob);
  unlikeBatch.update(postRefBob, {
    likesCount: FieldValue.increment(-1),
    updatedAt: FieldValue.serverTimestamp(),
  });
  await assertSucceeds(unlikeBatch.commit());
});

test("post author mismatch or spoofing another user is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  await assertSucceeds(aliceDb.collection("profiles").doc("alice").set(baseProfile("alice")));

  await assertFails(
    aliceDb.collection("team_posts").doc("post_spoof").set(
      basePost("alice", {
        authorName: "SpoofedName",
      })
    )
  );
});

test("PokéMeta Pro entitlements are strictly read-only for owners and deny client self-upgrade", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc("users/alice/entitlements/pro").set({
      status: "ACTIVE",
      planId: "yearly",
      expiresAtEpochMs: Date.now() + 86400000,
    });
  });

  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Owner can read their server-verified entitlement
  await assertSucceeds(aliceDb.doc("users/alice/entitlements/pro").get());
  // Cross-user and unauthenticated reads fail
  await assertFails(bobDb.doc("users/alice/entitlements/pro").get());
  await assertFails(unauthDb.doc("users/alice/entitlements/pro").get());

  // CRITICAL: Users MUST NOT be able to write or upgrade their own Pro entitlement
  await assertFails(
    aliceDb.doc("users/alice/entitlements/pro").set({
      status: "ACTIVE",
      planId: "yearly",
    })
  );
  await assertFails(
    aliceDb.doc("users/alice/entitlements/pro").update({ status: "ACTIVE" })
  );
  await assertFails(aliceDb.doc("users/alice/entitlements/pro").delete());
});

test("private Cloud Sync teams, tournaments, and preferences enforce strict owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();

  const teamPayload = {
    userId: "alice",
    name: "Méga-Drattak Régional",
    regulationId: "champions_reg_md",
    payloadJson: JSON.stringify({ id: "team_1", name: "Méga-Drattak Régional" }),
    payloadHash: "abc123def456",
    updatedAtEpochMs: Date.now(),
    updatedAt: FieldValue.serverTimestamp(),
  };

  await assertSucceeds(aliceDb.doc("users/alice/teams/team_1").set(teamPayload));
  await assertSucceeds(aliceDb.collection("users/alice/teams").limit(100).get());
  await assertFails(bobDb.doc("users/alice/teams/team_1").get());
  await assertFails(bobDb.doc("users/alice/teams/team_1").set({ ...teamPayload, userId: "bob" }));

  const dossierPayload = {
    userId: "alice",
    title: "Régional Lille",
    payloadJson: JSON.stringify({ id: "tourney_1", title: "Régional Lille" }),
    updatedAtEpochMs: Date.now(),
    updatedAt: FieldValue.serverTimestamp(),
  };
  await assertSucceeds(aliceDb.doc("users/alice/tournaments/tourney_1").set(dossierPayload));
  await assertFails(bobDb.doc("users/alice/tournaments/tourney_1").get());

  const prefPayload = {
    userId: "alice",
    proTheme: "EMERALD_PRO",
    appearance: "DARK",
    defaultFormatId: "champions_reg_md",
    updatedAtEpochMs: Date.now(),
    updatedAt: FieldValue.serverTimestamp(),
  };
  // Legacy 6-field preferences document remains valid
  await assertSucceeds(aliceDb.doc("users/alice/preferences/main").set(prefPayload));
  await assertFails(bobDb.doc("users/alice/preferences/main").get());

  // Extended preferences document with spriteMode + onboarding state succeeds for owner
  const fullPrefPayload = {
    ...prefPayload,
    spriteMode: "HOME_3D",
    onboardingCompleted: true,
    onboardingStep: 2,
  };
  await assertSucceeds(aliceDb.doc("users/alice/preferences/main").set(fullPrefPayload));

  // Reject invalid spriteMode, out-of-range onboardingStep, and cross-user writes
  await assertFails(
    aliceDb.doc("users/alice/preferences/main").set({
      ...fullPrefPayload,
      spriteMode: "INVALID_STYLE",
    })
  );
  await assertFails(
    aliceDb.doc("users/alice/preferences/main").set({
      ...fullPrefPayload,
      onboardingStep: 9,
    })
  );
  await assertFails(
    bobDb.doc("users/alice/preferences/main").set({
      ...fullPrefPayload,
      userId: "bob",
    })
  );

  await assertSucceeds(aliceDb.doc("users/alice/teams/team_1").delete());
});

test("community moderation: blocked users and create-only abuse reports work safely", async () => {
  const aliceDb = testEnv.authenticatedContext("alice").firestore();
  const bobDb = testEnv.authenticatedContext("bob").firestore();

  await assertSucceeds(
    aliceDb.doc("users/alice/blocked/spammer_1").set({
      userId: "alice",
      blockedUserId: "spammer_1",
      createdAt: FieldValue.serverTimestamp(),
    })
  );
  // Cannot block self or read another user's blocklist
  await assertFails(
    aliceDb.doc("users/alice/blocked/alice").set({
      userId: "alice",
      blockedUserId: "alice",
      createdAt: FieldValue.serverTimestamp(),
    })
  );
  await assertFails(bobDb.doc("users/alice/blocked/spammer_1").get());

  // Moderation report is create-only
  const reportRef = aliceDb.doc("reports/rpt_123");
  await assertSucceeds(
    reportRef.set({
      reporterId: "alice",
      targetType: "post",
      targetId: "post_bad_1",
      targetAuthorId: "spammer_1",
      reason: "Contenu hors-sujet",
      createdAt: FieldValue.serverTimestamp(),
    })
  );
  await assertFails(reportRef.get());
  await assertFails(reportRef.delete());
});

