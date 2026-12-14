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
  where,
  getDocs,
  writeBatch,
  increment,
  serverTimestamp,
  Timestamp,
} = require("firebase/firestore");

const PROJECT_ID = "pokemeta-rules-test";
const DATABASE_ID = "ai-studio-android-pokemeta-096b6ea6-fe32-4d38-a2c2-a49b3254a2c4";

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
        port: 8085,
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
    const anonDb = testEnv.unauthenticatedContext().firestore(DATABASE_ID);
    await assertFails(getDoc(doc(anonDb, "profiles", "alice")));
    await assertFails(setDoc(doc(anonDb, "profiles", "alice"), makeProfile("alice")));
    await assertFails(getDocs(query(collection(anonDb, "team_posts"), where("visibility", "==", "public"))));
    await assertFails(setDoc(doc(anonDb, "team_posts", "post_1"), makeTeamPost("alice")));
    await assertFails(getDoc(doc(anonDb, "unknown_collection", "doc_1")));
  });

  test("Profiles: owner can create/update/read, other signed-in user can get but cannot edit or list all", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
    const bobDb = testEnv.authenticatedContext("bob").firestore(DATABASE_ID);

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

    // Bob can read Alice's public profile via get(), but cannot overwrite or list all profiles
    await assertSucceeds(getDoc(doc(bobDb, "profiles", "alice")));
    await assertFails(updateDoc(doc(bobDb, "profiles", "alice"), { displayName: "Hacked", updatedAt: serverTimestamp() }));
    await assertFails(getDocs(collection(bobDb, "profiles")));
    await assertSucceeds(getDocs(query(collection(aliceDb, "profiles"), where("userId", "==", "alice"))));
  });

  test("TeamPosts: create, query with visibility==public, owner edit/delete, and cross-user protections", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
    const bobDb = testEnv.authenticatedContext("bob").firestore(DATABASE_ID);

    // Valid post creation
    await assertSucceeds(setDoc(doc(aliceDb, "team_posts", "post_1"), makeTeamPost("alice")));

    // Reject non-zero initial likesCount or extra 'id' field
    await assertFails(setDoc(doc(aliceDb, "team_posts", "post_bad"), makeTeamPost("alice", { likesCount: 10 })));
    await assertFails(setDoc(doc(aliceDb, "team_posts", "post_bad2"), makeTeamPost("alice", { id: "post_bad2" })));
    await assertFails(setDoc(doc(bobDb, "team_posts", "post_spoof"), makeTeamPost("alice")));

    // Query alignment: must include visibility == 'public'
    await assertSucceeds(getDocs(query(collection(bobDb, "team_posts"), where("visibility", "==", "public"))));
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
    const aliceDb = testEnv.authenticatedContext("alice").firestore(DATABASE_ID);
    const bobDb = testEnv.authenticatedContext("bob").firestore(DATABASE_ID);

    await assertSucceeds(setDoc(doc(aliceDb, "team_posts", "post_1"), makeTeamPost("alice")));

    // Standalone likesCount manipulation without atomic like doc MUST FAIL
    await assertFails(
      updateDoc(doc(bobDb, "team_posts", "post_1"), {
        likesCount: increment(1),
        updatedAt: serverTimestamp(),
      })
    );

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

    // Atomic WriteBatch: delete like doc + decrement likesCount SUCCEEDS
    const unlikeBatch = writeBatch(bobDb);
    unlikeBatch.delete(doc(bobDb, "team_posts", "post_1", "likes", "bob"));
    unlikeBatch.update(doc(bobDb, "team_posts", "post_1"), {
      likesCount: increment(-1),
      updatedAt: serverTimestamp(),
    });
    await assertSucceeds(unlikeBatch.commit());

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
      commentsCount: increment(1),
      updatedAt: serverTimestamp(),
    });
    await assertSucceeds(commentBatch.commit());

    // Query comments with postId == 'post_1' succeeds
    await assertSucceeds(
      getDocs(query(collection(aliceDb, "team_posts", "post_1", "comments"), where("postId", "==", "post_1")))
    );

    // Post owner (Alice) can moderate/delete Bob's comment on her post
    await assertSucceeds(deleteDoc(doc(aliceDb, "team_posts", "post_1", "comments", "cmt_1")));
  });
});
