const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_trader_01";
const BOB_UID = "bob_trader_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validTradePayload(uid, overrides = {}) {
  const nowMinusSec = new Date(Date.now() - 2000);
  return {
    userId: uid,
    assetCategory: "GOLD",
    symbol: "XAU/USD",
    direction: "LONG",
    entryPrice: 2645.5,
    exitPrice: 2665.5,
    stopLoss: 2635.5,
    lotSize: 0.1,
    calculatedProfit: 200.0,
    riskRewardRatio: 2.0,
    outcome: "PROFIT",
    durationMinutes: 95,
    tradeDate: "2026-11-28",
    tradeMonth: "2026-11",
    notes: "London session breakout above resistance",
    createdAt: nowMinusSec,
    updatedAt: nowMinusSec,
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

test("Unauthenticated user cannot read or write trades", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("trades").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("trades")
      .doc("trade_1")
      .set(validTradePayload(ALICE_UID))
  );
});

test("Authenticated owner can create, list, get, update, and delete own trade", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const tradesRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("trades");

  // Empty subcollection list succeeds (matches Kotlin observeTrades())
  await assertSucceeds(tradesRef.get());

  // Valid Kotlin create payload (no `id` field)
  await assertSucceeds(
    tradesRef.doc("trade_gold_1").set(validTradePayload(ALICE_UID))
  );

  // Get and list
  await assertSucceeds(tradesRef.doc("trade_gold_1").get());
  await assertSucceeds(tradesRef.get());

  // Action 2 partial update: outcome & duration review
  await assertSucceeds(
    tradesRef.doc("trade_gold_1").update({
      outcome: "PROFIT",
      calculatedProfit: 210.0,
      durationMinutes: 110,
      notes: "Held until NY open",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Action 1 partial update: edit full trade details
  await assertSucceeds(
    tradesRef.doc("trade_gold_1").update({
      assetCategory: "CRYPTO",
      symbol: "BTC/USD",
      direction: "SHORT",
      entryPrice: 96000.0,
      exitPrice: 94500.0,
      stopLoss: 96750.0,
      lotSize: 0.2,
      calculatedProfit: 300.0,
      riskRewardRatio: 2.0,
      outcome: "PROFIT",
      durationMinutes: 240,
      tradeDate: "2026-11-27",
      tradeMonth: "2026-11",
      notes: "Rejection at daily supply zone",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete own trade
  await assertSucceeds(tradesRef.doc("trade_gold_1").delete());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's trades", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("trades")
      .doc("alice_trade_1")
      .set(validTradePayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceTradesAsBob = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("trades");

  await assertFails(aliceTradesAsBob.get());
  await assertFails(aliceTradesAsBob.doc("alice_trade_1").get());
  await assertFails(
    aliceTradesAsBob.doc("bob_injected").set(validTradePayload(BOB_UID))
  );
  await assertFails(
    aliceTradesAsBob.doc("alice_trade_1").update({
      notes: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceTradesAsBob.doc("alice_trade_1").delete());
});

test("Rejects ghost fields, @DocumentId 'id' field, immutable mutations, and invalid schemas", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const tradesRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("trades");

  // Reject ghost field (Shadow Update / Create test)
  await assertFails(
    tradesRef
      .doc("ghost_1")
      .set(validTradePayload(ALICE_UID, { commission: 5.0 }))
  );

  // Reject forbidden `id` key in body
  await assertFails(
    tradesRef.doc("with_id_1").set(validTradePayload(ALICE_UID, { id: "with_id_1" }))
  );

  // Reject invalid asset category
  await assertFails(
    tradesRef
      .doc("bad_cat")
      .set(validTradePayload(ALICE_UID, { assetCategory: "STOCKS" }))
  );

  // Reject future timestamp tampering
  await assertFails(
    tradesRef
      .doc("future_ts")
      .set(
        validTradePayload(ALICE_UID, {
          createdAt: new Date(Date.now() + 60000),
        })
      )
  );

  // Reject spoofed userId
  await assertFails(
    tradesRef.doc("spoof_uid").set(validTradePayload(BOB_UID))
  );

  // Create valid doc, then test immutable createdAt & userId mutation rejection
  await assertSucceeds(
    tradesRef.doc("immutable_1").set(validTradePayload(ALICE_UID))
  );
  await assertFails(
    tradesRef.doc("immutable_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    tradesRef.doc("immutable_1").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Value poisoning on allowlisted update key
  await assertFails(
    tradesRef.doc("immutable_1").update({
      outcome: "INVALID_OUTCOME",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
