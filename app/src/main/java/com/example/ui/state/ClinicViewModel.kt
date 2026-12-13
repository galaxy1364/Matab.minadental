package com.example.ui.state

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.ClinicRepository
import com.example.data.local.PinLockManager
import com.example.data.local.PinLockState
import com.example.data.local.PinVerifyResult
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
import com.example.data.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface OperatorSession {
    data object DoctorAdmin : OperatorSession
    data class StaffDesk(val staff: ClinicStaff) : OperatorSession

    val isFullAccess: Boolean get() = this is DoctorAdmin
    val canEditPatients: Boolean
        get() = when (this) {
            DoctorAdmin -> true
            is StaffDesk -> staff.active && staff.canEditPatients
        }
    val canManageBilling: Boolean
        get() = when (this) {
            DoctorAdmin -> true
            is StaffDesk -> staff.active && staff.canManageBilling
        }
    val canIssuePrescriptions: Boolean get() = this is DoctorAdmin
    val canManageClinicAdmin: Boolean get() = this is DoctorAdmin
}

class ClinicViewModel(
    private val repository: ClinicRepository,
    private val pinLockManager: PinLockManager,
    private val currentUserId: String,
) : ViewModel() {

    private companion object {
        const val TAG = "ClinicViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val AUTO_LOCK_BACKGROUND_MILLIS = 30_000L
    }

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _isScreenLocked = MutableStateFlow(false)
    val isScreenLocked: StateFlow<Boolean> = _isScreenLocked.asStateFlow()

    private val _operatorSession = MutableStateFlow<OperatorSession>(OperatorSession.DoctorAdmin)
    val operatorSession: StateFlow<OperatorSession> = _operatorSession.asStateFlow()

    private var initialLockEvaluated = false
    private var lastBackgroundedAtMillis: Long = 0L

    val pinLockState: StateFlow<PinLockState> = pinLockManager.lockState
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = PinLockState(),
        )

    init {
        viewModelScope.launch {
            pinLockManager.lockState.collect { state ->
                if (!initialLockEvaluated) {
                    initialLockEvaluated = true
                    if (state.isLockEnabled) {
                        _isScreenLocked.value = true
                    }
                }
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "خطا در دریافت اطلاعات $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading,
            )

    val clinicProfileState: StateFlow<UiState<ClinicProfile?>> =
        repository.observeClinicProfile(currentUserId).toUiStateFlow("پروفایل مطب")

    val patientsState: StateFlow<UiState<List<Patient>>> =
        repository.observePatients(currentUserId).toUiStateFlow("بیماران")

    val appointmentsState: StateFlow<UiState<List<Appointment>>> =
        repository.observeAppointments(currentUserId).toUiStateFlow("نوبت‌ها")

    val prescriptionsState: StateFlow<UiState<List<Prescription>>> =
        repository.observePrescriptions(currentUserId).toUiStateFlow("نسخه‌ها")

    val staffState: StateFlow<UiState<List<ClinicStaff>>> =
        repository.observeStaff(currentUserId).toUiStateFlow("کادر مطب")

    val checksState: StateFlow<UiState<List<PatientCheck>>> =
        repository.observePatientChecks(currentUserId).toUiStateFlow("چک‌های بیماران")

    val auditLogsState: StateFlow<UiState<List<AuditLog>>> =
        repository.observeAuditLogs(currentUserId).toUiStateFlow("گزارش ممیزی")

    private fun actorIdentity(): Pair<String, String> = when (val session = _operatorSession.value) {
        OperatorSession.DoctorAdmin -> {
            val doctorName = (clinicProfileState.value as? UiState.Success)?.data?.doctorName
                ?.takeIf { it.isNotBlank() } ?: "پزشک و مدیر"
            doctorName to "پزشک و مدیر کلینیک"
        }
        is OperatorSession.StaffDesk -> session.staff.fullName to session.staff.safeRole.labelFa
    }

    private suspend fun logAudit(
        actionType: AuditActionType,
        targetCollection: String,
        targetId: String = "",
        targetLabel: String = "",
        summary: String,
    ) {
        val (actorName, actorRole) = actorIdentity()
        repository.recordAuditLog(
            actorName = actorName,
            actorRole = actorRole,
            actionType = actionType,
            targetCollection = targetCollection,
            targetId = targetId,
            targetLabel = targetLabel,
            summary = summary,
        )
    }

    // --- RBAC Operator Session Controls ---

    fun switchToStaffMode(staff: ClinicStaff) {
        if (!staff.active) {
            _events.tryEmit("دسترسی این همکار غیرفعال است.")
            return
        }
        viewModelScope.launch {
            logAudit(
                actionType = AuditActionType.SECURITY,
                targetCollection = "security",
                targetId = staff.id,
                targetLabel = staff.fullName,
                summary = "فعال‌سازی میز کار همکار برای ${staff.fullName} (${staff.safeRole.labelFa})",
            )
            _operatorSession.value = OperatorSession.StaffDesk(staff)
            _events.emit("میز کار روی دسترسی «${staff.fullName}» قرار گرفت.")
        }
    }

    fun returnToDoctorAdminMode(pinAttempt: String?, onResult: (PinVerifyResult) -> Unit) {
        viewModelScope.launch {
            if (!pinLockState.value.isLockEnabled) {
                _operatorSession.value = OperatorSession.DoctorAdmin
                logAudit(
                    actionType = AuditActionType.SECURITY,
                    targetCollection = "security",
                    summary = "بازگشت به دسترسی کامل پزشک و مدیر",
                )
                _events.emit("دسترسی کامل پزشک و مدیر فعال شد.")
                onResult(PinVerifyResult.Success)
                return@launch
            }
            val result = if (pinAttempt == null) {
                PinVerifyResult.WrongPin(5)
            } else {
                pinLockManager.verifyPinWithRateLimit(pinAttempt)
            }
            if (result is PinVerifyResult.Success) {
                _operatorSession.value = OperatorSession.DoctorAdmin
                logAudit(
                    actionType = AuditActionType.SECURITY,
                    targetCollection = "security",
                    summary = "بازگشت به دسترسی کامل پزشک با تأیید رمز امنیتی",
                )
                _events.emit("دسترسی کامل پزشک و مدیر فعال شد.")
            }
            onResult(result)
        }
    }

    // --- Screen Lock & Privacy Controls ---

    fun onAppBackgrounded(nowMillis: Long = System.currentTimeMillis()) {
        lastBackgroundedAtMillis = nowMillis
    }

    fun onAppForegrounded(nowMillis: Long = System.currentTimeMillis()) {
        val bgAt = lastBackgroundedAtMillis
        if (bgAt > 0L && pinLockState.value.isLockEnabled) {
            if (nowMillis - bgAt >= AUTO_LOCK_BACKGROUND_MILLIS) {
                _isScreenLocked.value = true
            }
        }
        lastBackgroundedAtMillis = 0L
    }

    fun lockScreenNow() {
        if (pinLockState.value.isLockEnabled) {
            _isScreenLocked.value = true
        } else {
            _events.tryEmit("ابتدا در بخش مدیریت، رمز ۴ رقمی قفل مطب را فعال کنید.")
        }
    }

    fun unlockWithPin(pin: String, onResult: (PinVerifyResult) -> Unit) {
        viewModelScope.launch {
            val result = pinLockManager.verifyPinWithRateLimit(pin)
            if (result is PinVerifyResult.Success) {
                _isScreenLocked.value = false
            }
            onResult(result)
        }
    }

    fun unlockWithBiometricSucceeded() {
        _isScreenLocked.value = false
        viewModelScope.launch {
            logAudit(
                actionType = AuditActionType.SECURITY,
                targetCollection = "security",
                summary = "باز کردن قفل صفحه مطب با احراز هویت بیومتریک",
            )
        }
    }

    fun configurePin(pin: String) {
        if (!operatorSession.value.canManageClinicAdmin) {
            _events.tryEmit("فقط پزشک و مدیر کلینیک مجاز به تغییر رمز امنیتی هستند.")
            return
        }
        viewModelScope.launch {
            try {
                pinLockManager.setPin(pin)
                logAudit(
                    actionType = AuditActionType.SECURITY,
                    targetCollection = "security",
                    summary = "تنظیم یا تغییر رمز امنیتی ۴ رقمی مطب",
                )
                _events.emit("قفل امنیتی ۴ رقمی مطب با موفقیت ذخیره و فعال شد.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.emit(e.localizedMessage ?: "خطا در تنظیم رمز")
            }
        }
    }

    fun disablePin() {
        if (!operatorSession.value.canManageClinicAdmin) {
            _events.tryEmit("فقط پزشک و مدیر کلینیک مجاز به غیرفعال‌سازی قفل هستند.")
            return
        }
        viewModelScope.launch {
            pinLockManager.disablePin()
            _isScreenLocked.value = false
            logAudit(
                actionType = AuditActionType.SECURITY,
                targetCollection = "security",
                summary = "غیرفعال‌سازی قفل ۴ رقمی مطب",
            )
            _events.emit("قفل امنیتی صفحه غیرفعال شد.")
        }
    }

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        if (!operatorSession.value.canManageClinicAdmin) {
            _events.tryEmit("تنظیم ورود بیومتریک فقط در دسترس پزشک و مدیر است.")
            return
        }
        if (enabled && !pinLockState.value.isLockEnabled) {
            _events.tryEmit("ابتدا رمز ۴ رقمی پشتیبان را فعال کنید.")
            return
        }
        viewModelScope.launch {
            pinLockManager.setBiometricUnlockEnabled(enabled)
            logAudit(
                actionType = AuditActionType.SECURITY,
                targetCollection = "security",
                summary = if (enabled) "فعال‌سازی ورود بیومتریک پزشک" else "غیرفعال‌سازی ورود بیومتریک",
            )
            _events.emit(
                if (enabled) "باز کردن قفل با اثر انگشت / چهره فعال شد."
                else "باز کردن قفل با بیومتریک غیرفعال شد."
            )
        }
    }

    fun setScreenPrivacyEnabled(enabled: Boolean) {
        if (!operatorSession.value.canManageClinicAdmin) {
            _events.tryEmit("تنظیم محافظت صفحه فقط در دسترس پزشک و مدیر است.")
            return
        }
        viewModelScope.launch {
            pinLockManager.setScreenPrivacyEnabled(enabled)
            logAudit(
                actionType = AuditActionType.SECURITY,
                targetCollection = "security",
                summary = if (enabled) "فعال‌سازی منع اسکرین‌شات صفحه" else "غیرفعال‌سازی منع اسکرین‌شات صفحه",
            )
            _events.emit(
                if (enabled) "محافظت از صفحه (منع اسکرین‌شات) فعال شد."
                else "محافظت از صفحه غیرفعال شد."
            )
        }
    }

    fun recordExportAudit(summary: String) {
        viewModelScope.launch {
            logAudit(
                actionType = AuditActionType.EXPORT,
                targetCollection = "checks",
                summary = summary,
            )
        }
    }

    // --- Clinic Profile Mutations ---

    fun saveClinicProfile(
        clinicName: String,
        doctorName: String,
        specialty: String,
        medicalLicenseNo: String,
        phone: String,
        address: String,
        defaultVisitFee: Long,
        isExistingProfile: Boolean,
        onComplete: (Boolean) -> Unit = {},
    ) {
        if (!operatorSession.value.canManageClinicAdmin) {
            _events.tryEmit("تغییر مشخصات مطب فقط در دسترس پزشک و مدیر است.")
            onComplete(false)
            return
        }
        viewModelScope.launch {
            val result = repository.saveClinicProfile(
                clinicName = clinicName,
                doctorName = doctorName,
                specialty = specialty,
                medicalLicenseNo = medicalLicenseNo,
                phone = phone,
                address = address,
                defaultVisitFee = defaultVisitFee,
                isExistingProfile = isExistingProfile,
            )
            result.onSuccess {
                logAudit(
                    actionType = if (isExistingProfile) AuditActionType.UPDATE else AuditActionType.CREATE,
                    targetCollection = "profile",
                    targetLabel = clinicName,
                    summary = if (isExistingProfile) "ویرایش مشخصات مطب ($clinicName)" else "راه‌اندازی پروفایل مطب ($clinicName)",
                )
                _events.emit("مشخصات مطب و پزشک ذخیره شد.")
                onComplete(true)
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "خطا در ذخیره مشخصات مطب")
                onComplete(false)
            }
        }
    }

    // --- Patient Mutations ---

    fun savePatient(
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
        onComplete: (Boolean) -> Unit = {},
    ) {
        if (!operatorSession.value.canEditPatients) {
            _events.tryEmit("شما مجوز ثبت یا ویرایش پرونده بیماران را ندارید.")
            onComplete(false)
            return
        }
        viewModelScope.launch {
            val result = repository.savePatient(
                existingId = existingId,
                fullName = fullName,
                nationalCode = nationalCode,
                phone = phone,
                age = age,
                gender = gender,
                bloodType = bloodType,
                insuranceType = insuranceType,
                allergies = allergies,
                chronicConditions = chronicConditions,
                notes = notes,
            )
            result.onSuccess { docId ->
                logAudit(
                    actionType = if (existingId.isNullOrBlank()) AuditActionType.CREATE else AuditActionType.UPDATE,
                    targetCollection = "patients",
                    targetId = docId,
                    targetLabel = fullName,
                    summary = if (existingId.isNullOrBlank()) "ثبت پرونده جدید بیمار: $fullName" else "ویرایش پرونده بیمار: $fullName",
                )
                _events.emit(if (existingId.isNullOrBlank()) "پرونده بیمار ثبت شد." else "پرونده بیمار به‌روزرسانی شد.")
                onComplete(true)
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "خطا در ذخیره پرونده بیمار")
                onComplete(false)
            }
        }
    }

    fun setPatientArchived(patient: Patient, archived: Boolean) {
        if (!operatorSession.value.canEditPatients) {
            _events.tryEmit("شما مجوز بایگانی یا بازگردانی پرونده بیماران را ندارید.")
            return
        }
        viewModelScope.launch {
            repository.setPatientArchived(patient.id, archived)
                .onSuccess {
                    logAudit(
                        actionType = if (archived) AuditActionType.ARCHIVE else AuditActionType.RESTORE,
                        targetCollection = "patients",
                        targetId = patient.id,
                        targetLabel = patient.fullName,
                        summary = if (archived) "انتقال پرونده ${patient.fullName} به بایگانی" else "بازگردانی پرونده ${patient.fullName} از بایگانی",
                    )
                    _events.emit(
                        if (archived) "پرونده بیمار به بایگانی منتقل شد."
                        else "پرونده بیمار از بایگانی بازیابی شد."
                    )
                }
                .onFailure { _events.emit(it.localizedMessage ?: "خطا در تغییر وضعیت بایگانی بیمار") }
        }
    }

    fun deletePatient(patientId: String) {
        if (!operatorSession.value.isFullAccess) {
            _events.tryEmit("حذف دائم پرونده بیمار فقط با دسترسی پزشک و مدیر مجاز است.")
            return
        }
        viewModelScope.launch {
            repository.deletePatient(patientId)
                .onSuccess {
                    logAudit(
                        actionType = AuditActionType.DELETE,
                        targetCollection = "patients",
                        targetId = patientId,
                        summary = "حذف دائم پرونده بیمار ($patientId)",
                    )
                    _events.emit("پرونده بیمار به‌صورت دائم حذف شد.")
                }
                .onFailure { _events.emit(it.localizedMessage ?: "خطا در حذف بیمار") }
        }
    }

    // --- Appointment Mutations ---

    fun createAppointment(
        patient: Patient,
        visitReason: String,
        dateLabel: String,
        timeSlot: String,
        feeToman: Long,
        insuranceShareToman: Long = 0L,
        paymentStatus: PaymentStatus,
        doctorNotes: String,
        onComplete: (Boolean) -> Unit = {},
    ) {
        viewModelScope.launch {
            val result = repository.createAppointment(
                patient = patient,
                visitReason = visitReason,
                dateLabel = dateLabel,
                timeSlot = timeSlot,
                feeToman = feeToman,
                insuranceShareToman = insuranceShareToman,
                paymentStatus = paymentStatus,
                doctorNotes = doctorNotes,
            )
            result.onSuccess { aptId ->
                logAudit(
                    actionType = AuditActionType.CREATE,
                    targetCollection = "appointments",
                    targetId = aptId,
                    targetLabel = patient.fullName,
                    summary = "ثبت نوبت ویزیت برای ${patient.fullName} در تاریخ $dateLabel ($timeSlot)",
                )
                _events.emit("نوبت جدید برای ${patient.fullName} ثبت شد.")
                onComplete(true)
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "خطا در ثبت نوبت")
                onComplete(false)
            }
        }
    }

    fun updateAppointmentStatus(appointmentId: String, status: AppointmentStatus) {
        viewModelScope.launch {
            repository.updateAppointmentStatus(appointmentId, status)
                .onSuccess {
                    logAudit(
                        actionType = AuditActionType.STATUS_CHANGE,
                        targetCollection = "appointments",
                        targetId = appointmentId,
                        summary = "تغییر وضعیت نوبت به «${status.labelFa}»",
                    )
                    _events.emit("وضعیت نوبت به «${status.labelFa}» تغییر یافت.")
                }
                .onFailure { _events.emit(it.localizedMessage ?: "تغییر وضعیت انجام نشد") }
        }
    }

    fun updateAppointmentPayment(
        appointmentId: String,
        paymentStatus: PaymentStatus,
        feeToman: Long,
        insuranceShareToman: Long? = null,
    ) {
        if (!operatorSession.value.canManageBilling) {
            _events.tryEmit("شما مجوز ثبت تسویه و تغییرات مالی را ندارید.")
            return
        }
        viewModelScope.launch {
            repository.updateAppointmentPayment(appointmentId, paymentStatus, feeToman, insuranceShareToman)
                .onSuccess {
                    logAudit(
                        actionType = AuditActionType.PAYMENT,
                        targetCollection = "appointments",
                        targetId = appointmentId,
                        summary = "ثبت وضعیت مالی نوبت: ${paymentStatus.labelFa} ($feeToman تومان)",
                    )
                    _events.emit("وضعیت مالی به «${paymentStatus.labelFa}» به‌روزرسانی شد.")
                }
                .onFailure { _events.emit(it.localizedMessage ?: "خطا در به‌روزرسانی پرداخت") }
        }
    }

    fun setAppointmentArchived(appointment: Appointment, archived: Boolean) {
        if (!operatorSession.value.canEditPatients && !operatorSession.value.canManageBilling) {
            _events.tryEmit("شما مجوز بایگانی نوبت را ندارید.")
            return
        }
        viewModelScope.launch {
            repository.setAppointmentArchived(appointment.id, archived)
                .onSuccess {
                    logAudit(
                        actionType = if (archived) AuditActionType.ARCHIVE else AuditActionType.RESTORE,
                        targetCollection = "appointments",
                        targetId = appointment.id,
                        targetLabel = appointment.patientName,
                        summary = if (archived) "بایگانی نوبت ${appointment.patientName}" else "بازگردانی نوبت ${appointment.patientName}",
                    )
                    _events.emit(if (archived) "نوبت به بایگانی منتقل شد." else "نوبت از بایگانی بازیابی شد.")
                }
                .onFailure { _events.emit(it.localizedMessage ?: "خطا در بایگانی نوبت") }
        }
    }

    fun deleteAppointment(appointmentId: String) {
        if (!operatorSession.value.isFullAccess) {
            _events.tryEmit("حذف دائم نوبت فقط با دسترسی پزشک و مدیر مجاز است.")
            return
        }
        viewModelScope.launch {
            repository.deleteAppointment(appointmentId)
                .onSuccess {
                    logAudit(
                        actionType = AuditActionType.DELETE,
                        targetCollection = "appointments",
                        targetId = appointmentId,
                        summary = "حذف دائم نوبت ($appointmentId)",
                    )
                    _events.emit("نوبت حذف شد.")
                }
                .onFailure { _events.emit(it.localizedMessage ?: "خطا در حذف نوبت") }
        }
    }

    // --- Prescription Mutations ---

    fun createPrescription(
        patient: Patient,
        diagnosis: String,
        bloodPressure: String,
        heartRate: Long,
        temperatureC: String,
        medications: List<String>,
        instructions: String,
        visitDateLabel: String,
        onComplete: (Boolean) -> Unit = {},
    ) {
        if (!operatorSession.value.canIssuePrescriptions) {
            _events.tryEmit("صدور نسخه پزشکی فقط توسط پزشک معالج مجاز است.")
            onComplete(false)
            return
        }
        viewModelScope.launch {
            val result = repository.createPrescription(
                patient = patient,
                diagnosis = diagnosis,
                bloodPressure = bloodPressure,
                heartRate = heartRate,
                temperatureC = temperatureC,
                medications = medications,
                instructions = instructions,
                visitDateLabel = visitDateLabel,
            )
            result.onSuccess { rxId ->
                logAudit(
                    actionType = AuditActionType.CREATE,
                    targetCollection = "prescriptions",
                    targetId = rxId,
                    targetLabel = patient.fullName,
                    summary = "صدور نسخه برای ${patient.fullName} • تشخیص: $diagnosis",
                )
                _events.emit("نسخه پزشکی برای ${patient.fullName} ثبت و ذخیره شد.")
                onComplete(true)
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "خطا در ثبت نسخه")
                onComplete(false)
            }
        }
    }

    fun deletePrescription(prescriptionId: String) {
        if (!operatorSession.value.canIssuePrescriptions) {
            _events.tryEmit("حذف نسخه فقط توسط پزشک معالج مجاز است.")
            return
        }
        viewModelScope.launch {
            repository.deletePrescription(prescriptionId)
                .onSuccess {
                    logAudit(
                        actionType = AuditActionType.DELETE,
                        targetCollection = "prescriptions",
                        targetId = prescriptionId,
                        summary = "حذف نسخه ($prescriptionId)",
                    )
                    _events.emit("نسخه حذف شد.")
                }
                .onFailure { _events.emit(it.localizedMessage ?: "خطا در حذف نسخه") }
        }
    }

    // --- Staff Mutations ---

    fun saveStaffMember(
        existingId: String?,
        fullName: String,
        roleTitle: StaffRole,
        phone: String,
        canEditPatients: Boolean,
        canManageBilling: Boolean,
        active: Boolean,
        onComplete: (Boolean) -> Unit = {},
    ) {
        if (!operatorSession.value.canManageClinicAdmin) {
            _events.tryEmit("مدیریت کادر مطب فقط در دسترس پزشک و مدیر است.")
            onComplete(false)
            return
        }
        viewModelScope.launch {
            val result = repository.saveStaffMember(
                existingId = existingId,
                fullName = fullName,
                roleTitle = roleTitle,
                phone = phone,
                canEditPatients = canEditPatients,
                canManageBilling = canManageBilling,
                active = active,
            )
            result.onSuccess {
                logAudit(
                    actionType = if (existingId.isNullOrBlank()) AuditActionType.CREATE else AuditActionType.UPDATE,
                    targetCollection = "staff",
                    targetLabel = fullName,
                    summary = if (existingId.isNullOrBlank()) "افزودن همکار جدید: $fullName (${roleTitle.labelFa})" else "به‌روزرسانی دسترسی همکار: $fullName",
                )
                _events.emit("اطلاعات همکار ذخیره شد.")
                onComplete(true)
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "خطا در ذخیره همکار")
                onComplete(false)
            }
        }
    }

    fun toggleStaffActive(staffId: String, active: Boolean) {
        if (!operatorSession.value.canManageClinicAdmin) {
            _events.tryEmit("تغییر دسترسی فقط در دسترس پزشک و مدیر است.")
            return
        }
        viewModelScope.launch {
            repository.toggleStaffActive(staffId, active)
                .onSuccess {
                    logAudit(
                        actionType = AuditActionType.SECURITY,
                        targetCollection = "staff",
                        targetId = staffId,
                        summary = if (active) "فعال‌سازی دسترسی همکار" else "مسدودسازی دسترسی همکار",
                    )
                    _events.emit(if (active) "دسترسی همکار فعال شد." else "دسترسی همکار مسدود شد.")
                }
                .onFailure { _events.emit(it.localizedMessage ?: "خطا در تغییر وضعیت دسترسی") }
        }
    }

    fun deleteStaffMember(staffId: String) {
        if (!operatorSession.value.canManageClinicAdmin) {
            _events.tryEmit("حذف همکار فقط در دسترس پزشک و مدیر است.")
            return
        }
        viewModelScope.launch {
            repository.deleteStaffMember(staffId)
                .onSuccess {
                    logAudit(
                        actionType = AuditActionType.DELETE,
                        targetCollection = "staff",
                        targetId = staffId,
                        summary = "حذف عضو کادر مطب ($staffId)",
                    )
                    _events.emit("همکار از لیست حذف شد.")
                }
                .onFailure { _events.emit(it.localizedMessage ?: "خطا در حذف همکار") }
        }
    }

    // --- Patient Sayadi Cheques Mutations ---

    fun savePatientCheck(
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
        onComplete: (Boolean) -> Unit = {},
    ) {
        if (!operatorSession.value.canManageBilling) {
            _events.tryEmit("شما مجوز ثبت یا ویرایش چک‌های بیماران را ندارید.")
            onComplete(false)
            return
        }
        viewModelScope.launch {
            val result = repository.savePatientCheck(
                existingId = existingId,
                patient = patient,
                sayadiId = sayadiId,
                chequeNumber = chequeNumber,
                bankName = bankName,
                branchName = branchName,
                issuerName = issuerName,
                amountToman = amountToman,
                dueDateLabel = dueDateLabel,
                status = status,
                notes = notes,
            )
            result.onSuccess { chkId ->
                logAudit(
                    actionType = if (existingId.isNullOrBlank()) AuditActionType.PAYMENT else AuditActionType.UPDATE,
                    targetCollection = "checks",
                    targetId = chkId,
                    targetLabel = patient.fullName,
                    summary = "${if (existingId.isNullOrBlank()) "ثبت چک" else "ویرایش چک"} شماره $chequeNumber برای ${patient.fullName} ($amountToman تومان)",
                )
                _events.emit(if (existingId.isNullOrBlank()) "چک بیمار با موفقیت ثبت شد." else "اطلاعات چک به‌روزرسانی شد.")
                onComplete(true)
            }.onFailure { err ->
                _events.emit(err.localizedMessage ?: "خطا در ثبت چک بیمار")
                onComplete(false)
            }
        }
    }

    fun updateCheckStatus(checkId: String, status: CheckStatus) {
        if (!operatorSession.value.canManageBilling) {
            _events.tryEmit("شما مجوز تغییر وضعیت وصول چک را ندارید.")
            return
        }
        viewModelScope.launch {
            repository.updateCheckStatus(checkId, status)
                .onSuccess {
                    logAudit(
                        actionType = AuditActionType.STATUS_CHANGE,
                        targetCollection = "checks",
                        targetId = checkId,
                        summary = "تغییر وضعیت وصول چک به «${status.labelFa}»",
                    )
                    _events.emit("وضعیت چک به «${status.labelFa}» تغییر یافت.")
                }
                .onFailure { _events.emit(it.localizedMessage ?: "خطا در تغییر وضعیت چک") }
        }
    }

    fun deletePatientCheck(checkId: String) {
        if (!operatorSession.value.isFullAccess) {
            _events.tryEmit("حذف چک فقط با دسترسی پزشک و مدیر مجاز است.")
            return
        }
        viewModelScope.launch {
            repository.deletePatientCheck(checkId)
                .onSuccess {
                    logAudit(
                        actionType = AuditActionType.DELETE,
                        targetCollection = "checks",
                        targetId = checkId,
                        summary = "حذف چک بیمار ($checkId)",
                    )
                    _events.emit("چک از فهرست حذف شد.")
                }
                .onFailure { _events.emit(it.localizedMessage ?: "خطا در حذف چک") }
        }
    }
}
