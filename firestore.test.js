import { readFileSync } from "node:fs";
import test from "node:test";
import assert from "node:assert/strict";
import {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} from "@firebase/rules-unit-testing";
import { doc, getDoc, setDoc, updateDoc, deleteDoc, collection, getDocs, Timestamp } from "firebase/firestore";

const DB_ID = "ai-studio-android-glassedg-76762e06-ca30-4cd6-9405-8ab49616299a";
const RULES = readFileSync("firestore.rules", "utf8");

let testEnv;

test.before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: "gen-lang-client-0518865217",
    firestore: {
      databaseId: DB_ID,
      rules: RULES,
    },
  });
});

test.after(async () => {
  if (testEnv) await testEnv.cleanup();
});

test.beforeEach(async () => {
  await testEnv.clearFirestore();
});

test("unauthenticated user cannot read or write any data", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore(DB_ID);
  await assertFails(getDoc(doc(unauth, "users/alice")));
  await assertFails(getDocs(collection(unauth, "users/alice/trades")));
  await assertFails(
    setDoc(doc(unauth, "users/alice/trades/t1"), {
      symbol: "NAS100",
      date: "2026-12-25",
      direction: "LONG",
      pnl: 40,
      createdAt: Timestamp.now(),
      updatedAt: Timestamp.now(),
    })
  );
});

test("owner can create, read, update, delete own profile and trades", async () => {
  const alice = testEnv.authenticatedContext("alice").firestore(DB_ID);
  const now = Timestamp.now();

  await assertSucceeds(
    setDoc(doc(alice, "users/alice"), {
      uid: "alice",
      email: "alice@example.com",
      displayName: "Alice Trader",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(getDoc(doc(alice, "users/alice")));
  await assertSucceeds(
    updateDoc(doc(alice, "users/alice"), {
      displayName: "Alice Pro",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    setDoc(doc(alice, "users/alice/trades/trade-1"), {
      symbol: "NAS100",
      date: "2026-12-25",
      direction: "LONG",
      pnl: 40.5,
      isDraft: false,
      notesMarkdown: "## Great setup",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(getDocs(collection(alice, "users/alice/trades")));
  await assertSucceeds(deleteDoc(doc(alice, "users/alice/trades/trade-1")));
});

test("cross-user access is strictly denied", async () => {
  const alice = testEnv.authenticatedContext("alice").firestore(DB_ID);
  const bob = testEnv.authenticatedContext("bob").firestore(DB_ID);
  const now = Timestamp.now();

  await assertSucceeds(
    setDoc(doc(alice, "users/alice/trades/trade-1"), {
      symbol: "NAS100",
      date: "2026-12-25",
      direction: "SHORT",
      pnl: -20,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(getDoc(doc(bob, "users/alice/trades/trade-1")));
  await assertFails(getDocs(collection(bob, "users/alice/trades")));
  await assertFails(deleteDoc(doc(bob, "users/alice/trades/trade-1")));
  await assertFails(
    setDoc(doc(bob, "users/alice/docs/rules"), {
      docKey: "rules",
      title: "Hacked",
      bodyMarkdown: "Nope",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("schema validation rejects invalid trade direction and mismatched docKey", async () => {
  const alice = testEnv.authenticatedContext("alice").firestore(DB_ID);
  const now = Timestamp.now();

  await assertFails(
    setDoc(doc(alice, "users/alice/trades/bad"), {
      symbol: "NAS100",
      date: "2026-12-25",
      direction: "SIDEWAYS",
      pnl: 10,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    setDoc(doc(alice, "users/alice/docs/rules"), {
      docKey: "setups",
      title: "Wrong key",
      bodyMarkdown: "Body",
      createdAt: now,
      updatedAt: now,
    })
  );
});
