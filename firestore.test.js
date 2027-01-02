const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const EVE_UID = "eve_uid_789";
const CREW_ID = "crew_weekend_1";
const INVITE_CODE = "CREW-8F3A2B";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

async function seedCrewWithAlice() {
  const created = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("crews").doc(CREW_ID).set({
      ownerId: ALICE_UID,
      name: "Weekend Crew",
      inviteCode: INVITE_CODE,
      currencySymbol: "$",
      memberUids: [ALICE_UID],
      createdAt: created,
      updatedAt: created,
    });
    await db.collection("crewInvites").doc(INVITE_CODE).set({
      crewId: CREW_ID,
      crewName: "Weekend Crew",
      ownerId: ALICE_UID,
      createdAt: created,
    });
  });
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

test("Unauthenticated users cannot read or write any collection", async () => {
  await seedCrewWithAlice();
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("crews").doc(CREW_ID).get());
  await assertFails(unauth.collection("crews").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauth.collection("crewInvites").doc(INVITE_CODE).get());
  await assertFails(unauth.collection("crews").doc(CREW_ID).collection("memories").get());
});

test("User profiles are strictly isolated to owner UID", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      emoji: "😎",
      email: "alice@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update preserves immutable fields
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      activeCrewId: CREW_ID,
      updatedAt: pastDate(1000),
    })
  );

  // Bob cannot read or modify Alice's private profile / email
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: pastDate(1000) }));

  // Future timestamp rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "TimeTravel",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Crew creation, invite exact-lookup, and atomic join claim work; list on invites & unfiltered crews fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();
  const created = pastDate(10000);

  const createBatch = alice.batch();
  createBatch.set(alice.collection("crews").doc(CREW_ID), {
    ownerId: ALICE_UID,
    name: "Weekend Crew",
    inviteCode: INVITE_CODE,
    currencySymbol: "$",
    memberUids: [ALICE_UID],
    createdAt: created,
    updatedAt: created,
  });
  createBatch.set(alice.collection("crewInvites").doc(INVITE_CODE), {
    crewId: CREW_ID,
    crewName: "Weekend Crew",
    ownerId: ALICE_UID,
    createdAt: created,
  });
  await assertSucceeds(createBatch.commit());

  // Listing all invites or unfiltered crews must fail
  await assertFails(bob.collection("crewInvites").get());
  await assertFails(bob.collection("crews").get());

  // Alice's scoped crew query succeeds
  await assertSucceeds(
    alice.collection("crews").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Exact invite lookup succeeds for Bob
  await assertSucceeds(bob.collection("crewInvites").doc(INVITE_CODE).get());

  // Eve cannot join with a wrong invite code
  const badJoin = eve.batch();
  badJoin.set(eve.collection("crews").doc(CREW_ID).collection("joinClaims").doc(EVE_UID), {
    userId: EVE_UID,
    code: "WRONG-9999",
    createdAt: pastDate(2000),
  });
  badJoin.update(eve.collection("crews").doc(CREW_ID), {
    memberUids: [ALICE_UID, EVE_UID],
    updatedAt: pastDate(2000),
  });
  await assertFails(badJoin.commit());

  // Eve cannot self-join without a claim
  await assertFails(
    eve.collection("crews").doc(CREW_ID).update({
      memberUids: [ALICE_UID, EVE_UID],
      updatedAt: pastDate(2000),
    })
  );

  // Bob joins with valid atomic join claim
  const goodJoin = bob.batch();
  goodJoin.set(bob.collection("crews").doc(CREW_ID).collection("joinClaims").doc(BOB_UID), {
    userId: BOB_UID,
    code: INVITE_CODE,
    createdAt: pastDate(2000),
  });
  goodJoin.update(bob.collection("crews").doc(CREW_ID), {
    memberUids: [ALICE_UID, BOB_UID],
    updatedAt: pastDate(2000),
  });
  await assertSucceeds(goodJoin.commit());

  // Bob can now read the crew
  await assertSucceeds(bob.collection("crews").doc(CREW_ID).get());
  // Eve still cannot read the crew
  await assertFails(eve.collection("crews").doc(CREW_ID).get());
});

test("Crew subcollections allow members and reject outsiders, extra @DocumentId 'id', and ghost fields", async () => {
  await seedCrewWithAlice();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = pastDate(5000);

  // Valid Memory create (no 'id' field, optional photoUri omitted)
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("memories").doc("mem_1").set({
      userId: ALICE_UID,
      title: "Midnight Tacos",
      story: "Best tacos ever",
      locationLabel: "Corner Stand",
      tag: "#CoreMemory",
      addedBy: "Alice",
      mapX: 0.42,
      mapY: 0.58,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject extra 'id' field (would crash @DocumentId)
  await assertFails(
    alice.collection("crews").doc(CREW_ID).collection("memories").doc("mem_bad_id").set({
      id: "mem_bad_id",
      userId: ALICE_UID,
      title: "Bad ID",
      story: "",
      locationLabel: "",
      tag: "#Fail",
      addedBy: "Alice",
      mapX: 0.5,
      mapY: 0.5,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field
  await assertFails(
    alice.collection("crews").doc(CREW_ID).collection("memories").doc("mem_ghost").set({
      userId: ALICE_UID,
      title: "Ghost",
      story: "",
      locationLabel: "",
      tag: "#Fail",
      addedBy: "Alice",
      mapX: 0.5,
      mapY: 0.5,
      isVerified: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Outsider Eve cannot read/list/create memories
  await assertFails(eve.collection("crews").doc(CREW_ID).collection("memories").get());
  await assertFails(
    eve.collection("crews").doc(CREW_ID).collection("memories").doc("mem_eve").set({
      userId: EVE_UID,
      title: "Intrude",
      story: "",
      locationLabel: "",
      tag: "#No",
      addedBy: "Eve",
      mapX: 0.5,
      mapY: 0.5,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid Poll create + vote update
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("polls").doc("poll_1").set({
      userId: ALICE_UID,
      question: "Dinner?",
      options: ["Ramen", "Pizza"],
      voteCounts: [0, 0],
      createdBy: "Alice",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("polls").doc("poll_1").update({
      voteCounts: [1, 0],
      updatedAt: pastDate(1000),
    })
  );

  // Valid Expense create
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("expenses").doc("exp_1").set({
      userId: ALICE_UID,
      title: "Pizza Night",
      paidBy: "Alice",
      amount: 42.5,
      splitAmong: ["Alice", "Bob"],
      linkedPlace: "Domino's",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Reject non-positive expense amount
  await assertFails(
    alice.collection("crews").doc(CREW_ID).collection("expenses").doc("exp_bad").set({
      userId: ALICE_UID,
      title: "Free",
      paidBy: "Alice",
      amount: 0,
      splitAmong: ["Alice"],
      linkedPlace: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid Message create + reaction update
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      senderName: "Alice",
      senderEmoji: "😎",
      content: "Heading out now!",
      kind: "TEXT",
      refLabel: "",
      reactions: [],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("messages").doc("msg_1").update({
      reactions: ["🔥"],
      updatedAt: pastDate(1000),
    })
  );
  // Author Alice can edit her own message content
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("messages").doc("msg_1").update({
      content: "Heading out in 5 minutes!",
      updatedAt: pastDate(500),
    })
  );
  // Non-author Eve cannot edit Alice's message content
  await assertFails(
    eve.collection("crews").doc(CREW_ID).collection("messages").doc("msg_1").update({
      content: "Hijacked message",
      updatedAt: pastDate(250),
    })
  );

  // Valid JamTrack create + play toggle
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("jamTracks").doc("trk_1").set({
      userId: ALICE_UID,
      title: "Midnight City",
      artist: "M83",
      addedBy: "Alice",
      mood: "Late Night",
      linkUrl: "",
      votes: 1,
      playing: false,
      sessionName: "Main Jam",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("jamTracks").doc("trk_1").update({
      playing: true,
      updatedAt: pastDate(1000),
    })
  );
});

test("Invite owner check prevents hijacking another user's crew with a new invite code", async () => {
  await seedCrewWithAlice();
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();
  await assertFails(
    eve.collection("crewInvites").doc("HIJACK-999").set({
      crewId: CREW_ID,
      crewName: "Hijacked",
      ownerId: EVE_UID,
      createdAt: pastDate(2000),
    })
  );
});

test("Crew creator and co-admins can moderate members, rotate invites, and only creator can manage admins or delete crew", async () => {
  await seedCrewWithAlice();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();

  // Bob and Eve join Alice's crew
  for (const [uid, ctx, currentMembers] of [
    [BOB_UID, bob, [ALICE_UID, BOB_UID]],
    [EVE_UID, eve, [ALICE_UID, BOB_UID, EVE_UID]],
  ]) {
    const joinBatch = ctx.batch();
    joinBatch.set(ctx.collection("crews").doc(CREW_ID).collection("joinClaims").doc(uid), {
      userId: uid,
      code: INVITE_CODE,
      createdAt: pastDate(2000),
    });
    joinBatch.update(ctx.collection("crews").doc(CREW_ID), {
      memberUids: currentMembers,
      updatedAt: pastDate(2000),
    });
    await assertSucceeds(joinBatch.commit());
  }

  // Non-admin Bob cannot promote himself, kick Eve, or delete crew
  await assertFails(
    bob.collection("crews").doc(CREW_ID).update({
      adminUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bob.collection("crews").doc(CREW_ID).update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(bob.collection("crews").doc(CREW_ID).delete());

  // Creator Alice promotes Bob to co-admin
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).update({
      adminUids: [ALICE_UID, BOB_UID],
      updatedAt: pastDate(1000),
    })
  );

  // Co-admin Bob cannot modify adminUids, ban Alice, or delete the crew
  await assertFails(
    bob.collection("crews").doc(CREW_ID).update({
      adminUids: [BOB_UID],
      updatedAt: pastDate(900),
    })
  );
  await assertFails(
    bob.collection("crews").doc(CREW_ID).update({
      bannedUids: [ALICE_UID],
      updatedAt: pastDate(900),
    })
  );
  await assertFails(bob.collection("crews").doc(CREW_ID).delete());

  // Co-admin Bob can ban Eve (removes from memberUids, adds to bannedUids)
  await assertSucceeds(
    bob.collection("crews").doc(CREW_ID).update({
      memberUids: [ALICE_UID, BOB_UID],
      bannedUids: [EVE_UID],
      updatedAt: pastDate(800),
    })
  );

  // Banned Eve cannot rejoin with the invite code
  const bannedRejoin = eve.batch();
  bannedRejoin.set(eve.collection("crews").doc(CREW_ID).collection("joinClaims").doc(EVE_UID), {
    userId: EVE_UID,
    code: INVITE_CODE,
    createdAt: pastDate(700),
  });
  bannedRejoin.update(eve.collection("crews").doc(CREW_ID), {
    memberUids: [ALICE_UID, BOB_UID, EVE_UID],
    updatedAt: pastDate(700),
  });
  await assertFails(bannedRejoin.commit());

  // Co-admin Bob rotates invite code in a batch
  const NEW_CODE = "CREW-99ZZ11";
  const rotateBatch = bob.batch();
  rotateBatch.delete(bob.collection("crewInvites").doc(INVITE_CODE));
  rotateBatch.set(bob.collection("crewInvites").doc(NEW_CODE), {
    crewId: CREW_ID,
    crewName: "Weekend Crew",
    ownerId: ALICE_UID,
    createdAt: pastDate(600),
  });
  rotateBatch.update(bob.collection("crews").doc(CREW_ID), {
    inviteCode: NEW_CODE,
    updatedAt: pastDate(600),
  });
  await assertSucceeds(rotateBatch.commit());

  // Creator Alice unbans Eve and deletes the server
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).update({
      bannedUids: [],
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(alice.collection("crews").doc(CREW_ID).delete());
});

test("Username registry enforces exact lookup, uniqueness, owner-only delete, and rejects list/overwrite", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  // Alice claims a valid username
  await assertSucceeds(
    alice.collection("usernames").doc("hotsauzzz").set({
      uid: ALICE_UID,
      createdAt: now,
    })
  );

  // Invalid format rejected
  await assertFails(
    alice.collection("usernames").doc("Bad Name!").set({
      uid: ALICE_UID,
      createdAt: now,
    })
  );

  // Exact lookup succeeds; list is forbidden
  await assertSucceeds(bob.collection("usernames").doc("hotsauzzz").get());
  await assertFails(bob.collection("usernames").get());

  // Bob cannot overwrite or delete Alice's username
  await assertFails(
    bob.collection("usernames").doc("hotsauzzz").set({
      uid: BOB_UID,
      createdAt: now,
    })
  );
  await assertFails(bob.collection("usernames").doc("hotsauzzz").delete());

  // Alice can release her own username
  await assertSucceeds(alice.collection("usernames").doc("hotsauzzz").delete());
});

test("Username rename enforces 30-day cooldown on user profile", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const recentMs = Date.now() - 10 * 24 * 60 * 60 * 1000; // 10 days ago
  const oldMs = Date.now() - 31 * 24 * 60 * 60 * 1000;    // 31 days ago
  const now = pastDate(5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_one",
      usernameChangedAtMs: recentMs,
      displayName: "Alice",
      emoji: "😎",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Changing username after only 10 days fails
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      username: "alice_two",
      usernameChangedAtMs: Date.now(),
      updatedAt: pastDate(1000),
    })
  );

  // Non-username updates still succeed during cooldown
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      bio: "Updated bio while handle is locked",
      updatedAt: pastDate(1000),
    })
  );

  // After 30+ days, rename succeeds (seed older timestamp)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({
      usernameChangedAtMs: oldMs,
    });
  });
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      username: "alice_two",
      usernameChangedAtMs: Date.now() - 2000,
      updatedAt: pastDate(500),
    })
  );
});

test("Public profiles enforce crew-only visibility, no email leak, and gender privacy toggle", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = pastDate(5000);

  // Cannot write gender onto publicProfiles while showGender is false
  await assertFails(
    alice.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_ok",
      displayName: "Alice",
      avatarChoice: "purple",
      showGender: false,
      gender: "FEMALE",
      visibleToUids: [BOB_UID],
      crewIds: [CREW_ID],
      joinedAt: now,
      updatedAt: now,
    })
  );

  // Cannot leak email onto publicProfiles
  await assertFails(
    alice.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_ok",
      displayName: "Alice",
      avatarChoice: "purple",
      showGender: false,
      email: "alice@example.com",
      visibleToUids: [BOB_UID],
      crewIds: [CREW_ID],
      joinedAt: now,
      updatedAt: now,
    })
  );

  // Valid private-gender public profile (gender omitted)
  await assertSucceeds(
    alice.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "alice_ok",
      displayName: "Alice",
      avatarChoice: "purple",
      showGender: false,
      visibleToUids: [BOB_UID],
      crewIds: [CREW_ID],
      joinedAt: now,
      updatedAt: now,
    })
  );

  // Crewmate Bob can read; outsider Eve cannot read or list
  await assertSucceeds(bob.collection("publicProfiles").doc(ALICE_UID).get());
  await assertFails(eve.collection("publicProfiles").doc(ALICE_UID).get());
  await assertFails(eve.collection("publicProfiles").get());

  // Turning showGender ON allows writing gender for crew peers only
  await assertSucceeds(
    alice.collection("publicProfiles").doc(ALICE_UID).update({
      showGender: true,
      gender: "FEMALE",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(bob.collection("publicProfiles").doc(ALICE_UID).get());
  await assertFails(eve.collection("publicProfiles").doc(ALICE_UID).get());
});

test("Reports are write-only and mutual block signals stay scoped", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    alice.collection("reports").doc("rep_1").set({
      reporterUid: ALICE_UID,
      targetUid: BOB_UID,
      reason: "Spam",
      crewId: CREW_ID,
      createdAt: now,
    })
  );
  await assertFails(alice.collection("reports").doc("rep_1").get());
  await assertFails(bob.collection("reports").doc("rep_1").get());

  // Alice signals she blocked Bob; Bob can read his own incoming block signal to hide mutually
  await assertSucceeds(
    alice.collection("userBlocks").doc(BOB_UID).collection("by").doc(ALICE_UID).set({
      blockerUid: ALICE_UID,
      createdAt: now,
    })
  );
  await assertSucceeds(bob.collection("userBlocks").doc(BOB_UID).collection("by").get());
  await assertFails(alice.collection("userBlocks").doc(BOB_UID).collection("by").get());
});

test("Crew media docs accept Firebase Storage download URLs and thumbUri across chat, memories, jokes, and capsules", async () => {
  await seedCrewWithAlice();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(5000);
  const fullUrl = "https://firebasestorage.googleapis.com/v0/b/gen-lang-client-0568653952.firebasestorage.app/o/crews%2Fcrew_weekend_1%2Fchat%2Fphoto_123456.jpg?alt=media&token=11111111-2222-3333-4444-555555555555";
  const thumbUrl = "https://firebasestorage.googleapis.com/v0/b/gen-lang-client-0568653952.firebasestorage.app/o/crews%2Fcrew_weekend_1%2Fchat%2Fphoto_123456_thumb.jpg?alt=media&token=66666666-7777-8888-9999-aaaaaaaaaaaa";

  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("memories").doc("mem_media").set({
      userId: ALICE_UID,
      title: "Beach Sunset",
      story: "Golden hour",
      photoUri: fullUrl,
      thumbUri: thumbUrl,
      locationLabel: "Pier",
      tag: "#CoreMemory",
      addedBy: "Alice",
      mapX: 0.4,
      mapY: 0.6,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("jokes").doc("joke_media").set({
      userId: ALICE_UID,
      title: "Dancing Cat GIF",
      backstory: `[MEME_GIF:${fullUrl}|classic]`,
      thumbUri: thumbUrl,
      startedBy: "Alice",
      useCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("messages").doc("msg_media").set({
      userId: ALICE_UID,
      senderName: "Alice",
      senderEmoji: "😎",
      content: `Photo|${fullUrl}`,
      thumbUri: thumbUrl,
      kind: "TEXT",
      refLabel: "MEDIA:IMG",
      reactions: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("capsules").doc("cap_media").set({
      userId: ALICE_UID,
      title: "Graduation",
      message: "Open in 2027",
      photoUri: fullUrl,
      thumbUri: thumbUrl,
      createdBy: "Alice",
      opened: false,
      unlockAtMs: Date.now() + 86400000,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("User profile theme preferences accept sunny/midnight and ripple/fade, and reject system", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      emoji: "😎",
      theme: "sunny",
      themeTransition: "ripple",
      themePicked: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      theme: "midnight",
      themeTransition: "fade",
      themePicked: true,
      updatedAt: pastDate(1000),
    })
  );

  // 'system' is intentionally disallowed
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      theme: "system",
      updatedAt: pastDate(500),
    })
  );

  // Another user cannot change Alice's theme
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      theme: "sunny",
      updatedAt: pastDate(500),
    })
  );
});

test("Chat messages allow valid reply metadata and reject oversized or non-member replies", async () => {
  await seedCrewWithAlice();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = pastDate(5000);

  // Parent message
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("messages").doc("msg_parent").set({
      userId: ALICE_UID,
      senderName: "Alice",
      senderEmoji: "😎",
      content: "Anyone free tonight?",
      kind: "TEXT",
      refLabel: "",
      reactions: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid reply message matching CrewPinRepository.postChatMessage
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("messages").doc("msg_reply").set({
      userId: ALICE_UID,
      senderName: "Alice",
      senderEmoji: "😎",
      content: "I am down!",
      kind: "TEXT",
      refLabel: "",
      reactions: [],
      replyToId: "msg_parent",
      replyToSender: "Alice",
      replyToPreview: "Anyone free tonight?",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reaction and author edit still succeed on a reply message
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("messages").doc("msg_reply").update({
      reactions: ["❤️"],
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("messages").doc("msg_reply").update({
      content: "I am down at 8!",
      updatedAt: pastDate(500),
    })
  );

  // Oversized replyToPreview (> 140 chars) is rejected
  await assertFails(
    alice.collection("crews").doc(CREW_ID).collection("messages").doc("msg_reply_too_long").set({
      userId: ALICE_UID,
      senderName: "Alice",
      senderEmoji: "😎",
      content: "Oops",
      kind: "TEXT",
      refLabel: "",
      reactions: [],
      replyToId: "msg_parent",
      replyToSender: "Alice",
      replyToPreview: "x".repeat(141),
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-member cannot post a reply in Alice's crew
  await assertFails(
    eve.collection("crews").doc(CREW_ID).collection("messages").doc("msg_reply_eve").set({
      userId: EVE_UID,
      senderName: "Eve",
      senderEmoji: "🕵️",
      content: "Let me in",
      kind: "TEXT",
      refLabel: "",
      reactions: [],
      replyToId: "msg_parent",
      replyToSender: "Alice",
      replyToPreview: "Anyone free tonight?",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Crew members can pin/unpin messages and manage own typing status only", async () => {
  await seedCrewWithAlice();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("crews").doc(CREW_ID).update({
      memberUids: [ALICE_UID, BOB_UID],
    });
  });
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = pastDate(3000);

  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("messages").doc("msg_pin_1").set({
      userId: ALICE_UID,
      senderName: "Alice",
      senderEmoji: "😎",
      content: "Meet at 7pm sharp!",
      kind: "TEXT",
      refLabel: "",
      reactions: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Another crew member (Bob) can pin the message
  await assertSucceeds(
    bob.collection("crews").doc(CREW_ID).collection("messages").doc("msg_pin_1").update({
      pinned: true,
      pinnedBy: "Bob",
      pinnedAtMs: Date.now(),
      updatedAt: pastDate(1000),
    })
  );

  // Non-member cannot pin
  await assertFails(
    eve.collection("crews").doc(CREW_ID).collection("messages").doc("msg_pin_1").update({
      pinned: false,
      updatedAt: pastDate(500),
    })
  );

  // Unpinning succeeds
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("messages").doc("msg_pin_1").update({
      pinned: false,
      updatedAt: pastDate(300),
    })
  );

  // Reject changing content and pinned in same update (separate update branches)
  await assertFails(
    bob.collection("crews").doc(CREW_ID).collection("messages").doc("msg_pin_1").update({
      content: "Tampered",
      pinned: true,
      updatedAt: pastDate(200),
    })
  );

  // Alice can write & update her own typing indicator
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("typing").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      isTyping: true,
      updatedAt: pastDate(500),
    })
  );

  // Bob can read Alice's typing status
  await assertSucceeds(
    bob.collection("crews").doc(CREW_ID).collection("typing").doc(ALICE_UID).get()
  );

  // Bob cannot spoof Alice's typing status
  await assertFails(
    bob.collection("crews").doc(CREW_ID).collection("typing").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      isTyping: false,
      updatedAt: pastDate(100),
    })
  );

  // Non-member Eve cannot read or write typing indicators
  await assertFails(
    eve.collection("crews").doc(CREW_ID).collection("typing").doc(ALICE_UID).get()
  );
  await assertFails(
    eve.collection("crews").doc(CREW_ID).collection("typing").doc(EVE_UID).set({
      userId: EVE_UID,
      displayName: "Eve",
      isTyping: true,
      updatedAt: pastDate(100),
    })
  );

  // Alice can delete her own typing doc
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("typing").doc(ALICE_UID).delete()
  );
});

test("Crew Arcade enforces per-user score/vote ownership and allows shared Most Likely round updates", async () => {
  await seedCrewWithAlice();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("crews").doc(CREW_ID).update({
      memberUids: [ALICE_UID, BOB_UID],
    });
  });
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();
  const now = pastDate(3000);

  // Alice records her own Reflex + Match score
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("arcadeScores").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      bestReflexMs: 215,
      bestMatchMoves: 8,
      bestMatchSeconds: 24,
      updatedAt: now,
    })
  );

  // Bob can read Alice's score, but cannot overwrite Alice's score doc
  await assertSucceeds(
    bob.collection("crews").doc(CREW_ID).collection("arcadeScores").get()
  );
  await assertFails(
    bob.collection("crews").doc(CREW_ID).collection("arcadeScores").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      bestReflexMs: 999,
      bestMatchMoves: 0,
      bestMatchSeconds: 0,
      updatedAt: pastDate(1000),
    })
  );

  // Crew member Bob can update shared Most Likely round; non-member Eve cannot
  await assertSucceeds(
    bob.collection("crews").doc(CREW_ID).collection("arcadeRounds").doc("mostLikely").set({
      roundId: 1,
      promptIndex: 3,
      deckSeed: 12345,
      revealed: false,
      updatedBy: BOB_UID,
      updatedAt: now,
    })
  );
  await assertFails(
    bob.collection("crews").doc(CREW_ID).collection("arcadeRounds").doc("otherRound").set({
      roundId: 1,
      promptIndex: 3,
      deckSeed: 12345,
      revealed: false,
      updatedBy: BOB_UID,
      updatedAt: now,
    })
  );
  await assertFails(
    eve.collection("crews").doc(CREW_ID).collection("arcadeRounds").doc("mostLikely").set({
      roundId: 2,
      promptIndex: 4,
      deckSeed: 12345,
      revealed: true,
      updatedBy: EVE_UID,
      updatedAt: now,
    })
  );

  // Alice casts her own Most Likely vote; Bob cannot spoof Alice's vote; outsider Eve cannot vote
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("arcadeVotes").doc(ALICE_UID).set({
      userId: ALICE_UID,
      roundId: 1,
      targetName: "Bob",
      updatedAt: now,
    })
  );
  await assertFails(
    bob.collection("crews").doc(CREW_ID).collection("arcadeVotes").doc(ALICE_UID).set({
      userId: ALICE_UID,
      roundId: 1,
      targetName: "Alice",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    eve.collection("crews").doc(CREW_ID).collection("arcadeVotes").doc(EVE_UID).set({
      userId: EVE_UID,
      roundId: 1,
      targetName: "Alice",
      updatedAt: now,
    })
  );

  // Arcade round accepts optional promptId + promptText snapshot
  await assertSucceeds(
    alice.collection("crews").doc(CREW_ID).collection("arcadeRounds").doc("mostLikely").set({
      roundId: 2,
      promptIndex: 0,
      deckSeed: 555,
      revealed: false,
      promptId: "q1",
      promptText: "forget their umbrella on a sunny day",
      updatedBy: ALICE_UID,
      updatedAt: now,
    })
  );

  // Crew members can add, edit, read, and delete Most Likely questions
  const qRef = alice.collection("crews").doc(CREW_ID).collection("mostLikelyQuestions").doc("q1");
  await assertSucceeds(
    qRef.set({
      text: "leave their coffee half full",
      createdBy: ALICE_UID,
      updatedBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bob.collection("crews").doc(CREW_ID).collection("mostLikelyQuestions").get()
  );
  await assertSucceeds(
    bob.collection("crews").doc(CREW_ID).collection("mostLikelyQuestions").doc("q1").update({
      text: "order fries for the whole table",
      updatedBy: BOB_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bob.collection("crews").doc(CREW_ID).collection("mostLikelyQuestions").doc("q_empty").set({
      text: "",
      createdBy: BOB_UID,
      updatedBy: BOB_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    eve.collection("crews").doc(CREW_ID).collection("mostLikelyQuestions").get()
  );
  await assertFails(
    eve.collection("crews").doc(CREW_ID).collection("mostLikelyQuestions").doc("q_eve").set({
      text: "sneak in",
      createdBy: EVE_UID,
      updatedBy: EVE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bob.collection("crews").doc(CREW_ID).collection("mostLikelyQuestions").doc("q1").delete()
  );

  // Crew members can add, edit, read, and delete Pick for us wheel choices
  const cRef = alice.collection("crews").doc(CREW_ID).collection("pickWheelChoices").doc("c1");
  await assertSucceeds(
    cRef.set({
      tab: "eat",
      label: "Ramen",
      emoji: "🍜",
      createdBy: ALICE_UID,
      updatedBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bob.collection("crews").doc(CREW_ID).collection("pickWheelChoices").doc("c2").set({
      tab: "do",
      label: "Bowling",
      emoji: "",
      createdBy: BOB_UID,
      updatedBy: BOB_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bob.collection("crews").doc(CREW_ID).collection("pickWheelChoices").doc("c1").update({
      label: "Hot Ramen",
      emoji: "🔥",
      updatedBy: BOB_UID,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bob.collection("crews").doc(CREW_ID).collection("pickWheelChoices").doc("c_bad").set({
      tab: "sleep",
      label: "Nap",
      emoji: "",
      createdBy: BOB_UID,
      updatedBy: BOB_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    eve.collection("crews").doc(CREW_ID).collection("pickWheelChoices").get()
  );
  await assertFails(
    eve.collection("crews").doc(CREW_ID).collection("pickWheelChoices").doc("c1").delete()
  );
  await assertSucceeds(
    bob.collection("crews").doc(CREW_ID).collection("pickWheelChoices").doc("c1").delete()
  );
  await assertFails(
    testEnv.unauthenticatedContext().firestore()
      .collection("crews").doc(CREW_ID).collection("pickWheelChoices").get()
  );
});
