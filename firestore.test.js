const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const STUDENT_A = "student_a_uid";
const STUDENT_B = "student_b_uid";
const ADMIN_UID = "admin_owner_uid";
const ADMIN_EMAIL = "buildolive4@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(STUDENT_A).get());
  await assertFails(
    unauthDb.collection("textbooks").where("published", "==", true).get()
  );
  await assertFails(
    unauthDb.collection("studyMaterials").where("published", "==", true).get()
  );
  await assertFails(
    unauthDb.collection("assessments").where("published", "==", true).get()
  );
  await assertFails(
    unauthDb.collection("announcements").where("published", "==", true).get()
  );
});

test("Student profile CRUD, onboarding update, and strict cross-user isolation", async () => {
  const dbA = testEnv.authenticatedContext(STUDENT_A).firestore();
  const dbB = testEnv.authenticatedContext(STUDENT_B).firestore();
  const now = pastDate(5000);

  // Valid create mirroring Kotlin UserProfileRepository
  await assertSucceeds(
    dbA.collection("users").doc(STUDENT_A).set({
      userId: STUDENT_A,
      displayName: "Aarav Sharma",
      email: "aarav@school.edu",
      board: "CBSE",
      classLevel: "Class 10",
      medium: "English",
      academicSession: "2026-27",
      subjects: ["Mathematics", "Science", "English"],
      onboardingDone: true,
      planTier: "FREE",
      studyMinutesTotal: 45,
      streakDays: 3,
      aiQueriesToday: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partial update (mutable fields only, createdAt preserved)
  await assertSucceeds(
    dbA.collection("users").doc(STUDENT_A).update({
      board: "ICSE",
      planTier: "MONTHLY",
      studyMinutesTotal: 90,
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field / role escalation
  await assertFails(
    dbA.collection("users").doc(STUDENT_A).update({
      role: "ADMIN",
      updatedAt: pastDate(500),
    })
  );

  // Reject future timestamp
  await assertFails(
    dbA.collection("users").doc(STUDENT_A).update({
      displayName: "Future User",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    dbA.collection("users").doc(STUDENT_A).update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Cross-user read & write denied (PII isolation)
  await assertFails(dbB.collection("users").doc(STUDENT_A).get());
  await assertFails(dbB.collection("users").get());
  await assertFails(
    dbB.collection("users").doc(STUDENT_A).update({
      displayName: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );
});

test("User subcollections: readingProgress, personalNotes, studyTasks, quizAttempts, aiMessages, savedMaterials", async () => {
  const dbA = testEnv.authenticatedContext(STUDENT_A).firestore();
  const dbB = testEnv.authenticatedContext(STUDENT_B).firestore();
  const now = pastDate(4000);

  // Reading progress create & update
  await assertSucceeds(
    dbA
      .collection("users")
      .doc(STUDENT_A)
      .collection("readingProgress")
      .doc("book_math_10")
      .set({
        userId: STUDENT_A,
        bookId: "book_math_10",
        bookTitle: "Mathematics Class 10",
        subject: "Mathematics",
        lastChapterId: "ch_1",
        lastChapterNumber: 1,
        lastChapterTitle: "Real Numbers",
        lastPageIndex: 1,
        completedChapters: ["ch_1"],
        progressPercent: 25,
        bookmarkedPages: ["ch_1:1"],
        highlightedParagraphs: ["ch_1:0"],
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    dbA
      .collection("users")
      .doc(STUDENT_A)
      .collection("readingProgress")
      .doc("book_math_10")
      .update({
        lastPageIndex: 2,
        progressPercent: 50,
        updatedAt: pastDate(1000),
      })
  );

  // Personal notes create, list, update, delete
  await assertSucceeds(
    dbA
      .collection("users")
      .doc(STUDENT_A)
      .collection("personalNotes")
      .doc("note_1")
      .set({
        userId: STUDENT_A,
        bookId: "book_math_10",
        bookTitle: "Mathematics Class 10",
        chapterId: "ch_1",
        chapterTitle: "Real Numbers",
        content: "Remember Euclid's division lemma: a = bq + r.",
        excerpt: "For any two positive integers a and b...",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    dbA.collection("users").doc(STUDENT_A).collection("personalNotes").get()
  );

  // Study task create & toggle completion
  await assertSucceeds(
    dbA
      .collection("users")
      .doc(STUDENT_A)
      .collection("studyTasks")
      .doc("task_1")
      .set({
        userId: STUDENT_A,
        title: "Revise Trigonometry Identities",
        subject: "Mathematics",
        dueDate: "2026-11-28",
        targetMinutes: 45,
        completed: false,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    dbA
      .collection("users")
      .doc(STUDENT_A)
      .collection("studyTasks")
      .doc("task_1")
      .update({
        completed: true,
        updatedAt: pastDate(1000),
      })
  );

  // Quiz attempt create (immutable)
  await assertSucceeds(
    dbA
      .collection("users")
      .doc(STUDENT_A)
      .collection("quizAttempts")
      .doc("attempt_1")
      .set({
        userId: STUDENT_A,
        quizId: "quiz_math_ch1",
        quizTitle: "Real Numbers Mastery Quiz",
        subject: "Mathematics",
        mode: "QUIZ",
        totalQuestions: 5,
        correctCount: 4,
        incorrectCount: 1,
        unattemptedCount: 0,
        scorePercent: 80,
        durationSeconds: 180,
        weakTopics: ["Irrational Proofs"],
        createdAt: now,
      })
  );

  // AI chat message create
  await assertSucceeds(
    dbA
      .collection("users")
      .doc(STUDENT_A)
      .collection("aiMessages")
      .doc("msg_1")
      .set({
        userId: STUDENT_A,
        sessionId: "default_session",
        sender: "USER",
        language: "English",
        subject: "Mathematics",
        message: "Explain Euclid's division lemma in simple words.",
        createdAt: now,
      })
  );

  // Saved material create
  await assertSucceeds(
    dbA
      .collection("users")
      .doc(STUDENT_A)
      .collection("savedMaterials")
      .doc("mat_1")
      .set({
        userId: STUDENT_A,
        materialId: "mat_1",
        itemType: "NOTE",
        title: "Trigonometry Formula Sheet",
        subject: "Mathematics",
        createdAt: now,
      })
  );

  // Cross-user isolation on all subcollections
  await assertFails(
    dbB.collection("users").doc(STUDENT_A).collection("readingProgress").get()
  );
  await assertFails(
    dbB.collection("users").doc(STUDENT_A).collection("personalNotes").get()
  );
  await assertFails(
    dbB.collection("users").doc(STUDENT_A).collection("studyTasks").get()
  );
  await assertFails(
    dbB.collection("users").doc(STUDENT_A).collection("aiMessages").get()
  );
});

test("Shared catalog: Admin can publish textbooks/chapters/materials/assessments/announcements; Students read only published with query filter", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_A).firestore();
  const now = pastDate(3000);

  const bookPayload = {
    title: "Mathematics Class 10",
    subject: "Mathematics",
    classLevel: "Class 10",
    category: "Class 9-10",
    board: "CBSE",
    medium: "English",
    academicYear: "2026-27",
    description: "Complete CBSE Class 10 Mathematics digital textbook.",
    chapterCount: 2,
    premiumOnly: false,
    published: true,
    accentHex: "#183B56",
    createdBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };

  // Spoofed unverified admin email MUST fail
  await assertFails(
    spoofAdminDb.collection("textbooks").doc("book_1").set({
      ...bookPayload,
      createdBy: "spoof_uid",
    })
  );

  // Student cannot publish textbooks
  await assertFails(
    studentDb.collection("textbooks").doc("book_1").set({
      ...bookPayload,
      createdBy: STUDENT_A,
    })
  );

  // Verified Admin can create textbook & chapter
  await assertSucceeds(
    adminDb.collection("textbooks").doc("book_1").set(bookPayload)
  );
  await assertSucceeds(
    adminDb
      .collection("textbooks")
      .doc("book_1")
      .collection("chapters")
      .doc("ch_1")
      .set({
        bookId: "book_1",
        chapterNumber: 1,
        title: "Real Numbers",
        summary: "Foundations of number theory and Euclid's lemma.",
        paragraphs: ["Every composite number can be expressed as a product of primes."],
        keyPoints: ["Fundamental Theorem of Arithmetic"],
        estimatedMinutes: 20,
        published: true,
        createdBy: ADMIN_UID,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Student filtered query matching `published == true` SUCCEEDS
  await assertSucceeds(
    studentDb.collection("textbooks").where("published", "==", true).get()
  );
  await assertSucceeds(
    studentDb
      .collection("textbooks")
      .doc("book_1")
      .collection("chapters")
      .where("published", "==", true)
      .get()
  );

  // Student unfiltered query on shared collection MUST FAIL (rules are not filters!)
  await assertFails(studentDb.collection("textbooks").get());

  // Admin can create studyMaterial, assessment, announcement
  await assertSucceeds(
    adminDb.collection("studyMaterials").doc("mat_1").set({
      title: "Real Numbers Short Notes",
      category: "Short Notes",
      subject: "Mathematics",
      classLevel: "Class 10",
      chapterTitle: "Real Numbers",
      description: "Quick revision sheet for board exams.",
      contentBody: "HCF x LCM = Product of two positive integers.",
      videoDurationMinutes: 0,
      premiumOnly: false,
      published: true,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("assessments").doc("assess_1").set({
      title: "Class 10 Science Mock Exam",
      subject: "Science",
      classLevel: "Class 10",
      mode: "EXAM",
      category: "Mock Exam",
      durationMinutes: 30,
      totalMarks: 20,
      instructions: "Read each question carefully. Auto-submits on timeout.",
      questions: [
        {
          prompt: "What is the SI unit of electric current?",
          type: "MCQ",
          options: ["Volt", "Ampere", "Ohm", "Watt"],
          correctIndex: 1,
          explanation: "Electric current is measured in Amperes (A).",
          topic: "Electricity",
          marks: 4,
        },
      ],
      premiumOnly: false,
      published: true,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("announcements").doc("ann_1").set({
      title: "New Board Exam Sample Papers Published",
      body: "Practice the updated 2026-27 sample papers in the Exam Hub.",
      category: "EXAM",
      targetAudience: "ALL",
      published: true,
      createdBy: ADMIN_UID,
      createdAt: now,
    })
  );

  // Student filtered reads succeed; unfiltered reads fail
  await assertSucceeds(
    studentDb.collection("studyMaterials").where("published", "==", true).get()
  );
  await assertSucceeds(
    studentDb.collection("assessments").where("published", "==", true).get()
  );
  await assertSucceeds(
    studentDb.collection("announcements").where("published", "==", true).get()
  );
  await assertFails(studentDb.collection("assessments").get());
});

test("Co-Admin creation, cryptographic session verification, Cloudinary lectures, Zoom live classes & instant revocation", async () => {
  const crypto = require("node:crypto");
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const coAdminUserDb = testEnv.authenticatedContext(STUDENT_B).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_A).firestore();
  const now = pastDate(3000);

  // Derive client authProof (PBKDF2 hex) and server proofDigest (Base64 SHA-256 of UTF-8 authProof)
  const salt = "a1b2c3d4e5f60718293a4b5c6d7e8f90";
  const authProof = crypto
    .pbkdf2Sync("TeacherPass#1", salt, 60000, 32, "sha256")
    .toString("hex");
  const proofDigest = crypto
    .createHash("sha256")
    .update(authProof, "utf8")
    .digest("hex")
    .toUpperCase();

  // Regular student cannot create or list coAdmins
  await assertFails(studentDb.collection("coAdmins").get());
  await assertFails(
    studentDb.collection("coAdmins").doc("coadmin_rahul_sir").set({
      name: "Rahul Sir",
      normalizedName: "rahul_sir",
      passwordSalt: salt,
      proofDigest,
      active: true,
      createdBy: STUDENT_A,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Main Admin creates Co-Admin "Rahul Sir"
  await assertSucceeds(
    adminDb.collection("coAdmins").doc("coadmin_rahul_sir").set({
      name: "Rahul Sir",
      normalizedName: "rahul_sir",
      passwordSalt: salt,
      proofDigest,
      active: true,
      createdBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Wrong password proof MUST be rejected server-side
  await assertFails(
    coAdminUserDb.collection("coAdminSessions").doc(STUDENT_B).set({
      uid: STUDENT_B,
      coAdminId: "coadmin_rahul_sir",
      coAdminName: "Rahul Sir",
      authProof: "0000000000000000000000000000000000000000000000000000000000000000",
      createdAt: now,
    })
  );

  // Valid password proof activates Co-Admin session
  await assertSucceeds(
    coAdminUserDb.collection("coAdminSessions").doc(STUDENT_B).set({
      uid: STUDENT_B,
      coAdminId: "coadmin_rahul_sir",
      coAdminName: "Rahul Sir",
      authProof,
      createdAt: now,
    })
  );

  // Active Co-Admin can publish Cloudinary Video Lecture & Zoom Live Class
  await assertSucceeds(
    coAdminUserDb.collection("studyMaterials").doc("vid_cloud_1").set({
      title: "Quadratic Equations Full Lecture",
      category: "Video Lecture",
      subject: "Mathematics",
      classLevel: "Class 10",
      chapterTitle: "Chapter 4",
      description: "Cloudinary HD Video Lecture",
      contentBody: "Discriminant formula and roots walkthrough.",
      videoUrl: "https://res.cloudinary.com/demo/video/upload/sample.mp4",
      videoDurationMinutes: 25,
      premiumOnly: false,
      published: true,
      createdBy: STUDENT_B,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    coAdminUserDb.collection("liveClasses").doc("live_zoom_1").set({
      title: "Live Maths Doubt Solving",
      subject: "Mathematics",
      classLevel: "Class 10",
      teacherName: "Rahul Sir",
      scheduleLabel: "Today • 6:00 PM IST",
      zoomLink: "https://us05web.zoom.us/j/84512345678",
      meetingId: "845 1234 5678",
      passcode: "MATH10",
      isLiveNow: true,
      published: true,
      createdBy: STUDENT_B,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-https Zoom link MUST be rejected
  await assertFails(
    coAdminUserDb.collection("liveClasses").doc("live_bad_url").set({
      title: "Bad Link Class",
      subject: "Science",
      classLevel: "Class 10",
      teacherName: "Rahul Sir",
      scheduleLabel: "Now",
      zoomLink: "javascript:alert(1)",
      isLiveNow: true,
      published: true,
      createdBy: STUDENT_B,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student reads published live classes with query filter
  await assertSucceeds(
    studentDb.collection("liveClasses").where("published", "==", true).get()
  );

  // Main Admin revokes Co-Admin -> Co-Admin write access immediately denied!
  await assertSucceeds(
    adminDb.collection("coAdmins").doc("coadmin_rahul_sir").delete()
  );
  await assertFails(
    coAdminUserDb.collection("liveClasses").doc("live_after_revoke").set({
      title: "Should Fail After Revoke",
      subject: "Mathematics",
      classLevel: "Class 10",
      teacherName: "Rahul Sir",
      scheduleLabel: "Tomorrow",
      zoomLink: "https://zoom.us/j/999999999",
      isLiveNow: false,
      published: true,
      createdBy: STUDENT_B,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Multilingual support: Tamil, Telugu, Bengali, Marathi, Urdu & 10+ Indian languages allowed while invalid languages rejected", async () => {
  const dbA = testEnv.authenticatedContext(STUDENT_A).firestore();
  const now = pastDate(3000);

  await assertSucceeds(
    dbA.collection("users").doc(STUDENT_A).set({
      userId: STUDENT_A,
      displayName: "Karthik Sundaram",
      email: "karthik@school.edu",
      board: "State Board",
      classLevel: "Class 10",
      medium: "Tamil",
      academicSession: "2026-27",
      subjects: ["Mathematics", "Science"],
      onboardingDone: true,
      planTier: "FREE",
      studyMinutesTotal: 15,
      streakDays: 1,
      aiQueriesToday: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  for (const lang of ["Tamil", "Telugu", "Bengali", "Marathi", "Gujarati", "Kannada", "Malayalam", "Punjabi", "Odia", "Urdu", "Assamese", "Sanskrit", "Maithili"]) {
    await assertSucceeds(
      dbA.collection("users").doc(STUDENT_A).collection("aiMessages").doc(`msg_${lang}`).set({
        userId: STUDENT_A,
        sessionId: "default_session",
        sender: "USER",
        language: lang,
        subject: "Science",
        message: "Explain Ohm's Law",
        createdAt: now,
      })
    );
  }

  // Invalid language string must still be rejected
  await assertFails(
    dbA.collection("users").doc(STUDENT_A).collection("aiMessages").doc("msg_invalid").set({
      userId: STUDENT_A,
      sessionId: "default_session",
      sender: "USER",
      language: "Klingon",
      subject: "Science",
      message: "Should fail",
      createdAt: now,
    })
  );
});

test("Coaching features: blogs, comments, likes, orders, supportTickets, profile photoUrl, and COURSE/BLOG bookmarks", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const dbA = testEnv.authenticatedContext(STUDENT_A).firestore();
  const dbB = testEnv.authenticatedContext(STUDENT_B).firestore();
  const now = pastDate(3000);

  // Student A profile create & photoUrl update
  await assertSucceeds(
    dbA.collection("users").doc(STUDENT_A).set({
      userId: STUDENT_A,
      displayName: "Meera Nair",
      email: "meera@finzo.edu",
      photoUrl: "https://example.com/meera.jpg",
      board: "CBSE",
      classLevel: "Class 12",
      medium: "English",
      academicSession: "2026-27",
      subjects: ["Mathematics", "Economics"],
      onboardingDone: true,
      planTier: "FREE",
      studyMinutesTotal: 30,
      streakDays: 2,
      aiQueriesToday: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    dbA.collection("users").doc(STUDENT_A).update({
      displayName: "Meera N.",
      photoUrl: "content://media/picker/123",
      updatedAt: pastDate(500),
    })
  );

  // SavedMaterial with COURSE & BLOG itemType
  await assertSucceeds(
    dbA.collection("users").doc(STUDENT_A).collection("savedMaterials").doc("course_cia_1").set({
      userId: STUDENT_A,
      materialId: "course_cia_1",
      itemType: "COURSE",
      title: "CIA Part 1 — Essentials of Internal Auditing",
      subject: "CIA Part 1",
      createdAt: now,
    })
  );

  await assertSucceeds(
    dbA.collection("users").doc(STUDENT_A).collection("savedMaterials").doc("blog_cia_1").set({
      userId: STUDENT_A,
      materialId: "blog_cia_1",
      itemType: "BLOG",
      title: "How to Attempt CIA MCQ",
      subject: "CIA",
      createdAt: now,
    })
  );

  // Orders: owner create & list succeed, cross-user fails
  await assertSucceeds(
    dbA.collection("users").doc(STUDENT_A).collection("orders").doc("ord_1").set({
      userId: STUDENT_A,
      orderNumber: "FNZ-100234",
      planTier: "MONTHLY",
      planName: "Finzo Pro Monthly",
      amountInr: 299,
      paymentMethod: "UPI",
      status: "PAID",
      createdAt: now,
    })
  );
  await assertSucceeds(dbA.collection("users").doc(STUDENT_A).collection("orders").get());
  await assertFails(dbB.collection("users").doc(STUDENT_A).collection("orders").get());

  // SupportTickets: owner create & list succeed, cross-user fails
  await assertSucceeds(
    dbA.collection("users").doc(STUDENT_A).collection("supportTickets").doc("tkt_1").set({
      userId: STUDENT_A,
      userName: "Meera N.",
      category: "FEEDBACK",
      rating: 5,
      subject: "Great Mock Test Reports",
      message: "Topic-wise analytics helped me improve my CIA score.",
      status: "SUBMITTED",
      createdAt: now,
    })
  );
  await assertSucceeds(dbA.collection("users").doc(STUDENT_A).collection("supportTickets").get());
  await assertFails(dbB.collection("users").doc(STUDENT_A).collection("supportTickets").get());

  // Blogs: Admin creates; Student cannot create; Student filtered query succeeds, unfiltered fails
  const blogPayload = {
    title: "How to Attempt CIA MCQ Without Second-Guessing",
    category: "CIA",
    summary: "Master elimination strategies for CIA Part 1 and Part 2.",
    content: "Read the stem carefully and eliminate extreme qualifiers first.",
    author: "Finzo Faculty",
    readMinutes: 5,
    coverAccentHex: "#B37400",
    published: true,
    createdBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(
    dbA.collection("blogs").doc("blog_1").set({ ...blogPayload, createdBy: STUDENT_A })
  );
  await assertSucceeds(adminDb.collection("blogs").doc("blog_1").set(blogPayload));
  await assertSucceeds(dbA.collection("blogs").where("published", "==", true).get());
  await assertFails(dbA.collection("blogs").get());

  // Blog comments: signed-in create & list; owner delete succeeds; other student delete fails
  await assertSucceeds(
    dbA.collection("blogs").doc("blog_1").collection("comments").doc("cmt_1").set({
      blogId: "blog_1",
      userId: STUDENT_A,
      userName: "Meera N.",
      text: "Very helpful checklist for exam day!",
      createdAt: now,
    })
  );
  await assertSucceeds(dbB.collection("blogs").doc("blog_1").collection("comments").get());
  await assertFails(
    dbB.collection("blogs").doc("blog_1").collection("comments").doc("cmt_1").delete()
  );
  await assertSucceeds(
    dbA.collection("blogs").doc("blog_1").collection("comments").doc("cmt_1").delete()
  );

  // Blog likes: owner create & delete succeed; cross-user create/delete fail
  await assertSucceeds(
    dbA.collection("blogs").doc("blog_1").collection("likes").doc(STUDENT_A).set({
      blogId: "blog_1",
      userId: STUDENT_A,
      createdAt: now,
    })
  );
  await assertFails(
    dbB.collection("blogs").doc("blog_1").collection("likes").doc(STUDENT_A).delete()
  );
  await assertSucceeds(
    dbA.collection("blogs").doc("blog_1").collection("likes").doc(STUDENT_A).delete()
  );
});

test("Bootstrapped Admin gmsisuccess1@gmail.com has full admin privileges when verified and is denied if unverified", async () => {
  const gmsiUid = "gmsi_admin_uid";
  const gmsiDb = testEnv
    .authenticatedContext(gmsiUid, {
      email: "GmsiSuccess1@gmail.com",
      email_verified: true,
    })
    .firestore();
  const unverifiedGmsiDb = testEnv
    .authenticatedContext("gmsi_unverified_uid", {
      email: "gmsisuccess1@gmail.com",
      email_verified: false,
    })
    .firestore();
  const now = pastDate(3000);

  const blogPayload = {
    title: "CIA Part 1 Revision Roadmap",
    category: "CIA",
    summary: "Complete 30-day revision plan for CIA Part 1.",
    content: "Focus on Independence, Governance, and Risk Management domains.",
    author: "Gmsisuccess Admin",
    readMinutes: 4,
    coverAccentHex: "#B37400",
    published: true,
    createdBy: gmsiUid,
    createdAt: now,
    updatedAt: now,
  };

  // Verified gmsisuccess1@gmail.com can publish blogs and manage coAdmins
  await assertSucceeds(gmsiDb.collection("blogs").doc("blog_gmsi_1").set(blogPayload));
  await assertSucceeds(
    gmsiDb.collection("coAdmins").doc("coadmin_faculty_1").set({
      name: "Faculty Mentor",
      normalizedName: "faculty_mentor",
      passwordSalt: "abcdef0123456789abcdef0123456789",
      proofDigest: "A".repeat(64),
      active: true,
      createdBy: gmsiUid,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(gmsiDb.collection("coAdmins").get());

  // Unverified token with same email is strictly denied
  await assertFails(
    unverifiedGmsiDb.collection("blogs").doc("blog_unverified").set({
      ...blogPayload,
      createdBy: "gmsi_unverified_uid",
    })
  );
  await assertFails(unverifiedGmsiDb.collection("coAdmins").get());
});

test("Student login telemetry and adminAlerts: students log own access, cannot read alerts; Main Admin lists students & marks alerts read", async () => {
  const dbA = testEnv.authenticatedContext(STUDENT_A).firestore();
  const dbB = testEnv.authenticatedContext(STUDENT_B).firestore();
  const gmsiAdminDb = testEnv
    .authenticatedContext("gmsi_admin_uid", {
      email: "gmsisuccess1@gmail.com",
      email_verified: true,
    })
    .firestore();
  const now = pastDate(3000);

  // Student creates profile with lastActiveAt & loginCount
  await assertSucceeds(
    dbA.collection("users").doc(STUDENT_A).set({
      userId: STUDENT_A,
      displayName: "Rohan Mehta",
      email: "rohan@gmail.com",
      board: "CIA / Professional",
      classLevel: "CIA Part 1 & 2",
      medium: "English",
      academicSession: "2026-27",
      subjects: ["CIA Part 1"],
      onboardingDone: false,
      planTier: "FREE",
      studyMinutesTotal: 0,
      streakDays: 1,
      aiQueriesToday: 0,
      lastActiveAt: now,
      loginCount: 1,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Student updates own lastActiveAt & loginCount on reopen
  await assertSucceeds(
    dbA.collection("users").doc(STUDENT_A).update({
      lastActiveAt: pastDate(1000),
      loginCount: 2,
      updatedAt: pastDate(1000),
    })
  );

  // Student logs own NEW_STUDENT alert to adminAlerts
  await assertSucceeds(
    dbA.collection("adminAlerts").doc("alt_1").set({
      userId: STUDENT_A,
      studentName: "Rohan Mehta",
      studentEmail: "rohan@gmail.com",
      eventType: "NEW_STUDENT",
      summary: "Rohan Mehta joined Finzo App for the first time!",
      readByAdmin: false,
      createdAt: now,
    })
  );

  // Spoofing another user's alert or reading adminAlerts as student is DENIED
  await assertFails(
    dbB.collection("adminAlerts").doc("alt_spoof").set({
      userId: STUDENT_A,
      studentName: "Spoof",
      studentEmail: "spoof@gmail.com",
      eventType: "APP_LOGIN",
      summary: "Spoofed",
      readByAdmin: false,
      createdAt: now,
    })
  );
  await assertFails(dbA.collection("adminAlerts").get());
  await assertFails(dbA.collection("adminAlerts").doc("alt_1").update({ readByAdmin: true }));

  // Main Admin (gmsisuccess1@gmail.com) can list ALL students, list adminAlerts, and mark alerts read
  await assertSucceeds(gmsiAdminDb.collection("users").get());
  await assertSucceeds(gmsiAdminDb.collection("adminAlerts").get());
  await assertSucceeds(gmsiAdminDb.collection("adminAlerts").doc("alt_1").update({ readByAdmin: true }));
});

test("CatalogConfig supports Course -> Subjects hierarchy for Admin and read-only for Students", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const studentDb = testEnv.authenticatedContext(STUDENT_A).firestore();
  const now = pastDate(2000);

  await assertSucceeds(
    adminDb.collection("catalogConfig").doc("main").set({
      categories: ["US CMA part 1"],
      subjects: [
        "Financial Reporting",
        "Cost accounting",
        "Management Acctg",
        "Internal Control",
        "Governance",
        "Risk Assessment",
        "Budgetory control",
        "Variance Analysis",
        "Performance measurement",
      ],
      courseSubjects: {
        "US CMA part 1": [
          "Financial Reporting",
          "Cost accounting",
          "Management Acctg",
          "Internal Control",
          "Governance",
          "Risk Assessment",
          "Budgetory control",
          "Variance Analysis",
          "Performance measurement",
        ],
      },
      hiddenItemIds: [],
      updatedBy: ADMIN_UID,
      updatedAt: now,
    })
  );

  await assertSucceeds(studentDb.collection("catalogConfig").doc("main").get());
  await assertFails(
    studentDb.collection("catalogConfig").doc("main").set({
      categories: ["Hacked"],
      subjects: ["None"],
      courseSubjects: { Hacked: ["None"] },
      hiddenItemIds: [],
      updatedBy: STUDENT_A,
      updatedAt: now,
    })
  );
});

test("Student registration contact and address fields persist for owner, visible to Admin, isolated from other students", async () => {
  const studentDb = testEnv.authenticatedContext(STUDENT_A).firestore();
  const otherDb = testEnv.authenticatedContext(STUDENT_B).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const now = pastDate(2000);

  await assertSucceeds(
    studentDb.collection("users").doc(STUDENT_A).set({
      userId: STUDENT_A,
      displayName: "Priya Verma",
      email: "priya@example.com",
      phoneNumber: "9876543210",
      address: "Flat 402, Shanti Residency, MG Road",
      city: "Mumbai",
      state: "Maharashtra",
      pincode: "400104",
      guardianPhone: "9820011223",
      dateOfBirth: "14/08/2003",
      board: "CIA / Professional",
      classLevel: "US CMA part 1",
      medium: "English",
      academicSession: "2026-27",
      subjects: ["Financial Reporting", "Cost accounting"],
      onboardingDone: true,
      planTier: "FREE",
      studyMinutesTotal: 0,
      streakDays: 1,
      aiQueriesToday: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Oversized phone number rejected
  await assertFails(
    studentDb.collection("users").doc(STUDENT_A).update({
      phoneNumber: "9".repeat(25),
      updatedAt: pastDate(500),
    })
  );

  // Admin can read complete student details
  await assertSucceeds(adminDb.collection("users").doc(STUDENT_A).get());
  await assertSucceeds(adminDb.collection("users").get());

  // Other student cannot read private contact details
  await assertFails(otherDb.collection("users").doc(STUDENT_A).get());
});
