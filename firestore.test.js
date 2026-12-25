const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_foxgen";
const ADMIN_EMAIL = "sjssn890@gmail.com";
const ALICE_UID = "alice_store";
const BOB_UID = "bob_store";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

function makeUserPayload(uid, email, role = "owner") {
  const ts = nowPast(5000);
  return {
    userId: uid,
    email,
    displayName: "متجر الاختبار",
    role,
    subscriptionPlan: "none",
    subscriptionExpiresAtMs: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function makeStorePayload(uid) {
  const ts = nowPast(5000);
  return {
    userId: uid,
    storeName: "متجر فوكس للعطور",
    servicesAndPrices: "عطر ملكي 100مل: 35$\nعطر عنبر فاخر: 28$",
    paymentMethods: "كاش عند الاستلام، زين كاش، تحويل بنكي",
    workingHours: "يومياً من 10 صباحاً حتى 10 مساءً",
    deliveryMethod: "توصيل خلال 24 ساعة داخل المدينة",
    botRulesAndNotes: "رد باحترام ولا تخترع خصومات",
    dialect: "levantine",
    telegramBotUsername: "",
    telegramWebhookUrl: "",
    telegramConnected: false,
    telegramBotActive: false,
    telegramLastUpdateId: 0,
    totalRepliesCount: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function adminDb() {
  return testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("stores").doc(ALICE_UID).get());
  await assertFails(unauth.collection("activationCodes").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "a@test.com"))
  );
});

test("User account creation forbids self-assigned admin role and spoofed unverified admin email", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@store.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "alice@store.com", "owner"))
  );

  // Reject self-assigned admin role
  await assertFails(
    testEnv.authenticatedContext(BOB_UID, { email: "bob@store.com", email_verified: true })
      .firestore().collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "bob@store.com", "admin"))
  );

  // Reject spoofed admin email with email_verified = false
  const spoofed = testEnv.authenticatedContext("spoof_1", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofed.collection("users").get());
});

test("Bootstrapped verified admin can create codes, list users, list stores, and list codes", async () => {
  const adm = adminDb();
  const ts = nowPast(5000);
  await assertSucceeds(
    adm.collection("users").doc(ADMIN_UID).set(makeUserPayload(ADMIN_UID, ADMIN_EMAIL, "admin"))
  );
  await assertSucceeds(
    adm.collection("activationCodes").doc("FX-1M-TEST01").set({
      code: "FX-1M-TEST01",
      planId: "monthly_20",
      durationDays: 30,
      priceUsd: 20,
      status: "unused",
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(adm.collection("users").get());
  await assertSucceeds(adm.collection("stores").get());
  await assertSucceeds(adm.collection("activationCodes").get());
});

test("Store profile and owner-only Telegram secret isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const adm = adminDb();
  const ts = nowPast(2000);

  await assertSucceeds(alice.collection("stores").doc(ALICE_UID).set(makeStorePayload(ALICE_UID)));
  await assertSucceeds(
    alice.collection("stores").doc(ALICE_UID).update({
      storeName: "متجر فوكس برو",
      updatedAt: nowPast(1000),
    })
  );
  await assertSucceeds(
    alice.collection("stores").doc(ALICE_UID).collection("secrets").doc("telegram").set({
      userId: ALICE_UID,
      botToken: "123456:ABC-DEF-SECRET",
      updatedAt: ts,
    })
  );

  // Bob cannot read/write Alice's store or secret
  await assertFails(bob.collection("stores").doc(ALICE_UID).get());
  await assertFails(bob.collection("stores").doc(ALICE_UID).update({ storeName: "Hack", updatedAt: ts }));
  await assertFails(
    bob.collection("stores").doc(ALICE_UID).collection("secrets").doc("telegram").get()
  );

  // Even admin cannot read merchant's raw Telegram bot token
  await assertFails(
    adm.collection("stores").doc(ALICE_UID).collection("secrets").doc("telegram").get()
  );
});

test("Atomic activation code redemption succeeds and prevents forged subscription updates", async () => {
  const ts = nowPast(5000);
  const adm = adminDb();
  await assertSucceeds(
    adm.collection("activationCodes").doc("FX-3M-VIP777").set({
      code: "FX-3M-VIP777",
      planId: "quarterly_50",
      durationDays: 90,
      priceUsd: 50,
      status: "unused",
      createdByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const alice = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@store.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "alice@store.com", "owner"))
  );

  // Owner cannot list activation codes
  await assertFails(alice.collection("activationCodes").get());

  // Forged direct subscription update without redeeming code fails
  const fakeExpiry = Date.now() + 90 * 86400000;
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      subscriptionPlan: "quarterly_50",
      subscriptionExpiresAtMs: fakeExpiry,
      updatedAt: nowPast(500),
    })
  );

  // Valid atomic batch redeeming FX-3M-VIP777 succeeds
  const batch = alice.batch();
  const codeRef = alice.collection("activationCodes").doc("FX-3M-VIP777");
  const userRef = alice.collection("users").doc(ALICE_UID);
  const redeemTs = nowPast(500);
  const validExpiry = Date.now() + 90 * 86400000;
  batch.update(codeRef, {
    status: "used",
    redeemedByUid: ALICE_UID,
    redeemedByEmail: "alice@store.com",
    redeemedAt: redeemTs,
    updatedAt: redeemTs,
  });
  batch.update(userRef, {
    subscriptionPlan: "quarterly_50",
    subscriptionExpiresAtMs: validExpiry,
    activeCodeId: "FX-3M-VIP777",
    updatedAt: redeemTs,
  });
  await assertSucceeds(batch.commit());

  // Re-using the same code fails
  const bob = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@store.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    bob.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "bob@store.com", "owner"))
  );
  const replayBatch = bob.batch();
  replayBatch.update(bob.collection("activationCodes").doc("FX-3M-VIP777"), {
    status: "used",
    redeemedByUid: BOB_UID,
    redeemedByEmail: "bob@store.com",
    redeemedAt: nowPast(200),
    updatedAt: nowPast(200),
  });
  replayBatch.update(bob.collection("users").doc(BOB_UID), {
    subscriptionPlan: "quarterly_50",
    subscriptionExpiresAtMs: Date.now() + 90 * 86400000,
    activeCodeId: "FX-3M-VIP777",
    updatedAt: nowPast(200),
  });
  await assertFails(replayBatch.commit());
});

test("Test chat subcollection enforces owner isolation and immutable messages", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast(1000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("testChats").doc("msg_1").set({
      userId: ALICE_UID,
      sender: "customer",
      text: "كم سعر العطر الملكي؟",
      createdAt: ts,
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("testChats").get());
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("testChats").doc("msg_1").update({
      text: "تم التعديل",
    })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("testChats").get());
});

test("Knowledge items and conversations enforce owner isolation and schema rules", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = nowPast(1000);

  // Knowledge item CRUD
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("knowledge").doc("kb_1").set({
      userId: ALICE_UID,
      title: "سياسة الاستبدال",
      content: "الاستبدال متاح خلال 48 ساعة من استلام الطلب بشرط سلامة التغليف.",
      sourceType: "text",
      createdAt: ts,
    })
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).collection("knowledge").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("knowledge").get());

  // Conversation and message subcollection
  const convRef = alice.collection("users").doc(ALICE_UID).collection("conversations").doc("tg_12345");
  await assertSucceeds(
    convRef.set({
      userId: ALICE_UID,
      channel: "telegram",
      customerName: "أحمد",
      customerHandle: "@ahmad",
      telegramChatId: 12345,
      status: "handoff",
      handoffReason: "طلب موظف بشري",
      botPausedForChat: true,
      lastMessage: "بدي أحكي مع صاحب المتجر",
      lastMessageAtMs: Date.now() - 500,
      unreadCount: 1,
      pendingDraftText: "",
      pendingDraftAtMs: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    convRef.collection("messages").doc("m_1").set({
      userId: ALICE_UID,
      sender: "customer",
      text: "بدي أحكي مع صاحب المتجر",
      createdAtMs: Date.now() - 500,
      createdAt: ts,
    })
  );
  await assertSucceeds(convRef.update({ status: "open", botPausedForChat: false, updatedAt: nowPast(200) }));
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("conversations").get());
});

test("Shared Telegram Business bot token is admin-only and supports business link fields", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adm = adminDb();
  const ts = nowPast(1000);

  // Alice creates her store and generates a business link code
  await assertSucceeds(alice.collection("stores").doc(ALICE_UID).set(makeStorePayload(ALICE_UID)));
  await assertSucceeds(
    alice.collection("stores").doc(ALICE_UID).update({
      telegramLinkType: "business",
      businessLinkCode: "FXB-ABCD1234",
      updatedAt: nowPast(500),
    })
  );

  // Non-admin cannot read or write the shared bot secret
  await assertFails(alice.collection("platformConfig").doc("sharedTelegramSecret").get());
  await assertFails(
    alice.collection("platformConfig").doc("sharedTelegramSecret").set({
      botToken: "fake_token",
      updatedAt: ts,
    })
  );

  // Admin can save shared bot secret (never list)
  await assertSucceeds(
    adm.collection("platformConfig").doc("sharedTelegramSecret").set({
      botToken: "123456:SHARED-BOT-TOKEN-TEST",
      webhookUrl: "",
      lastUpdateId: 0,
      updatedAt: ts,
    })
  );
  await assertSucceeds(adm.collection("platformConfig").doc("sharedTelegramSecret").get());
  await assertFails(adm.collection("platformConfig").get());

  // Admin can attach Telegram Business link & connection ID to Alice's store
  await assertSucceeds(
    adm.collection("stores").doc(ALICE_UID).update({
      businessLinked: true,
      businessConnectionId: "bc_live_98765",
      businessTelegramUserId: 777001,
      businessTelegramUsername: "alice_shop",
      businessLinkedAtMs: Date.now() - 1000,
      telegramConnected: true,
      telegramBotActive: true,
      telegramLinkType: "business",
      updatedAt: nowPast(200),
    })
  );
});
