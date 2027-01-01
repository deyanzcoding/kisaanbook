const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_kisaan_123";
const BOB_UID = "bob_kisaan_456";
const ADMIN_UID = "admin_mod_999";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

function validUserPayload(uid, overrides = {}) {
  const now = pastDate(3000);
  return {
    uid,
    name: "Rashid Ali",
    email: `${uid}@gmail.com`,
    role: "Farmer",
    province: "Khyber Pakhtunkhwa",
    district: "Mardan",
    village: "Takht Bhai",
    mainCrops: ["Wheat", "Maize"],
    experienceYears: 5,
    bio: "Grower in Mardan district.",
    profileImageUrl: "https://lh3.googleusercontent.com/a/avatar",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPostPayload(postId, authorUid, overrides = {}) {
  const now = pastDate(3000);
  return {
    postId,
    authorUid,
    authorName: "Rashid Ali",
    authorRole: "Farmer",
    authorDistrict: "Mardan",
    authorAvatarUrl: "",
    text: "Wheat crop looks healthy after urea top dressing.",
    category: "Farmer problems",
    mediaType: "TEXT",
    district: "Mardan",
    imageUrl: "",
    voiceUrl: "",
    voiceDurationSeconds: 0,
    likeCount: 0,
    commentCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validCommentPayload(commentId, postId, authorUid, overrides = {}) {
  const now = pastDate(2000);
  return {
    commentId,
    postId,
    authorUid,
    authorName: "Bob Khan",
    authorRole: "Agricultural Expert",
    authorDistrict: "Multan",
    text: "Apply balanced potash during booting stage.",
    likeCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validProductPayload(productId, sellerUid, overrides = {}) {
  const now = pastDate(3000);
  return {
    productId,
    sellerUid,
    sellerName: "Kisaan Agro Center",
    sellerDistrict: "Mardan",
    sellerBio: "Authorized fertilizer and machinery partner.",
    title: "MF 385 Tractor + Seed Drill Service",
    category: "Machinery Service",
    price: 2500,
    unit: "Hour",
    description: "Available daily in Mardan and Takht Bhai.",
    imageUrl: "",
    availableQuantity: "Available Daily",
    isServicePerHour: true,
    serviceMachineType: "Seed Machine / Drill",
    makeModelYear: "MF 385",
    horsepower: "85 HP",
    condition: "Service Ready",
    status: "active",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validProductContactPayload(productId, sellerUid, overrides = {}) {
  return {
    productId,
    sellerUid,
    sellerPhone: "03001234567",
    updatedAt: pastDate(2000),
    ...overrides,
  };
}

function validQuestionPayload(questionId, authorUid, overrides = {}) {
  const now = pastDate(3000);
  return {
    questionId,
    authorUid,
    authorName: "Rashid Ali",
    authorRole: "Farmer",
    authorDistrict: "Mardan",
    title: "Yellow rust spots on wheat leaves",
    description: "Seeing orange-yellow stripes on lower wheat leaves this week.",
    cropCategory: "Wheat",
    district: "Mardan",
    answerCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validAnswerPayload(answerId, questionId, authorUid, overrides = {}) {
  const now = pastDate(2000);
  return {
    answerId,
    questionId,
    authorUid,
    authorName: "Dr. Tariq",
    authorRole: "Agricultural Expert",
    district: "Peshawar",
    text: "Use Propiconazole or Azoxystrobin + Tebuconazole spray promptly.",
    upvotes: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validNotificationPayload(notificationId, recipientUid, actorUid, overrides = {}) {
  const now = pastDate(2000);
  return {
    notificationId,
    recipientUid,
    actorUid,
    actorName: "Bob Khan",
    type: "COMMENT",
    category: "COMMUNITY",
    title: "نیا تبصرہ",
    titleEn: "New Comment on Your Post",
    titlePs: "ستاسو په پوسټ نوی نظر",
    message: "Bob Khan commented on your wheat update.",
    messageEn: "Bob Khan commented on your wheat update.",
    messagePs: "Bob Khan ستاسو په پوسټ نظر ورکړ.",
    targetId: "post_1",
    isRead: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validReportPayload(reportId, reporterUid, overrides = {}) {
  const now = pastDate(2000);
  return {
    reportId,
    reporterUid,
    targetType: "post",
    targetId: "post_1",
    reason: "Spam or misleading listing",
    details: "Repeated off-topic promotional text.",
    status: "open",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

async function seedAdmin(uid = ADMIN_UID) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(uid).set({
      grantedAt: pastDate(10000),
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

// ================= ADMINS & USERS =================

test("Admins collection: completely unreadable and unwritable from clients", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ grantedAt: pastDate() }));
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("admins").get());
});

test("Users: unauthenticated denied; owner CRUD works; list denied; Admin/isVerified escalation blocked", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, { role: "Admin" }))
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, { isVerified: true }))
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Cross-user isolation
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ name: "Hijacked", updatedAt: pastDate(500) })
  );

  // Immutable email, createdAt, isVerified
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      email: "hijack@gmail.com",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "Dealer",
      district: "Swat",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("SavedPosts: private per-user bookmarks only readable/writable by owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedPosts").doc("post_1").set({
      postId: "post_1",
      savedAt: pastDate(1000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("savedPosts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savedPosts").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("savedPosts").doc("post_2").set({
      postId: "post_2",
      savedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedPosts").doc("post_1").delete()
  );
});

// ================= POSTS, COMMENTS & LIKES =================

test("Posts, Comments & Likes: guest read allowed; auth write & atomic like/comment counters enforced", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Guest cannot create post
  await assertFails(unauthDb.collection("posts").doc("post_1").set(validPostPayload("post_1", ALICE_UID)));

  // Alice creates valid post (must start with 0 likes & 0 comments)
  await assertFails(
    aliceDb.collection("posts").doc("post_bad").set(validPostPayload("post_bad", ALICE_UID, { likeCount: 10 }))
  );
  await assertSucceeds(aliceDb.collection("posts").doc("post_1").set(validPostPayload("post_1", ALICE_UID)));

  // Guest can browse & query by category + createdAt
  await assertSucceeds(unauthDb.collection("posts").orderBy("createdAt", "desc").get());
  await assertSucceeds(
    unauthDb.collection("posts").where("category", "==", "Farmer problems").orderBy("createdAt", "desc").get()
  );

  // Non-author Bob cannot edit Alice's text
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      text: "Tampered by Bob",
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot increment likeCount alone without creating his likes/{uid} doc
  await assertFails(bobDb.collection("posts").doc("post_1").update({ likeCount: 1 }));

  // Bob can atomically like via batch (likes/{bob} + likeCount + 1)
  const likeBatch = bobDb.batch();
  likeBatch.set(bobDb.collection("posts").doc("post_1").collection("likes").doc(BOB_UID), {
    uid: BOB_UID,
    createdAt: pastDate(500),
  });
  likeBatch.update(bobDb.collection("posts").doc("post_1"), { likeCount: 1 });
  await assertSucceeds(likeBatch.commit());

  // Bob adds a comment and increments commentCount
  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set(
      validCommentPayload("c_1", "post_1", BOB_UID)
    )
  );
  await assertSucceeds(bobDb.collection("posts").doc("post_1").update({ commentCount: 1 }));

  // Bob cannot delete Alice's post, but Alice or Admin can
  await assertFails(bobDb.collection("posts").doc("post_1").delete());
  await seedAdmin();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  await assertSucceeds(adminDb.collection("posts").doc("post_1").delete());
});

// ================= PRODUCTS & AUTH-ONLY SELLER PHONE =================

test("Products: guest can browse catalog; seller phone strictly restricted to authenticated users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Guest cannot create listing
  await assertFails(unauthDb.collection("products").doc("prod_1").set(validProductPayload("prod_1", ALICE_UID)));

  // Seller cannot self-verify
  await assertFails(
    aliceDb.collection("products").doc("prod_bad").set(
      validProductPayload("prod_bad", ALICE_UID, { isVerifiedSeller: true })
    )
  );

  // Batch create listing + private contact/details doc
  const createBatch = aliceDb.batch();
  createBatch.set(aliceDb.collection("products").doc("prod_1"), validProductPayload("prod_1", ALICE_UID));
  createBatch.set(
    aliceDb.collection("products").doc("prod_1").collection("contact").doc("details"),
    validProductContactPayload("prod_1", ALICE_UID)
  );
  await assertSucceeds(createBatch.commit());

  // Guest CAN read public listing & query hourly machinery services
  await assertSucceeds(unauthDb.collection("products").doc("prod_1").get());
  await assertSucceeds(
    unauthDb
      .collection("products")
      .where("status", "==", "active")
      .where("isServicePerHour", "==", true)
      .orderBy("createdAt", "desc")
      .get()
  );

  // Guest CANNOT read sellerPhone!
  await assertFails(
    unauthDb.collection("products").doc("prod_1").collection("contact").doc("details").get()
  );

  // Authenticated user CAN read sellerPhone, CANNOT overwrite seller's contact doc
  await assertSucceeds(
    bobDb.collection("products").doc("prod_1").collection("contact").doc("details").get()
  );
  await assertFails(
    bobDb.collection("products").doc("prod_1").collection("contact").doc("details").update({
      sellerPhone: "03999999999",
      updatedAt: pastDate(500),
    })
  );

  // Seller can update own phone & product price
  await assertSucceeds(
    aliceDb.collection("products").doc("prod_1").collection("contact").doc("details").update({
      sellerPhone: "03009876543",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("products").doc("prod_1").update({
      price: 2700,
      updatedAt: pastDate(500),
    })
  );
});

// ================= QUESTIONS & ANSWERS =================

test("Questions & Answers: public read; author owns acceptedAnswerId verification", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("questions").doc("q_1").set(validQuestionPayload("q_1", ALICE_UID))
  );
  await assertSucceeds(unauthDb.collection("questions").get());

  // Accepting non-existent answer fails
  await assertFails(
    aliceDb.collection("questions").doc("q_1").update({
      acceptedAnswerId: "non_existent_ans",
      updatedAt: pastDate(500),
    })
  );

  // Bob posts an answer
  await assertSucceeds(
    bobDb.collection("questions").doc("q_1").collection("answers").doc("ans_1").set(
      validAnswerPayload("ans_1", "q_1", BOB_UID)
    )
  );
  await assertSucceeds(bobDb.collection("questions").doc("q_1").update({ answerCount: 1 }));

  // Bob cannot accept an answer on Alice's question; Alice can accept ans_1
  await assertFails(
    bobDb.collection("questions").doc("q_1").update({
      acceptedAnswerId: "ans_1",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("questions").doc("q_1").update({
      acceptedAnswerId: "ans_1",
      updatedAt: pastDate(500),
    })
  );
});

// ================= NOTIFICATIONS =================

test("Notifications: strictly scoped to recipientUid; unfiltered list queries rejected", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    bobDb.collection("notifications").doc("n_1").set(
      validNotificationPayload("n_1", ALICE_UID, BOB_UID)
    )
  );

  // Unauthenticated & non-recipient rejected
  await assertFails(unauthDb.collection("notifications").doc("n_1").get());
  await assertFails(bobDb.collection("notifications").doc("n_1").get());
  await assertFails(aliceDb.collection("notifications").get()); // unfiltered list fails

  // Scoped query succeeds for recipient Alice
  await assertSucceeds(
    aliceDb.collection("notifications").where("recipientUid", "==", ALICE_UID).orderBy("createdAt", "desc").get()
  );

  // Recipient can mark read or delete, cannot rewrite message
  await assertFails(
    aliceDb.collection("notifications").doc("n_1").update({
      message: "Rewritten",
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("notifications").doc("n_1").update({
      isRead: true,
      updatedAt: pastDate(500),
    })
  );
  await assertSucceeds(aliceDb.collection("notifications").doc("n_1").delete());
});

// ================= MODERATION REPORTS =================

test("Reports: users can create open reports only; only admins can read or update status", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();

  // Guest denied
  await assertFails(unauthDb.collection("reports").doc("rep_1").set(validReportPayload("rep_1", ALICE_UID)));

  // User cannot create pre-reviewed report
  await assertFails(
    aliceDb.collection("reports").doc("rep_bad").set(validReportPayload("rep_bad", ALICE_UID, { status: "reviewed" }))
  );

  // User creates open report
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set(validReportPayload("rep_1", ALICE_UID))
  );

  // Non-admin user cannot read, list, update, or delete reports
  await assertFails(aliceDb.collection("reports").doc("rep_1").get());
  await assertFails(aliceDb.collection("reports").get());
  await assertFails(
    aliceDb.collection("reports").doc("rep_1").update({ status: "dismissed", updatedAt: pastDate(500) })
  );

  // Admin CAN read, list, and resolve reports
  await seedAdmin(ADMIN_UID);
  await assertSucceeds(adminDb.collection("reports").doc("rep_1").get());
  await assertSucceeds(adminDb.collection("reports").where("status", "==", "open").orderBy("createdAt", "desc").get());
  await assertSucceeds(
    adminDb.collection("reports").doc("rep_1").update({
      status: "reviewed",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(adminDb.collection("reports").doc("rep_1").delete());
});

// ================= GLOBAL DEFAULT DENY =================

test("Unknown collections: rejected under global default-deny", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("categories").get());
  await assertFails(aliceDb.collection("secret_tokens").doc("t1").set({ token: "123" }));
});
