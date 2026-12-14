const { test, describe, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");
const {
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  query,
  limit,
  where,
  getDocs,
  writeBatch,
  increment,
  serverTimestamp,
  Timestamp,
} = require("firebase/firestore");

// Tests use only the disposable local emulator and its default database.
const PROJECT_ID = "demo-pokemeta";

let testEnv;

function makeProfile(uid, overrides = {}) {
  return {
    userId: uid,
    displayName: "Cynthia",
    trainerTitle: "Maître Champions M-D",
    bio: "Spécialiste Méga-Carchacrok et équilibrage Duo.",
    avatarType: "trainer",
    avatarId: "cynthia",
    avatarUrl: "https://play.pokemonshowdown.com/sprites/trainers/cynthia.png",
    favoriteFormat: "champions_reg_md",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

function makeTeamPost(uid, overrides = {}) {
  return {
    userId: uid,
    authorName: "Cynthia",
    authorAvatarType: "trainer",
    authorAvatarId: "cynthia",
    authorAvatarUrl: "https://play.pokemonshowdown.com/sprites/trainers/cynthia.png",
    title: "Méga-Drattak Hyper Balance",
    description: "Core Dragon/Acier/Fée très solide contre la meta actuelle.",
    regulationId: "champions_reg_md",
    regulationShortName: "Champions M-D",
    archetypeTag: "META",
    pokepaste: "Salamence @ Salamencite\nAbility: Intimidate\n- Hyper Voice\n- Protect",
    pokemonIds: [373, 380, 485, 727, 812, 730],
    pokemonNames: ["Drattak", "Latias", "Heatran", "Félinferno", "Gorythmic", "Oratoria"],
    pokemonTypes: ["dragon", "dragon", "fire", "fire", "grass", "water"],
    overallScore: 89,
    likesCount: 0,
    commentsCount: 0,
    visibility: "public",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
    ...overrides,
  };
}

describe("PokéMeta Firestore Security Rules", () => {
  before(async () => {
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host: "127.0.0.1",
        port: Number(process.env.POKEMETA_EMULATOR_PORT || 8085),
        rules: fs.readFileSync("firestore.rules", "utf8"),
      },
    });
  });

  after(async () => {
    if (testEnv) {
      await testEnv.cleanup();
    }
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  test("Unauthenticated users are denied on profiles, team_posts, comments, and catch-all", async () => {
    const anonDb = testEnv.unauthenticatedContext().firestore();
    await assertFails(getDoc(doc(anonDb, "profiles", "alice")));
    await assertFails(setDoc(doc(anonDb, "profiles", "alice"), makeProfile("alice")));
    await assertFails(getDocs(query(collection(anonDb, "team_posts"), where("visibility", "==", "public"), limit(60))));
    await assertFails(setDoc(doc(anonDb, "team_posts", "post_1"), makeTeamPost("alice")));
    await assertFails(getDoc(doc(anonDb, "unknown_collection", "doc_1")));
  });

  test("Profiles: owner can create/update/read, other users cannot read, edit or list profiles", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore();
    const bobDb = testEnv.authenticatedContext("bob").firestore();

    // Valid creation (with trainer sprite)
    await assertSucceeds(setDoc(doc(aliceDb, "profiles", "alice"), makeProfile("alice")));

    // Reject extra 'id' field or PII 'email' field
    await assertFails(
      setDoc(doc(bobDb, "profiles", "bob"), makeProfile("bob", { email: "bob@example.com" }))
    );
    await assertFails(
      setDoc(doc(bobDb, "profiles", "bob"), makeProfile("bob", { id: "bob" }))
    );

    // Reject spoofed userId or future timestamp
    await assertFails(
      setDoc(doc(bobDb, "profiles", "bob"), makeProfile("alice"))
    );
    await assertFails(
      setDoc(
        doc(bobDb, "profiles", "bob"),
        makeProfile("bob", { createdAt: Timestamp.fromMillis(Date.now() + 600_000) })
      )
    );

    // Owner updates avatar to Pokémon sprite
    await assertSucceeds(
      updateDoc(doc(aliceDb, "profiles", "alice"), {
        avatarType: "pokemon",
        avatarId: "445",
        avatarUrl: "https://raw.githubusercontent.com/PokeAPI/sprites/master/sprites/pokemon/other/official-artwork/445.png",
        updatedAt: serverTimestamp(),
      })
    );

    await assertSucceeds(getDoc(doc(aliceDb, "profiles", "alice")));
    await assertFails(getDoc(doc(bobDb, "profiles", "alice")));
    await assertFails(updateDoc(doc(aliceDb, "profiles", "alice"), {
      avatarUrl: "https://example.org/445.png", updatedAt: serverTimestamp(),
    }));
    await assertFails(updateDoc(doc(bobDb, "profiles", "alice"), { displayName: "Hacked", updatedAt: serverTimestamp() }));
    await assertFails(getDocs(collection(bobDb, "profiles")));
    await assertSucceeds(getDocs(query(collection(aliceDb, "profiles"), where("userId", "==", "alice"))));
  });

  test("TeamPosts: create, query with visibility==public, owner edit/delete, and cross-user protections", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore();
    const bobDb = testEnv.authenticatedContext("bob").firestore();

    // Valid post creation
    await assertSucceeds(setDoc(doc(aliceDb, "profiles", "alice"), makeProfile("alice")));
    await assertSucceeds(setDoc(doc(aliceDb, "team_posts", "post_1"), makeTeamPost("alice")));

    // Reject non-zero initial likesCount or extra 'id' field
    await assertFails(setDoc(doc(aliceDb, "team_posts", "post_bad"), makeTeamPost("alice", { likesCount: 10 })));
    await assertFails(setDoc(doc(aliceDb, "team_posts", "post_bad2"), makeTeamPost("alice", { id: "post_bad2" })));
    await assertFails(setDoc(doc(bobDb, "team_posts", "post_spoof"), makeTeamPost("alice")));

    await assertFails(setDoc(doc(aliceDb, "team_posts", "mismatch"), makeTeamPost("alice", { authorName: "Red" })));
    await assertFails(setDoc(doc(aliceDb, "team_posts", "invalid_team"), makeTeamPost("alice", { pokemonIds: [1] })));
    await assertFails(getDocs(query(collection(bobDb, "team_posts"), where("visibility", "==", "public"))));

    // Query alignment: must include visibility == 'public'
    await assertSucceeds(getDocs(query(collection(bobDb, "team_posts"), where("visibility", "==", "public"), limit(60))));
    await assertFails(getDocs(collection(bobDb, "team_posts")));

    // Owner can edit title/description; Bob cannot edit or delete Alice's post
    await assertSucceeds(
      updateDoc(doc(aliceDb, "team_posts", "post_1"), {
        title: "Méga-Drattak v2",
        updatedAt: serverTimestamp(),
      })
    );
    await assertFails(
      updateDoc(doc(bobDb, "team_posts", "post_1"), {
        title: "Hijacked",
        updatedAt: serverTimestamp(),
      })
    );
    await assertFails(deleteDoc(doc(bobDb, "team_posts", "post_1")));
    await assertSucceeds(deleteDoc(doc(aliceDb, "team_posts", "post_1")));
  });

  test("Atomic Likes WriteBatch and Comments CRUD + moderation", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore();
    const bobDb = testEnv.authenticatedContext("bob").firestore();

    await assertSucceeds(setDoc(doc(aliceDb, "profiles", "alice"), makeProfile("alice")));
    await assertSucceeds(setDoc(doc(aliceDb, "team_posts", "post_1"), makeTeamPost("alice")));

    // Standalone likesCount manipulation without atomic like doc MUST FAIL
    await assertFails(
      updateDoc(doc(bobDb, "team_posts", "post_1"), {
        likesCount: increment(1),
        updatedAt: serverTimestamp(),
      })
    );

    await assertFails(setDoc(doc(bobDb, "team_posts", "post_1", "likes", "bob"), {
      postId: "post_1", userId: "bob", createdAt: serverTimestamp(),
    }));

    // Atomic WriteBatch: create like doc + increment likesCount SUCCEEDS
    const likeBatch = writeBatch(bobDb);
    likeBatch.set(doc(bobDb, "team_posts", "post_1", "likes", "bob"), {
      postId: "post_1",
      userId: "bob",
      createdAt: serverTimestamp(),
    });
    likeBatch.update(doc(bobDb, "team_posts", "post_1"), {
      likesCount: increment(1),
      updatedAt: serverTimestamp(),
    });
    await assertSucceeds(likeBatch.commit());

    await assertSucceeds(getDoc(doc(bobDb, "team_posts", "post_1", "likes", "bob")));
    await assertFails(getDoc(doc(aliceDb, "team_posts", "post_1", "likes", "bob")));
    await assertFails(deleteDoc(doc(bobDb, "team_posts", "post_1", "likes", "bob")));

    // Atomic WriteBatch: delete like doc + decrement likesCount SUCCEEDS
    const unlikeBatch = writeBatch(bobDb);
    unlikeBatch.delete(doc(bobDb, "team_posts", "post_1", "likes", "bob"));
    unlikeBatch.update(doc(bobDb, "team_posts", "post_1"), {
      likesCount: increment(-1),
      updatedAt: serverTimestamp(),
    });
    await assertSucceeds(unlikeBatch.commit());

    await assertSucceeds(setDoc(doc(bobDb, "profiles", "bob"), makeProfile("bob", {
      displayName: "Red", avatarId: "red", avatarUrl: "https://play.pokemonshowdown.com/sprites/trainers/red.png",
    })));
    await assertFails(updateDoc(doc(bobDb, "team_posts", "post_1"), {
      lastCommentId: "cmt_1", commentsCount: increment(1), updatedAt: serverTimestamp(),
    }));

    // Bob posts a comment atomically with commentsCount increment
    const commentBatch = writeBatch(bobDb);
    commentBatch.set(doc(bobDb, "team_posts", "post_1", "comments", "cmt_1"), {
      postId: "post_1",
      userId: "bob",
      authorName: "Red",
      authorAvatarType: "trainer",
      authorAvatarId: "red",
      authorAvatarUrl: "https://play.pokemonshowdown.com/sprites/trainers/red.png",
      text: "Super core Méga-Drattak ! Tu joues quoi contre Distorsion ?",
      createdAt: serverTimestamp(),
    });
    commentBatch.update(doc(bobDb, "team_posts", "post_1"), {
      lastCommentId: "cmt_1",
      commentsCount: increment(1),
      updatedAt: serverTimestamp(),
    });
    await assertSucceeds(commentBatch.commit());

    // Query comments with postId == 'post_1' succeeds
    await assertSucceeds(
      getDocs(query(collection(aliceDb, "team_posts", "post_1", "comments"), where("postId", "==", "post_1"), limit(100)))
    );

    // Post owner (Alice) can moderate/delete Bob's comment on her post
    const comment = doc(aliceDb, "team_posts", "post_1", "comments", "cmt_1");
    await assertFails(deleteDoc(comment));
    const moderation = writeBatch(aliceDb);
    moderation.delete(comment);
    moderation.update(doc(aliceDb, "team_posts", "post_1"), {
      lastCommentId: "cmt_1", commentsCount: increment(-1), updatedAt: serverTimestamp(),
    });
    await assertSucceeds(moderation.commit());
    await assertSucceeds(updateDoc(doc(aliceDb, "team_posts", "post_1"), {
      title: "Révision", updatedAt: serverTimestamp(),
    }));
  });

  test("Only public posts can expose comments and only within the query limit", async () => {
    const db = testEnv.authenticatedContext("carol").firestore();
    await testEnv.withSecurityRulesDisabled(async context => {
      const fixture = context.firestore();
      for (const id of ["hidden", "visible"]) {
        await setDoc(doc(fixture, "team_posts", id), makeTeamPost("alice", {
          visibility: id === "hidden" ? "private" : "public",
        }));
        await setDoc(doc(fixture, "team_posts", id, "comments", "c1"), {postId: id});
      }
    });
    await assertFails(getDoc(doc(db, "team_posts", "hidden")));
    await assertFails(getDoc(doc(db, "team_posts", "hidden", "comments", "c1")));
    await assertSucceeds(getDoc(doc(db, "team_posts", "visible", "comments", "c1")));
    const comments = collection(db, "team_posts", "visible", "comments");
    await assertFails(getDocs(query(comments, where("postId", "==", "visible"), limit(101))));
    await testEnv.withSecurityRulesDisabled(async context => {
      await deleteDoc(doc(context.firestore(), "team_posts", "visible"));
    });
    await assertFails(getDoc(doc(db, "team_posts", "visible", "comments", "c1")));
  });
});
