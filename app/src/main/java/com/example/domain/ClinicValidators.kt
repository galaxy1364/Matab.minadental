package com.example.domain

import com.example.data.model.ClinicProfile
import com.example.data.model.Prescription
import java.math.BigInteger
import java.text.NumberFormat
import java.util.Locale

sealed class ValidationResult {
    data object Valid : ValidationResult()
    data class Invalid(val message: String) : ValidationResult()

    val isValid: Boolean get() = this is Valid
    val errorOrNull: String? get() = (this as? Invalid)?.message
}

object ClinicValidators {

    private val IRANIAN_BANK_BINS: Map<String, String> = mapOf(
        "603799" to "بانک ملی ایران",
        "610433" to "بانک ملت",
        "991975" to "بانک ملت",
        "603769" to "بانک صادرات ایران",
        "627353" to "بانک تجارت",
        "585983" to "بانک تجارت",
        "589210" to "بانک سپه",
        "627381" to "بانک سپه (انصار)",
        "603770" to "بانک کشاورزی",
        "639217" to "بانک کشاورزی",
        "628023" to "بانک مسکن",
        "621986" to "بانک سامان",
        "622106" to "بانک پارسیان",
        "639194" to "بانک پارسیان",
        "502229" to "بانک پاسارگاد",
        "639347" to "بانک پاسارگاد",
        "627412" to "بانک اقتصاد نوین",
        "504706" to "بانک شهر",
        "502806" to "بانک شهر",
        "639346" to "بانک سینا",
        "636214" to "بانک آینده",
        "502938" to "بانک دی",
        "589463" to "بانک رفاه کارگران",
        "504172" to "بانک رسالت",
        "606373" to "بانک قرض‌الحسنه مهر ایران",
        "627760" to "پست بانک ایران",
        "627488" to "بانک کارآفرین",
        "505416" to "بانک گردشگری",
        "505785" to "بانک ایران زمین",
        "585947" to "بانک خاورمیانه",
    )

    fun normalizeDigits(input: String): String = PersianDateUtil.toLatinDigits(input)

    fun toPersianDigits(input: String): String = PersianDateUtil.toPersianDigits(input)

    /**
     * Normalizes Arabic/Persian character variants (ي/ی, ك/ک, ة/ه, ا variants)
     * and converts digits to Latin for consistent search and comparisons.
     */
    fun normalizePersianText(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in normalizeDigits(input).trim().lowercase(Locale.ROOT)) {
            when (ch) {
                'ي', 'ئ' -> sb.append('ی')
                'ك' -> sb.append('ک')
                'ة' -> sb.append('ه')
                'أ', 'إ', 'آ' -> sb.append('ا')
                'ؤ' -> sb.append('و')
                '\u200c' -> sb.append(' ')
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    fun matchesPersianQuery(haystack: String, query: String): Boolean {
        val normQuery = normalizePersianText(query)
        if (normQuery.isEmpty()) return true
        return normalizePersianText(haystack).contains(normQuery)
    }

    fun formatTomanPersian(amount: Long): String {
        val grouped = NumberFormat.getNumberInstance(Locale.US)
            .format(amount)
            .replace(',', '٬')
        return "${toPersianDigits(grouped)} تومان"
    }

    /**
     * Standard 10-digit Iranian National Code (کد ملی) checksum validation.
     * Blank value is allowed since National Code is optional in patient intake.
     */
    fun isValidIranianNationalCode(raw: String): Boolean {
        val code = normalizeDigits(raw).trim()
        if (code.isEmpty()) return true
        if (code.length != 10 || !code.all { it.isDigit() }) return false
        if (code.all { it == code[0] }) return false
        val check = code[9].digitToInt()
        val sum = (0 until 9).sumOf { i -> code[i].digitToInt() * (10 - i) }
        val remainder = sum % 11
        val expected = if (remainder < 2) remainder else 11 - remainder
        return check == expected
    }

    fun isValidPhone(raw: String): Boolean {
        val clean = normalizeDigits(raw).trim()
        if (clean.isEmpty()) return true
        return clean.length in 7..15 && clean.all { it.isDigit() || it == '+' || it == '-' }
    }

    fun isValidJalaliDateString(raw: String): Boolean =
        PersianDateUtil.parseJalaliDate(raw) != null

    /**
     * 16-digit Iranian Sayadi cheque identifier (شناسه صیادی).
     */
    fun isValidSayadiId(raw: String, allowBlank: Boolean = false): Boolean {
        val clean = normalizeDigits(raw).replace("-", "").replace(" ", "").trim()
        if (clean.isEmpty()) return allowBlank
        return clean.length == 16 && clean.all { it.isDigit() }
    }

    /**
     * 16-digit Iranian debit/bank card validation via Luhn algorithm.
     */
    fun isValidBankCardNumber(raw: String): Boolean {
        val digits = normalizeDigits(raw).filter { it.isDigit() }
        if (digits.length != 16) return false
        var sum = 0
        for (i in 0 until 16) {
            var d = digits[i].digitToInt()
            if (i % 2 == 0) {
                d *= 2
                if (d > 9) d -= 9
            }
            sum += d
        }
        return sum % 10 == 0
    }

    fun detectIranianBankName(rawCard: String): String? {
        val digits = normalizeDigits(rawCard).filter { it.isDigit() }
        if (digits.length < 6) return null
        return IRANIAN_BANK_BINS[digits.substring(0, 6)]
    }

    /**
     * Iranian Sheba (IBAN) validation: IR + 24 digits with ISO 7064 mod-97 checksum == 1.
     */
    fun isValidSheba(raw: String): Boolean {
        val clean = normalizeDigits(raw).replace(" ", "").replace("-", "").uppercase(Locale.ROOT)
        if (!clean.startsWith("IR") || clean.length != 26) return false
        val digitsOnly = clean.substring(2)
        if (!digitsOnly.all { it.isDigit() }) return false
        val rearranged = digitsOnly.substring(2) + "1827" + digitsOnly.substring(0, 2)
        val number = rearranged.toBigIntegerOrNull() ?: return false
        return number.mod(BigInteger.valueOf(97L)) == BigInteger.ONE
    }

    fun validatePatient(
        fullName: String,
        nationalCode: String,
        phone: String,
        ageText: String,
    ): ValidationResult {
        val cleanName = fullName.trim()
        if (cleanName.length < 2) return ValidationResult.Invalid("نام بیمار باید حداقل ۲ حرف باشد.")
        if (cleanName.length > 80) return ValidationResult.Invalid("نام بیمار نمی‌تواند بیش از ۸۰ کاراکتر باشد.")
        if (!isValidIranianNationalCode(nationalCode)) {
            return ValidationResult.Invalid("کد ملی واردشده معتبر نیست (۱۰ رقم صحیح یا خالی).")
        }
        if (!isValidPhone(phone)) {
            return ValidationResult.Invalid("شماره تماس معتبر نیست.")
        }
        if (ageText.isNotBlank()) {
            val age = normalizeDigits(ageText).toLongOrNull()
                ?: return ValidationResult.Invalid("سن باید به صورت عدد وارد شود.")
            if (age !in 0L..130L) {
                return ValidationResult.Invalid("سن بیمار باید بین ۰ تا ۱۳۰ سال باشد.")
            }
        }
        return ValidationResult.Valid
    }

    fun validateClinicProfile(
        clinicName: String,
        doctorName: String,
        feeText: String,
    ): ValidationResult {
        if (clinicName.trim().isEmpty()) return ValidationResult.Invalid("نام مطب یا کلینیک الزامی است.")
        if (doctorName.trim().isEmpty()) return ValidationResult.Invalid("نام پزشک یا مدیر مسئول الزامی است.")
        val fee = normalizeDigits(feeText).toLongOrNull()
            ?: return ValidationResult.Invalid("مبلغ تعرفه ویزیت معتبر نیست.")
        if (fee !in 0L..100_000_000L) {
            return ValidationResult.Invalid("مبلغ تعرفه باید بین ۰ تا ۱۰۰,۰۰۰,۰۰۰ تومان باشد.")
        }
        return ValidationResult.Valid
    }

    fun validatePatientCheck(
        sayadiId: String,
        chequeNumber: String,
        bankName: String,
        issuerName: String,
        amountText: String,
        dueDateLabel: String,
    ): ValidationResult {
        if (!isValidSayadiId(sayadiId, allowBlank = true)) {
            return ValidationResult.Invalid("شناسه صیادی باید دقیقاً ۱۶ رقم یا خالی باشد.")
        }
        if (chequeNumber.trim().isEmpty()) {
            return ValidationResult.Invalid("شماره چک الزامی است.")
        }
        if (bankName.trim().length < 2) {
            return ValidationResult.Invalid("نام بانک صادرکننده چک را وارد کنید.")
        }
        if (issuerName.trim().length < 2) {
            return ValidationResult.Invalid("نام صادرکننده / صاحب حساب چک باید حداقل ۲ حرف باشد.")
        }
        val amount = normalizeDigits(amountText).toLongOrNull()
            ?: return ValidationResult.Invalid("مبلغ چک باید به صورت عدد وارد شود.")
        if (amount !in 1L..500_000_000L) {
            return ValidationResult.Invalid("مبلغ چک باید بین ۱ تا ۵۰۰,۰۰۰,۰۰۰ تومان باشد.")
        }
        if (!isValidJalaliDateString(dueDateLabel)) {
            return ValidationResult.Invalid("تاریخ سررسید شمسی معتبر نیست.")
        }
        return ValidationResult.Valid
    }

    fun formatPrescriptionShareText(
        profile: ClinicProfile?,
        rx: Prescription,
    ): String = buildString {
        appendLine("═══ نسخه پزشکی دیجیتال ═══")
        if (profile != null) {
            appendLine("مرکز درمانی: ${profile.clinicName}")
            append("پزشک معالج: ${profile.doctorName}")
            if (profile.specialty.isNotBlank()) append(" (${profile.specialty})")
            appendLine()
            if (profile.medicalLicenseNo.isNotBlank()) {
                appendLine("شماره نظام پزشکی: ${profile.medicalLicenseNo}")
            }
        }
        appendLine("────────────────────────")
        appendLine("نام بیمار: ${rx.patientName}")
        appendLine("تاریخ ویزیت: ${rx.visitDateLabel}")
        appendLine("تشخیص: ${rx.diagnosis}")
        val vitals = buildList {
            if (rx.bloodPressure.isNotBlank()) add("فشار خون: ${rx.bloodPressure}")
            if (rx.heartRate > 0) add("ضربان قلب: ${rx.heartRate}")
            if (rx.temperatureC.isNotBlank()) add("دما: ${rx.temperatureC}°C")
        }
        if (vitals.isNotEmpty()) {
            appendLine("علائم حیاتی: ${vitals.joinToString(" | ")}")
        }
        appendLine("────────────────────────")
        appendLine("اقلام دارویی:")
        rx.medications.forEachIndexed { idx, med ->
            appendLine("${idx + 1}. $med")
        }
        if (rx.instructions.isNotBlank()) {
            appendLine("────────────────────────")
            appendLine("توصیه پزشک: ${rx.instructions}")
        }
        if (profile?.phone?.isNotBlank() == true) {
            appendLine("تلفن مطب: ${profile.phone}")
        }
    }.trim()
}
