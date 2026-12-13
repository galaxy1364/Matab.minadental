const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DOCTOR_UID = "doctor_admin_101";
const OTHER_UID = "other_doctor_202";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

test("Unauthenticated users cannot read or write any clinic collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(DOCTOR_UID).get());
  await assertFails(unauthDb.collection("users").doc(DOCTOR_UID).collection("patients").get());
  await assertFails(
    unauthDb.collection("users").doc(DOCTOR_UID).collection("patients").doc("pat_1").set({
      userId: DOCTOR_UID,
      fullName: "علی رضایی",
      age: 34,
      gender: "MALE",
      bloodType: "O_POS",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Doctor/Admin can create and update clinic profile, rejecting role escalation and ghost fields", async () => {
  const doctorDb = testEnv.authenticatedContext(DOCTOR_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).set({
      userId: DOCTOR_UID,
      clinicName: "کلینیک تخصصی مهر",
      doctorName: "دکتر سهراب کیانی",
      specialty: "داخلی و قلب",
      medicalLicenseNo: "145892",
      phone: "02188776655",
      address: "تهران، خیابان ولیعصر",
      defaultVisitFee: 350000,
      role: "DOCTOR_ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid partial update
  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).update({
      clinicName: "مرکز پزشکی مهر",
      defaultVisitFee: 400000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    doctorDb.collection("users").doc(DOCTOR_UID).update({
      isSuperUser: true,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    doctorDb.collection("users").doc(DOCTOR_UID).update({
      createdAt: new Date(Date.now() - 300),
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Cross-user isolation prevents another authenticated user from reading or writing clinic data", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(DOCTOR_UID).collection("patients").doc("pat_1").set({
      userId: DOCTOR_UID,
      fullName: "مریم احمدی",
      age: 29,
      gender: "FEMALE",
      bloodType: "A_POS",
      createdAt: now,
      updatedAt: now,
    });
  });

  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(otherDb.collection("users").doc(DOCTOR_UID).collection("patients").get());
  await assertFails(otherDb.collection("users").doc(DOCTOR_UID).collection("patients").doc("pat_1").get());
  await assertFails(
    otherDb.collection("users").doc(DOCTOR_UID).collection("patients").doc("pat_1").update({
      fullName: "دستکاری غیرمجاز",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Patients, Appointments, Prescriptions, and Staff enforce 1:1 schema, @DocumentId exclusion, relational exists, and terminal status lock", async () => {
  const doctorDb = testEnv.authenticatedContext(DOCTOR_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // 1. Reject `@DocumentId` 'id' key inside document body
  await assertFails(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("patients").doc("pat_bad").set({
      id: "pat_bad",
      userId: DOCTOR_UID,
      fullName: "سارا محمدی",
      age: 41,
      gender: "FEMALE",
      bloodType: "B_POS",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Reject future timestamp
  await assertFails(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("patients").doc("pat_future").set({
      userId: DOCTOR_UID,
      fullName: "سارا محمدی",
      age: 41,
      gender: "FEMALE",
      bloodType: "B_POS",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  // 3. Create valid Patient
  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("patients").doc("pat_1").set({
      userId: DOCTOR_UID,
      fullName: "سارا محمدی",
      nationalCode: "0012345678",
      phone: "09123456789",
      age: 41,
      gender: "FEMALE",
      bloodType: "B_POS",
      allergies: "پنی‌سیلین",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 4. Appointment requires existing patientId
  await assertFails(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("appointments").doc("apt_orphan").set({
      userId: DOCTOR_UID,
      patientId: "non_existent_patient",
      patientName: "بیمار نامعتبر",
      visitReason: "چکاپ",
      dateLabel: "1405/09/22",
      timeSlot: "10:00",
      status: "WAITING",
      feeToman: 350000,
      paymentStatus: "UNPAID",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 5. Create valid Appointment
  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("appointments").doc("apt_1").set({
      userId: DOCTOR_UID,
      patientId: "pat_1",
      patientName: "سارا محمدی",
      visitReason: "سردرد و کنترل فشار خون",
      dateLabel: "1405/09/22",
      timeSlot: "10:30",
      status: "WAITING",
      feeToman: 350000,
      paymentStatus: "UNPAID",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 6. Transition WAITING -> COMPLETED, then verify terminal status cannot revert
  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("appointments").doc("apt_1").update({
      status: "COMPLETED",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Payment status can still be settled after visit completion
  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("appointments").doc("apt_1").update({
      paymentStatus: "PAID",
      feeToman: 350000,
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Terminal status cannot revert back to WAITING
  await assertFails(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("appointments").doc("apt_1").update({
      status: "WAITING",
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // 7. Create valid Prescription linked to pat_1
  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("prescriptions").doc("rx_1").set({
      userId: DOCTOR_UID,
      patientId: "pat_1",
      patientName: "سارا محمدی",
      diagnosis: "میگرن تنشی خفیف",
      bloodPressure: "125/80",
      heartRate: 76,
      temperatureC: "36.8",
      medications: ["سوماتریپتان ۵۰ • هنگام درد", "منیزیم ۲۵۰ • شب‌ها یک عدد"],
      instructions: "استراحت کافی و کاهش مصرف کافئین",
      visitDateLabel: "1405/09/22",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 8. Create valid ClinicStaff member & toggle active status
  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("staff").doc("stf_1").set({
      userId: DOCTOR_UID,
      fullName: "نگار فرهادی",
      roleTitle: "RECEPTIONIST",
      phone: "09120001122",
      canEditPatients: true,
      canManageBilling: true,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("staff").doc("stf_1").update({
      active: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // List queries succeed on owner's collections
  await assertSucceeds(doctorDb.collection("users").doc(DOCTOR_UID).collection("patients").get());
  await assertSucceeds(doctorDb.collection("users").doc(DOCTOR_UID).collection("appointments").get());
  await assertSucceeds(doctorDb.collection("users").doc(DOCTOR_UID).collection("prescriptions").get());
  await assertSucceeds(doctorDb.collection("users").doc(DOCTOR_UID).collection("staff").get());
});

test("Patient checks enforce existing patient, Sayadi format, valid amount, and owner isolation", async () => {
  const doctorDb = testEnv.authenticatedContext(DOCTOR_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("patients").doc("pat_chk_1").set({
      userId: DOCTOR_UID,
      fullName: "حسین کریمی",
      age: 38,
      gender: "MALE",
      bloodType: "O_POS",
      insuranceType: "TAMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject orphan check without patient
  await assertFails(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("checks").doc("chk_orphan").set({
      userId: DOCTOR_UID,
      patientId: "missing_pat",
      patientName: "حسین کریمی",
      chequeNumber: "458912",
      bankName: "بانک ملت",
      issuerName: "حسین کریمی",
      amountToman: 5000000,
      dueDateLabel: "1405/10/15",
      status: "HELD",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject malformed Sayadi ID (not 16 digits)
  await assertFails(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("checks").doc("chk_bad_sayadi").set({
      userId: DOCTOR_UID,
      patientId: "pat_chk_1",
      patientName: "حسین کریمی",
      sayadiId: "12345",
      chequeNumber: "458912",
      bankName: "بانک ملت",
      issuerName: "حسین کریمی",
      amountToman: 5000000,
      dueDateLabel: "1405/10/15",
      status: "HELD",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Create valid Sayadi patient check
  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("checks").doc("chk_1").set({
      userId: DOCTOR_UID,
      patientId: "pat_chk_1",
      patientName: "حسین کریمی",
      sayadiId: "1234567890123456",
      chequeNumber: "458912",
      bankName: "بانک ملت",
      branchName: "شعبه ونک",
      issuerName: "حسین کریمی",
      amountToman: 5000000,
      dueDateLabel: "1405/10/15",
      status: "HELD",
      notes: "قسط اول درمان",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid status transition HELD -> CLEARED
  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("checks").doc("chk_1").update({
      status: "CLEARED",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Cross-user isolation on checks
  await assertFails(otherDb.collection("users").doc(DOCTOR_UID).collection("checks").get());
  await assertSucceeds(doctorDb.collection("users").doc(DOCTOR_UID).collection("checks").get());
});

test("Audit logs are append-only and immutable, and patients/appointments support soft-delete archiving", async () => {
  const doctorDb = testEnv.authenticatedContext(DOCTOR_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("patients").doc("pat_arch_1").set({
      userId: DOCTOR_UID,
      fullName: "زهرا حسینی",
      age: 45,
      gender: "FEMALE",
      bloodType: "A_POS",
      archived: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Soft delete (archive) and restore succeed
  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("patients").doc("pat_arch_1").update({
      archived: true,
      updatedAt: new Date(Date.now() - 800),
    })
  );
  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("patients").doc("pat_arch_1").update({
      archived: false,
      updatedAt: new Date(Date.now() - 700),
    })
  );

  // Create valid immutable audit log
  await assertSucceeds(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("audit_logs").doc("log_1").set({
      userId: DOCTOR_UID,
      actorName: "دکتر سهراب کیانی",
      actorRole: "پزشک و مدیر کلینیک",
      actionType: "ARCHIVE",
      targetCollection: "patients",
      targetId: "pat_arch_1",
      targetLabel: "زهرا حسینی",
      summary: "بایگانی پرونده بیمار زهرا حسینی",
      createdAt: now,
    })
  );

  // Reject ghost field or invalid actionType on audit_logs
  await assertFails(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("audit_logs").doc("log_bad").set({
      userId: DOCTOR_UID,
      actorName: "دکتر",
      actorRole: "پزشک",
      actionType: "HACK_LOGS",
      targetCollection: "patients",
      summary: "تست نامعتبر",
      createdAt: now,
    })
  );

  // Audit logs MUST reject updates and deletes even by owner
  await assertFails(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("audit_logs").doc("log_1").update({
      summary: "دستکاری گزارش ممیزی",
    })
  );
  await assertFails(
    doctorDb.collection("users").doc(DOCTOR_UID).collection("audit_logs").doc("log_1").delete()
  );

  // Cross-user isolation on audit_logs
  await assertFails(otherDb.collection("users").doc(DOCTOR_UID).collection("audit_logs").get());
  await assertSucceeds(doctorDb.collection("users").doc(DOCTOR_UID).collection("audit_logs").get());
});

