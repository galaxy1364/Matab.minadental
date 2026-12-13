package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class Gender(val labelFa: String) {
    MALE("مرد"),
    FEMALE("زن"),
    OTHER("سایر");

    companion object {
        fun fromRaw(raw: String?): Gender =
            entries.firstOrNull { it.name == raw } ?: MALE
    }
}

enum class BloodType(val label: String) {
    A_POS("A+"),
    A_NEG("A-"),
    B_POS("B+"),
    B_NEG("B-"),
    AB_POS("AB+"),
    AB_NEG("AB-"),
    O_POS("O+"),
    O_NEG("O-"),
    UNKNOWN("نامشخص");

    companion object {
        fun fromRaw(raw: String?): BloodType =
            entries.firstOrNull { it.name == raw } ?: UNKNOWN
    }
}

enum class InsuranceType(val labelFa: String) {
    NONE("آزاد (بدون بیمه)"),
    TAMIN("تأمین اجتماعی"),
    SALAMAT("بیمه سلامت"),
    NIROO("نیروهای مسلح"),
    TAKMILI("بیمه تکمیلی"),
    OTHER("سایر بیمه‌ها");

    companion object {
        fun fromRaw(raw: String?): InsuranceType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class AppointmentStatus(val labelFa: String) {
    WAITING("در انتظار"),
    IN_PROGRESS("در حال ویزیت"),
    COMPLETED("تکمیل شده"),
    CANCELLED("لغو شده");

    companion object {
        fun fromRaw(raw: String?): AppointmentStatus =
            entries.firstOrNull { it.name == raw } ?: WAITING
    }
}

enum class PaymentStatus(val labelFa: String) {
    UNPAID("در انتظار پرداخت"),
    PAID("تسویه شده"),
    INSURANCE("بیمه");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: UNPAID
    }
}

enum class StaffRole(val labelFa: String) {
    DOCTOR("پزشک معالج"),
    ADMIN_MANAGER("مدیر کلینیک"),
    RECEPTIONIST("منشی پذیرش"),
    NURSE("پرستار");

    companion object {
        fun fromRaw(raw: String?): StaffRole =
            entries.firstOrNull { it.name == raw } ?: RECEPTIONIST
    }
}

enum class CheckStatus(val labelFa: String) {
    HELD("نزد صندوق"),
    DEPOSITED("در جریان وصول"),
    CLEARED("پاس‌شده"),
    BOUNCED("برگشت‌خورده"),
    RETURNED("عودت به بیمار");

    companion object {
        fun fromRaw(raw: String?): CheckStatus =
            entries.firstOrNull { it.name == raw } ?: HELD
    }
}

enum class AuditActionType(val labelFa: String) {
    CREATE("ثبت جدید"),
    UPDATE("ویرایش"),
    ARCHIVE("بایگانی"),
    RESTORE("بازگردانی"),
    DELETE("حذف دائم"),
    STATUS_CHANGE("تغییر وضعیت"),
    PAYMENT("عملیات مالی"),
    SECURITY("امنیت و دسترسی"),
    EXPORT("خروجی گزارش");

    companion object {
        fun fromRaw(raw: String?): AuditActionType =
            entries.firstOrNull { it.name == raw } ?: UPDATE
    }
}

@Keep
@IgnoreExtraProperties
data class ClinicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val clinicName: String = "",
    val doctorName: String = "",
    val specialty: String = "",
    val medicalLicenseNo: String = "",
    val phone: String = "",
    val address: String = "",
    val defaultVisitFee: Long = 350000L,
    val role: String = "DOCTOR_ADMIN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Patient(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val nationalCode: String = "",
    val phone: String = "",
    val age: Long = 0L,
    val gender: String = Gender.MALE.name,
    val bloodType: String = BloodType.UNKNOWN.name,
    val insuranceType: String = InsuranceType.NONE.name,
    val allergies: String = "",
    val chronicConditions: String = "",
    val notes: String = "",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val safeGender: Gender get() = Gender.fromRaw(gender)
    val safeBloodType: BloodType get() = BloodType.fromRaw(bloodType)
    val safeInsuranceType: InsuranceType get() = InsuranceType.fromRaw(insuranceType)
}

@Keep
@IgnoreExtraProperties
data class Appointment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val visitReason: String = "",
    val dateLabel: String = "",
    val timeSlot: String = "",
    val status: String = AppointmentStatus.WAITING.name,
    val feeToman: Long = 0L,
    val insuranceShareToman: Long = 0L,
    val paymentStatus: String = PaymentStatus.UNPAID.name,
    val doctorNotes: String = "",
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val safeStatus: AppointmentStatus get() = AppointmentStatus.fromRaw(status)
    val safePaymentStatus: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
}

@Keep
@IgnoreExtraProperties
data class Prescription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val diagnosis: String = "",
    val bloodPressure: String = "",
    val heartRate: Long = 72L,
    val temperatureC: String = "",
    val medications: List<String> = emptyList(),
    val instructions: String = "",
    val visitDateLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ClinicStaff(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val roleTitle: String = StaffRole.RECEPTIONIST.name,
    val phone: String = "",
    val canEditPatients: Boolean = false,
    val canManageBilling: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val safeRole: StaffRole get() = StaffRole.fromRaw(roleTitle)
}

@Keep
@IgnoreExtraProperties
data class PatientCheck(
    @DocumentId val id: String = "",
    val userId: String = "",
    val patientId: String = "",
    val patientName: String = "",
    val sayadiId: String = "",
    val chequeNumber: String = "",
    val bankName: String = "",
    val branchName: String = "",
    val issuerName: String = "",
    val amountToman: Long = 0L,
    val dueDateLabel: String = "",
    val status: String = CheckStatus.HELD.name,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val safeStatus: CheckStatus get() = CheckStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val actorName: String = "",
    val actorRole: String = "",
    val actionType: String = AuditActionType.UPDATE.name,
    val targetCollection: String = "",
    val targetId: String = "",
    val targetLabel: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val safeActionType: AuditActionType get() = AuditActionType.fromRaw(actionType)
}
