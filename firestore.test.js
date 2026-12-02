const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_001";
const OWNER_EMAIL = "tiknegm@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const PUBLISHER_UID = "pub_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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

test("User profile: prevents self-escalation to owner/admin and isolates PII", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@gmail.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@gmail.com",
    email_verified: true,
  }).firestore();

  const ts = pastDate();

  // Valid create with role='user'
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@gmail.com",
      role: "user",
      status: "active",
      businessVerified: false,
      favoriteAppIds: [],
      notificationsEnabled: true,
      notifyNewApps: true,
      notifyUpdates: true,
      notifyPromos: true,
      language: "ar",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Self-escalation to owner on create MUST fail
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob",
      email: "bob@gmail.com",
      role: "owner",
      status: "active",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Self-escalation on update MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot read Alice's PII
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Valid self update of allowed preference fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "en",
      favoriteAppIds: ["app_1"],
      updatedAt: pastDate(500),
    })
  );
});

test("Email spoofing test: unverified owner email is rejected from staff/admin access", async () => {
  const spoofedOwnerDb = testEnv.authenticatedContext("spoof_uid", {
    email: OWNER_EMAIL,
    email_verified: false,
  }).firestore();

  await assertFails(
    spoofedOwnerDb.collection("staff").doc("spoof_uid").set({
      uid: "spoof_uid",
      displayName: "Spoof",
      role: "owner",
      grantedBy: "spoof_uid",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Verified owner: can manage staff, categories, apps, and notifications", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = pastDate(5000);

  // Create category
  await assertSucceeds(
    ownerDb.collection("categories").doc("tools").set({
      nameAr: "أدوات",
      nameEn: "Tools",
      iconKey: "build",
      sortOrder: 1,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Publish app
  await assertSucceeds(
    ownerDb.collection("apps").doc("najm_pulse").set({
      packageName: "com.najm.pulse",
      titleAr: "نبض نجم",
      titleEn: "Najm Pulse",
      shortDescription: "System monitor & benchmark suite",
      fullDescription: "Full luxury description for Najm Pulse.",
      categoryId: "tools",
      developerName: "Najm Labs",
      publisherUid: OWNER_UID,
      latestVersionCode: 10,
      latestVersionName: "1.0.0",
      fileSizeBytes: 12000000,
      sha256: "abc123",
      signingCertificate: "CERT:123",
      minSdk: 24,
      pricingType: "free",
      sectionTag: "featured",
      pinnedHome: true,
      featuredApp: true,
      securityStatus: "verified_signature",
      downloadCount: 0,
      averageRating: 0,
      reviewCount: 0,
      status: "published",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Grant publisher role to PUBLISHER_UID
  await assertSucceeds(
    ownerDb.collection("staff").doc(PUBLISHER_UID).set({
      uid: PUBLISHER_UID,
      email: "pub@gmail.com",
      displayName: "Verified Partner",
      role: "publisher",
      grantedBy: OWNER_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Publisher can create their own app
  const pubDb = testEnv.authenticatedContext(PUBLISHER_UID, {
    email: "pub@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    pubDb.collection("apps").doc("partner_app").set({
      packageName: "com.partner.app",
      titleAr: "تطبيق شريك",
      titleEn: "Partner App",
      shortDescription: "Verified partner release",
      fullDescription: "Full description",
      categoryId: "tools",
      developerName: "Partner Studio",
      publisherUid: PUBLISHER_UID,
      latestVersionCode: 1,
      latestVersionName: "1.0",
      fileSizeBytes: 4000000,
      minSdk: 24,
      pricingType: "free",
      sectionTag: "new",
      pinnedHome: false,
      featuredApp: false,
      securityStatus: "verified_signature",
      downloadCount: 0,
      averageRating: 0,
      reviewCount: 0,
      status: "published",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Public browsing & query alignment: published apps list succeeds, unfiltered apps list fails for normal users", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(5000);
    await db.collection("apps").doc("pub_app").set({
      packageName: "com.najm.one",
      titleAr: "نجم واحد",
      titleEn: "Najm One",
      shortDescription: "Short",
      fullDescription: "Full",
      categoryId: "tools",
      developerName: "Najm",
      publisherUid: OWNER_UID,
      latestVersionCode: 1,
      latestVersionName: "1.0",
      fileSizeBytes: 1024,
      minSdk: 24,
      pricingType: "free",
      sectionTag: "featured",
      securityStatus: "verified_signature",
      downloadCount: 0,
      averageRating: 0,
      reviewCount: 0,
      status: "published",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertSucceeds(
    unauthDb.collection("apps").where("status", "==", "published").get()
  );
  await assertFails(unauthDb.collection("apps").get());
});

test("Commercial account request & owner notification flow", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@gmail.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@gmail.com",
    email_verified: true,
  }).firestore();
  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: OWNER_EMAIL,
    email_verified: true,
  }).firestore();

  const ts = pastDate(3000);

  // Alice submits commercial request with mandatory phone & confirmed email
  await assertSucceeds(
    aliceDb.collection("commercialRequests").doc("req_alice").set({
      uid: ALICE_UID,
      email: "alice@gmail.com",
      emailConfirmed: true,
      phoneNumber: "+201001234567",
      businessName: "Alice Apps Studio",
      contactName: "Alice",
      businessBio: "Developing productivity apps for Najm Store.",
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Alice cannot self-approve her commercial request
  await assertFails(
    aliceDb.collection("commercialRequests").doc("req_alice").update({
      status: "approved",
      updatedAt: pastDate(500),
    })
  );

  // Alice can notify owners about her commercial request, NOT broadcast to 'all'
  await assertSucceeds(
    aliceDb.collection("notifications").doc("notif_req_1").set({
      titleAr: "طلب حساب تجاري جديد",
      titleEn: "New Commercial Account Request",
      bodyAr: "تقدمت Alice بطلب توثيق حساب تجاري.",
      bodyEn: "Alice applied for a verified commercial account.",
      type: "commercial_request",
      targetAudience: "owners",
      senderUid: ALICE_UID,
      createdAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("notifications").doc("notif_spam").set({
      titleAr: "إعلان",
      titleEn: "Spam",
      bodyAr: "رسالة جماعية",
      bodyEn: "Broadcast",
      type: "promo",
      targetAudience: "all",
      senderUid: ALICE_UID,
      createdAt: ts,
    })
  );

  // Bob cannot read Alice's commercial request
  await assertFails(bobDb.collection("commercialRequests").doc("req_alice").get());

  // Owner can approve Alice's commercial request
  await assertSucceeds(
    ownerDb.collection("commercialRequests").doc("req_alice").update({
      status: "approved",
      reviewedBy: OWNER_UID,
      updatedAt: pastDate(500),
    })
  );
});

test("Reviews: enforces deterministic single review per user per app", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = pastDate(5000);
    await db.collection("apps").doc("app_1").set({
      packageName: "com.najm.app1",
      titleAr: "تطبيق",
      titleEn: "App 1",
      shortDescription: "Short",
      fullDescription: "Full",
      categoryId: "tools",
      developerName: "Najm",
      publisherUid: OWNER_UID,
      latestVersionCode: 1,
      latestVersionName: "1.0",
      fileSizeBytes: 1024,
      minSdk: 24,
      pricingType: "free",
      sectionTag: "featured",
      securityStatus: "verified_signature",
      downloadCount: 0,
      averageRating: 0,
      reviewCount: 0,
      status: "published",
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(2000);

  await assertSucceeds(
    aliceDb.collection("reviews").doc(`app_1_${ALICE_UID}`).set({
      appId: "app_1",
      uid: ALICE_UID,
      authorName: "Alice",
      rating: 5,
      comment: "Amazing store app!",
      moderationStatus: "approved",
      reportCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Duplicate fake review with custom ID must fail
  await assertFails(
    aliceDb.collection("reviews").doc("fake_duplicate_id").set({
      appId: "app_1",
      uid: ALICE_UID,
      authorName: "Alice",
      rating: 5,
      comment: "Spam 5 stars",
      moderationStatus: "approved",
      reportCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
