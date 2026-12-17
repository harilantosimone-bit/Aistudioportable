const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_vibe_123";
const BOB_UID = "bob_vibe_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user cannot read or write projects or messages", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set({
        title: "Hack",
        description: "Unauthorized",
        framework: "HTML5",
        htmlCode: "<h1>No</h1>",
        lastPrompt: "test",
        messageCount: 0,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Owner can create, list, partially update, and delete project with Kotlin-mirrored payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const projectRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects")
    .doc("proj_1");

  await assertSucceeds(
    projectRef.set({
      title: "Minuteur Neon",
      description: "Un minuteur Pomodoro cyber",
      framework: "HTML5 + CSS + JS",
      htmlCode: "<!DOCTYPE html><html><body><h1>Timer</h1></body></html>",
      lastPrompt: "Crée un minuteur Pomodoro",
      messageCount: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List own projects (even empty or populated)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    projectRef.update({
      title: "Minuteur Neon v2",
      htmlCode: "<!DOCTYPE html><html><body><h1>Timer v2</h1></body></html>",
      lastPrompt: "Ajoute un son de fin",
      messageCount: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    projectRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId `id` leakage or ghost field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_2")
      .set({
        id: "proj_2",
        title: "Invalid",
        description: "",
        framework: "HTML5",
        htmlCode: "",
        lastPrompt: "",
        messageCount: 0,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_3")
      .set({
        title: "Future",
        description: "",
        framework: "HTML5",
        htmlCode: "",
        lastPrompt: "",
        messageCount: 0,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: created,
      })
  );

  // Delete own project
  await assertSucceeds(projectRef.delete());
});

test("Cross-user access to projects and messages is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("projects")
      .doc("bob_proj")
      .set({
        title: "Bob App",
        description: "Private",
        framework: "HTML5",
        htmlCode: "<p>Bob</p>",
        lastPrompt: "init",
        messageCount: 1,
        createdAt: new Date(Date.now() - 5000),
        updatedAt: new Date(Date.now() - 5000),
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("projects").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("projects")
      .doc("bob_proj")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("projects")
      .doc("bob_proj")
      .update({ title: "Hijack" })
  );
});

test("Messages require existing parent project, valid role, and are immutable", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Cannot create orphaned message without parent project
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("missing_proj")
      .collection("messages")
      .doc("msg_1")
      .set({
        role: "user",
        content: "Hello",
        codeApplied: false,
        createdAt: now,
      })
  );

  // Create parent project first
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_alpha")
      .set({
        title: "Alpha",
        description: "Test",
        framework: "HTML5",
        htmlCode: "<p>hi</p>",
        lastPrompt: "hi",
        messageCount: 0,
        createdAt: now,
        updatedAt: now,
      })
  );

  const msgRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects")
    .doc("proj_alpha")
    .collection("messages")
    .doc("msg_1");

  await assertSucceeds(
    msgRef.set({
      role: "assistant",
      content: "Application générée avec succès.",
      codeApplied: true,
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid role
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_alpha")
      .collection("messages")
      .doc("msg_2")
      .set({
        role: "system",
        content: "Spoof",
        codeApplied: false,
        createdAt: now,
      })
  );

  // Reject message update (immutable)
  await assertFails(msgRef.update({ content: "Edited" }));

  // List messages succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_alpha")
      .collection("messages")
      .get()
  );
});
