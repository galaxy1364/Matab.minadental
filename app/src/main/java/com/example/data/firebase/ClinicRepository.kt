package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.Appointment
import com.example.data.model.AppointmentStatus
import com.example.data.model.AuditActionType
import com.example.data.model.AuditLog
import com.example.data.model.BloodType
import com.example.data.model.CheckStatus
import com.example.data.model.ClinicProfile
import com.example.data.model.ClinicStaff
import com.example.data.model.Gender
import com.example.data.model.InsuranceType
import com.example.data.model.Patient
import com.example.data.model.PatientCheck
import com.example.data.model.PaymentStatus
import com.example.data.model.Prescription
import com.example.data.model.StaffRole
import com.example.domain.ClinicValidators
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ClinicRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("پزشک یا مدیر باید ابتدا با حساب گوگل وارد شود.")

    private fun <T> Flow<T>.handleFirestoreErrors(
        uid: String,
        operationType: OperationType,
        path: String,
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- Observe Streams ---

    fun observeClinicProfile(userId: String): Flow<ClinicProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "عدم تطابق شناسه کاربر." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ClinicProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .handleFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    fun observePatients(userId: String): Flow<List<Patient>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "عدم تطابق شناسه کاربر." }
        val path = "users/$uid/patients"
        emitAll(
            db.collection("users").document(uid).collection("patients")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Patient::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAppointments(userId: String): Flow<List<Appointment>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "عدم تطابق شناسه کاربر." }
        val path = "users/$uid/appointments"
        emitAll(
            db.collection("users").document(uid).collection("appointments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Appointment::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePrescriptions(userId: String): Flow<List<Prescription>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "عدم تطابق شناسه کاربر." }
        val path = "users/$uid/prescriptions"
        emitAll(
            db.collection("users").document(uid).collection("prescriptions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Prescription::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeStaff(userId: String): Flow<List<ClinicStaff>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "عدم تطابق شناسه کاربر." }
        val path = "users/$uid/staff"
        emitAll(
            db.collection("users").document(uid).collection("staff")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ClinicStaff::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observePatientChecks(userId: String): Flow<List<PatientCheck>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "عدم تطابق شناسه کاربر." }
        val path = "users/$uid/checks"
        emitAll(
            db.collection("users").document(uid).collection("checks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PatientCheck::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.dueDateLabel }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    fun observeAuditLogs(userId: String): Flow<List<AuditLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "عدم تطابق شناسه کاربر." }
        val path = "users/$uid/audit_logs"
        emitAll(
            db.collection("users").document(uid).collection("audit_logs")
                .limit(120)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AuditLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .handleFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun recordAuditLog(
        actorName: String,
        actorRole: String,
        actionType: AuditActionType,
        targetCollection: String,
        targetId: String = "",
        targetLabel: String = "",
        summary: String,
    ) {
        val uid = auth.currentUser?.uid ?: return
        val docRef = db.collection("users").document(uid).collection("audit_logs").document()
        try {
            val payload = mapOf(
                "userId" to uid,
                "actorName" to actorName.trim().ifBlank { "کاربر" }.take(80),
                "actorRole" to actorRole.trim().ifBlank { "اپراتور" }.take(60),
                "actionType" to actionType.name,
                "targetCollection" to targetCollection.trim().take(40),
                "targetId" to targetId.trim().take(128).takeIf { it.isNotEmpty() },
                "targetLabel" to targetLabel.trim().take(120).takeIf { it.isNotEmpty() },
                "summary" to summary.trim().ifBlank { actionType.labelFa }.take(300),
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
        }
    }

    // --- Clinic Profile ---

    suspend fun saveClinicProfile(
        clinicName: String,
        doctorName: String,
        specialty: String,
        medicalLicenseNo: String,
        phone: String,
        address: String,
        defaultVisitFee: Long,
        isExistingProfile: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanClinic = clinicName.trim().take(80)
            val cleanDoctor = doctorName.trim().take(80)
            require(cleanClinic.isNotEmpty()) { "نام مطب یا کلینیک الزامی است." }
            require(cleanDoctor.isNotEmpty()) { "نام پزشک یا مدیر الزامی است." }
            val boundedFee = defaultVisitFee.coerceIn(0L, 100_000_000L)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path

            if (!isExistingProfile) {
                val payload = mapOf(
                    "userId" to uid,
                    "clinicName" to cleanClinic,
                    "doctorName" to cleanDoctor,
                    "specialty" to specialty.trim().take(80).takeIf { it.isNotEmpty() },
                    "medicalLicenseNo" to medicalLicenseNo.trim().take(40).takeIf { it.isNotEmpty() },
                    "phone" to phone.trim().take(30).takeIf { it.isNotEmpty() },
                    "address" to address.trim().take(200).takeIf { it.isNotEmpty() },
                    "defaultVisitFee" to boundedFee,
                    "role" to "DOCTOR_ADMIN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "clinicName" to cleanClinic,
                    "doctorName" to cleanDoctor,
                    "specialty" to specialty.trim().take(80),
                    "medicalLicenseNo" to medicalLicenseNo.trim().take(40),
                    "phone" to phone.trim().take(30),
                    "address" to address.trim().take(200),
                    "defaultVisitFee" to boundedFee,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isExistingProfile) OperationType.UPDATE else OperationType.CREATE,
                docPath
            )
            Result.failure(e)
        }
    }

    // --- Patients ---

    suspend fun savePatient(
        existingId: String?,
        fullName: String,
        nationalCode: String,
        phone: String,
        age: Long,
        gender: Gender,
        bloodType: BloodType,
        insuranceType: InsuranceType = InsuranceType.NONE,
        allergies: String,
        chronicConditions: String,
        notes: String,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/patients"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().take(80)
            require(cleanName.length >= 2) { "نام بیمار باید حداقل ۲ حرف باشد." }
            val boundedAge = age.coerceIn(0L, 130L)
            val collection = db.collection("users").document(uid).collection("patients")
            val docRef = if (existingId.isNullOrBlank()) collection.document() else collection.document(existingId)
            docPath = docRef.path

            if (existingId.isNullOrBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "nationalCode" to nationalCode.trim().take(20).takeIf { it.isNotEmpty() },
                    "phone" to phone.trim().take(30).takeIf { it.isNotEmpty() },
                    "age" to boundedAge,
                    "gender" to gender.name,
                    "bloodType" to bloodType.name,
                    "insuranceType" to insuranceType.name,
                    "allergies" to allergies.trim().take(300).takeIf { it.isNotEmpty() },
                    "chronicConditions" to chronicConditions.trim().take(300).takeIf { it.isNotEmpty() },
                    "notes" to notes.trim().take(500).takeIf { it.isNotEmpty() },
                    "archived" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "fullName" to cleanName,
                    "nationalCode" to nationalCode.trim().take(20),
                    "phone" to phone.trim().take(30),
                    "age" to boundedAge,
                    "gender" to gender.name,
                    "bloodType" to bloodType.name,
                    "insuranceType" to insuranceType.name,
                    "allergies" to allergies.trim().take(300),
                    "chronicConditions" to chronicConditions.trim().take(300),
                    "notes" to notes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun setPatientArchived(patientId: String, archived: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/patients/$patientId"
        return try {
            val uid = requireUserId()
            require(patientId.isNotBlank()) { "شناسه بیمار نامعتبر است." }
            val docRef = db.collection("users").document(uid).collection("patients").document(patientId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "archived" to archived,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePatient(patientId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/patients/$patientId"
        return try {
            val uid = requireUserId()
            require(patientId.isNotBlank()) { "شناسه بیمار نامعتبر است." }
            val docRef = db.collection("users").document(uid).collection("patients").document(patientId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Appointments ---

    suspend fun createAppointment(
        patient: Patient,
        visitReason: String,
        dateLabel: String,
        timeSlot: String,
        feeToman: Long,
        insuranceShareToman: Long = 0L,
        paymentStatus: PaymentStatus,
        doctorNotes: String,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments"
        return try {
            val uid = requireUserId()
            require(patient.id.isNotBlank()) { "انتخاب بیمار الزامی است." }
            val cleanReason = visitReason.trim().take(200)
            require(cleanReason.isNotEmpty()) { "علت مراجعه را وارد کنید." }
            val cleanDate = dateLabel.trim().take(30)
            val cleanTime = timeSlot.trim().take(20)
            require(cleanDate.length >= 4) { "تاریخ نوبت معتبر نیست." }
            require(cleanTime.length >= 3) { "ساعت نوبت معتبر نیست." }
            val docRef = db.collection("users").document(uid).collection("appointments").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "patientId" to patient.id,
                "patientName" to patient.fullName.trim().take(80),
                "visitReason" to cleanReason,
                "dateLabel" to cleanDate,
                "timeSlot" to cleanTime,
                "status" to AppointmentStatus.WAITING.name,
                "feeToman" to feeToman.coerceIn(0L, 100_000_000L),
                "insuranceShareToman" to insuranceShareToman.coerceIn(0L, 100_000_000L),
                "paymentStatus" to paymentStatus.name,
                "doctorNotes" to doctorNotes.trim().take(500).takeIf { it.isNotEmpty() },
                "archived" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAppointmentStatus(appointmentId: String, status: AppointmentStatus): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments/$appointmentId"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank()) { "شناسه نوبت نامعتبر است." }
            val docRef = db.collection("users").document(uid).collection("appointments").document(appointmentId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAppointmentPayment(
        appointmentId: String,
        paymentStatus: PaymentStatus,
        feeToman: Long,
        insuranceShareToman: Long? = null,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments/$appointmentId"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank()) { "شناسه نوبت نامعتبر است." }
            val docRef = db.collection("users").document(uid).collection("appointments").document(appointmentId)
            docPath = docRef.path
            val updates = buildMap<String, Any> {
                put("paymentStatus", paymentStatus.name)
                put("feeToman", feeToman.coerceIn(0L, 100_000_000L))
                if (insuranceShareToman != null) {
                    put("insuranceShareToman", insuranceShareToman.coerceIn(0L, 100_000_000L))
                }
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setAppointmentArchived(appointmentId: String, archived: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments/$appointmentId"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank()) { "شناسه نوبت نامعتبر است." }
            val docRef = db.collection("users").document(uid).collection("appointments").document(appointmentId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "archived" to archived,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAppointment(appointmentId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/appointments/$appointmentId"
        return try {
            val uid = requireUserId()
            require(appointmentId.isNotBlank()) { "شناسه نوبت نامعتبر است." }
            val docRef = db.collection("users").document(uid).collection("appointments").document(appointmentId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Prescriptions ---

    suspend fun createPrescription(
        patient: Patient,
        diagnosis: String,
        bloodPressure: String,
        heartRate: Long,
        temperatureC: String,
        medications: List<String>,
        instructions: String,
        visitDateLabel: String,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/prescriptions"
        return try {
            val uid = requireUserId()
            require(patient.id.isNotBlank()) { "انتخاب بیمار الزامی است." }
            val cleanDiagnosis = diagnosis.trim().take(200)
            require(cleanDiagnosis.isNotEmpty()) { "تشخیص پزشکی را وارد کنید." }
            val cleanMeds = medications.map { it.trim().take(150) }.filter { it.isNotEmpty() }.take(20)
            require(cleanMeds.isNotEmpty()) { "حداقل یک قلم دارو وارد کنید." }
            val cleanDate = visitDateLabel.trim().take(30)
            require(cleanDate.length >= 4) { "تاریخ نسخه معتبر نیست." }
            val docRef = db.collection("users").document(uid).collection("prescriptions").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "patientId" to patient.id,
                "patientName" to patient.fullName.trim().take(80),
                "diagnosis" to cleanDiagnosis,
                "bloodPressure" to bloodPressure.trim().take(30).takeIf { it.isNotEmpty() },
                "heartRate" to heartRate.coerceIn(0L, 300L),
                "temperatureC" to temperatureC.trim().take(15).takeIf { it.isNotEmpty() },
                "medications" to cleanMeds,
                "instructions" to instructions.trim().take(500).takeIf { it.isNotEmpty() },
                "visitDateLabel" to cleanDate,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePrescription(prescriptionId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/prescriptions/$prescriptionId"
        return try {
            val uid = requireUserId()
            require(prescriptionId.isNotBlank()) { "شناسه نسخه نامعتبر است." }
            val docRef = db.collection("users").document(uid).collection("prescriptions").document(prescriptionId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Staff Roster (Doctor/Admin Control) ---

    suspend fun saveStaffMember(
        existingId: String?,
        fullName: String,
        roleTitle: StaffRole,
        phone: String,
        canEditPatients: Boolean,
        canManageBilling: Boolean,
        active: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/staff"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim().take(80)
            require(cleanName.length >= 2) { "نام همکار باید حداقل ۲ حرف باشد." }
            val collection = db.collection("users").document(uid).collection("staff")
            val docRef = if (existingId.isNullOrBlank()) collection.document() else collection.document(existingId)
            docPath = docRef.path

            if (existingId.isNullOrBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to cleanName,
                    "roleTitle" to roleTitle.name,
                    "phone" to phone.trim().take(30).takeIf { it.isNotEmpty() },
                    "canEditPatients" to canEditPatients,
                    "canManageBilling" to canManageBilling,
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "fullName" to cleanName,
                        "roleTitle" to roleTitle.name,
                        "phone" to phone.trim().take(30),
                        "canEditPatients" to canEditPatients,
                        "canManageBilling" to canManageBilling,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun toggleStaffActive(staffId: String, active: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/staff/$staffId"
        return try {
            val uid = requireUserId()
            require(staffId.isNotBlank()) { "شناسه همکار نامعتبر است." }
            val docRef = db.collection("users").document(uid).collection("staff").document(staffId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStaffMember(staffId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/staff/$staffId"
        return try {
            val uid = requireUserId()
            require(staffId.isNotBlank()) { "شناسه همکار نامعتبر است." }
            val docRef = db.collection("users").document(uid).collection("staff").document(staffId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Patient Sayadi Cheques ---

    suspend fun savePatientCheck(
        existingId: String?,
        patient: Patient,
        sayadiId: String,
        chequeNumber: String,
        bankName: String,
        branchName: String,
        issuerName: String,
        amountToman: Long,
        dueDateLabel: String,
        status: CheckStatus,
        notes: String,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/checks"
        return try {
            val uid = requireUserId()
            require(patient.id.isNotBlank()) { "انتخاب بیمار الزامی است." }
            val cleanSayadi = ClinicValidators.normalizeDigits(sayadiId)
                .replace("-", "")
                .replace(" ", "")
                .trim()
            require(cleanSayadi.isEmpty() || (cleanSayadi.length == 16 && cleanSayadi.all { it.isDigit() })) {
                "شناسه صیادی باید دقیقاً ۱۶ رقم یا خالی باشد."
            }
            val cleanChequeNo = ClinicValidators.normalizeDigits(chequeNumber).trim().take(40)
            require(cleanChequeNo.isNotEmpty()) { "شماره چک الزامی است." }
            val cleanBank = bankName.trim().take(60)
            require(cleanBank.length >= 2) { "نام بانک صادرکننده را وارد کنید." }
            val cleanIssuer = issuerName.trim().take(80)
            require(cleanIssuer.length >= 2) { "نام صادرکننده چک را وارد کنید." }
            val boundedAmount = amountToman.coerceIn(1L, 500_000_000L)
            val cleanDueDate = ClinicValidators.normalizeDigits(dueDateLabel).trim().take(30)
            require(cleanDueDate.length >= 4) { "تاریخ سررسید شمسی معتبر نیست." }

            val collection = db.collection("users").document(uid).collection("checks")
            val docRef = if (existingId.isNullOrBlank()) collection.document() else collection.document(existingId)
            docPath = docRef.path

            if (existingId.isNullOrBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "patientId" to patient.id,
                    "patientName" to patient.fullName.trim().take(80),
                    "sayadiId" to cleanSayadi.takeIf { it.isNotEmpty() },
                    "chequeNumber" to cleanChequeNo,
                    "bankName" to cleanBank,
                    "branchName" to branchName.trim().take(60).takeIf { it.isNotEmpty() },
                    "issuerName" to cleanIssuer,
                    "amountToman" to boundedAmount,
                    "dueDateLabel" to cleanDueDate,
                    "status" to status.name,
                    "notes" to notes.trim().take(500).takeIf { it.isNotEmpty() },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "patientName" to patient.fullName.trim().take(80),
                        "sayadiId" to cleanSayadi,
                        "chequeNumber" to cleanChequeNo,
                        "bankName" to cleanBank,
                        "branchName" to branchName.trim().take(60),
                        "issuerName" to cleanIssuer,
                        "amountToman" to boundedAmount,
                        "dueDateLabel" to cleanDueDate,
                        "status" to status.name,
                        "notes" to notes.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    suspend fun updateCheckStatus(checkId: String, status: CheckStatus): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/checks/$checkId"
        return try {
            val uid = requireUserId()
            require(checkId.isNotBlank()) { "شناسه چک نامعتبر است." }
            val docRef = db.collection("users").document(uid).collection("checks").document(checkId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePatientCheck(checkId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/checks/$checkId"
        return try {
            val uid = requireUserId()
            require(checkId.isNotBlank()) { "شناسه چک نامعتبر است." }
            val docRef = db.collection("users").document(uid).collection("checks").document(checkId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
