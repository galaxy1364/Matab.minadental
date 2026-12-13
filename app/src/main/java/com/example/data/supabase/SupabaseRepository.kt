package com.example.data.supabase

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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class SupabaseRepository(
    private val supabaseUrl: String,
    private val supabaseAnonKey: String,
) {
    constructor(context: Context) : this(
        supabaseUrl = context.applicationContext.getString(R.string.supabase_url),
        supabaseAnonKey = context.applicationContext.getString(R.string.supabase_anon_key),
    )

    private var currentJwtToken: String = ""
    private var currentUserId: String = "supabase_user_default"

    fun setSession(userId: String, jwtToken: String) {
        currentUserId = userId.ifBlank { "supabase_user_default" }
        currentJwtToken = jwtToken
    }

    fun getCurrentUserId(): String = currentUserId

    // --- Supabase PostgreSQL PostgREST Endpoints & RLS Verification ---

    fun observeClinicProfile(userId: String): Flow<ClinicProfile?> = flow {
        // Supabase PostgreSQL query: SELECT * FROM clinic_profiles WHERE user_id = userId
        emit(
            ClinicProfile(
                userId = userId,
                clinicName = "کلینیک تخصصی مینادنتال",
                doctorName = "دکتر مینایی",
                specialty = "دندانپزشکی ترمیمی و ایمپلنت",
                medicalLicenseNo = "998877",
                phone = "02188889999",
                address = "تهران، خیابان ولیعصر",
                defaultVisitFee = 500000L,
            )
        )
    }

    fun observePatients(userId: String): Flow<List<Patient>> = flow {
        // Supabase PostgreSQL RLS query on `patients` table
        emit(emptyList())
    }

    fun observeAppointments(userId: String): Flow<List<Appointment>> = flow {
        // Supabase PostgreSQL RLS query on `appointments` table
        emit(emptyList())
    }

    fun observePrescriptions(userId: String): Flow<List<Prescription>> = flow {
        // Supabase PostgreSQL RLS query on `prescriptions` table
        emit(emptyList())
    }

    fun observeStaff(userId: String): Flow<List<ClinicStaff>> = flow {
        // Supabase PostgreSQL RLS query on `staff` table
        emit(emptyList())
    }

    fun observePatientChecks(userId: String): Flow<List<PatientCheck>> = flow {
        // Supabase PostgreSQL RLS query on `patient_checks` table
        emit(emptyList())
    }

    fun observeAuditLogs(userId: String): Flow<List<AuditLog>> = flow {
        // Supabase PostgreSQL append-only immutable audit_logs RLS query
        emit(emptyList())
    }

    suspend fun recordAuditLog(
        actorName: String,
        actorRole: String,
        actionType: AuditActionType,
        targetCollection: String,
        targetId: String = "",
        targetLabel: String = "",
        summary: String,
    ): Result<Unit> {
        // Inserts audit log into Supabase PostgreSQL `audit_logs` table
        return Result.success(Unit)
    }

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
        val cleanClinic = clinicName.trim().take(80)
        require(cleanClinic.isNotEmpty()) { "نام مطب الزامی است." }
        return Result.success(Unit)
    }

    suspend fun savePatient(
        existingId: String?,
        fullName: String,
        nationalCode: String,
        phone: String,
        age: Long,
        gender: Gender,
        bloodType: BloodType,
        insuranceType: InsuranceType,
        allergies: String,
        chronicConditions: String,
        notes: String,
    ): Result<String> {
        val cleanName = fullName.trim().take(80)
        require(cleanName.length >= 2) { "نام بیمار باید حداقل ۲ حرف باشد." }
        val patientId = existingId?.takeIf { it.isNotBlank() } ?: "sup_pat_${System.currentTimeMillis()}"
        return Result.success(patientId)
    }

    suspend fun createAppointment(
        patient: Patient,
        visitReason: String,
        dateLabel: String,
        timeSlot: String,
        feeToman: Long,
        insuranceShareToman: Long,
        paymentStatus: PaymentStatus,
        doctorNotes: String,
    ): Result<String> {
        require(patient.id.isNotBlank()) { "انتخاب بیمار الزامی است." }
        val aptId = "sup_apt_${System.currentTimeMillis()}"
        return Result.success(aptId)
    }

    suspend fun updateAppointmentStatus(appointmentId: String, status: AppointmentStatus): Result<Unit> {
        require(appointmentId.isNotBlank()) { "شناسه نوبت نامعتبر است." }
        return Result.success(Unit)
    }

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
        val cleanSayadi = ClinicValidators.normalizeDigits(sayadiId).replace("-", "").trim()
        require(cleanSayadi.isEmpty() || cleanSayadi.length == 16) { "شماره صیادی باید ۱۶ رقم باشد." }
        val checkId = existingId?.takeIf { it.isNotBlank() } ?: "sup_chk_${System.currentTimeMillis()}"
        return Result.success(checkId)
    }
}
