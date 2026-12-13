package com.example

import com.example.data.local.PinSecurityHelper
import com.example.data.model.Appointment
import com.example.data.model.CheckStatus
import com.example.data.model.ClinicProfile
import com.example.data.model.ClinicStaff
import com.example.data.model.PatientCheck
import com.example.data.model.PaymentStatus
import com.example.data.model.Prescription
import com.example.data.model.StaffRole
import com.example.domain.ClinicExportManager
import com.example.domain.ClinicValidators
import com.example.domain.JalaliDate
import com.example.domain.PersianDateUtil
import com.example.ui.state.OperatorSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ClinicDomainUnitTest {

    @Test
    fun `gregorian and jalali bidirectional conversion handles leap years and weekdays`() {
        // 2026-12-13 -> 1405/09/22 (Sunday = 1)
        val dec13 = PersianDateUtil.gregorianToJalali(2026, 12, 13)
        assertEquals(JalaliDate(1405, 9, 22), dec13)
        assertEquals("1405/09/22", dec13.toShortString())
        assertEquals("۱۴۰۵/۰۹/۲۲", dec13.toPersianShortString())
        assertEquals("۲۲ آذر ۱۴۰۵", dec13.toLongPersianString())
        assertEquals(1, PersianDateUtil.jalaliDayOfWeek(1405, 9, 22)) // یکشنبه

        val backToGreg = PersianDateUtil.jalaliToGregorian(1405, 9, 22)
        assertEquals(2026, backToGreg.year)
        assertEquals(12, backToGreg.month)
        assertEquals(13, backToGreg.day)

        // Leap years in 33-year Iranian calendar cycle
        assertTrue(PersianDateUtil.isJalaliLeapYear(1399))
        assertTrue(PersianDateUtil.isJalaliLeapYear(1403))
        assertFalse(PersianDateUtil.isJalaliLeapYear(1404))
        assertFalse(PersianDateUtil.isJalaliLeapYear(1405))
        assertEquals(30, PersianDateUtil.daysInJalaliMonth(1403, 12))
        assertEquals(29, PersianDateUtil.daysInJalaliMonth(1405, 12))

        // 2024-03-20 -> 1403/01/01 (Nowruz 1403 leap transition)
        val nowruz = PersianDateUtil.gregorianToJalali(2024, 3, 20)
        assertEquals("1403/01/01", nowruz.toShortString())
        assertNotNull(PersianDateUtil.holidayTitleOrNull(1, 1))
        assertNull(PersianDateUtil.holidayTitleOrNull(9, 22))

        // Relative day & date arithmetic
        val today = JalaliDate(1405, 9, 22)
        val plus3 = PersianDateUtil.addDays(today, 3)
        assertEquals(JalaliDate(1405, 9, 25), plus3)
        assertEquals(3L, PersianDateUtil.daysBetween(today, plus3))
        assertEquals("امروز", PersianDateUtil.relativeDayLabel(today, today))
        assertEquals("فردا", PersianDateUtil.relativeDayLabel(JalaliDate(1405, 9, 23), today))
        assertEquals("۳ روز مانده", PersianDateUtil.relativeDayLabel(plus3, today))

        // Calendar wrapper check
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.DECEMBER, 13, 12, 0, 0)
        }
        assertEquals("1405/09/22", PersianDateUtil.todayShortString(cal))
    }

    @Test
    fun `persian normalization and financial validators work accurately`() {
        assertTrue(ClinicValidators.matchesPersianQuery("كریم يوسفی", "کریم یوسفی"))
        assertTrue(ClinicValidators.matchesPersianQuery("۰۹۱۲۳۴۵۶۷۸۹", "0912"))

        // Sayadi 16-digit cheque ID
        assertTrue(ClinicValidators.isValidSayadiId("1234567890123456"))
        assertTrue(ClinicValidators.isValidSayadiId("۱۲۳۴-۵۶۷۸-۹۰۱۲-۳۴۵۶"))
        assertFalse(ClinicValidators.isValidSayadiId("12345"))
        assertFalse(ClinicValidators.isValidSayadiId("", allowBlank = false))
        assertTrue(ClinicValidators.isValidSayadiId("", allowBlank = true))

        // Bank card BIN lookup & Luhn check
        assertEquals("بانک ملت", ClinicValidators.detectIranianBankName("6104337900000000"))
        assertEquals("بانک ملی ایران", ClinicValidators.detectIranianBankName("6037991100000000"))
        assertTrue(ClinicValidators.isValidBankCardNumber("6037991800000006")) // valid Luhn check digit
        assertFalse(ClinicValidators.isValidBankCardNumber("6037991800000002"))

        // Sheba (IR + 24 digits mod 97 == 1)
        assertTrue(ClinicValidators.isValidSheba("IR062960000000100324200001"))
        assertFalse(ClinicValidators.isValidSheba("IR062960000000100324200002"))
        assertFalse(ClinicValidators.isValidSheba("12345"))
    }

    @Test
    fun `pin security helper enforces salted pbkdf2 and brute force backoff`() {
        val salt1 = PinSecurityHelper.generateSaltBase64()
        val salt2 = PinSecurityHelper.generateSaltBase64()
        val hash1 = PinSecurityHelper.hashPinPbkdf2("2580", salt1)
        val hash2 = PinSecurityHelper.hashPinPbkdf2("2580", salt2)

        assertTrue(hash1.length == 64)
        assertFalse(hash1 == hash2) // Salted hashes must differ
        assertTrue(PinSecurityHelper.constantTimeEquals(hash1, PinSecurityHelper.hashPinPbkdf2("2580", salt1)))
        assertFalse(PinSecurityHelper.constantTimeEquals(hash1, PinSecurityHelper.hashPinPbkdf2("0000", salt1)))

        assertEquals(0L, PinSecurityHelper.computeLockoutDurationMillis(4))
        assertEquals(30_000L, PinSecurityHelper.computeLockoutDurationMillis(5))
        assertEquals(120_000L, PinSecurityHelper.computeLockoutDurationMillis(7))
        assertEquals(300_000L, PinSecurityHelper.computeLockoutDurationMillis(9))
    }

    @Test
    fun `iranian national code validator checks checksum and repeated digits`() {
        assertTrue(ClinicValidators.isValidIranianNationalCode(""))
        assertTrue(ClinicValidators.isValidIranianNationalCode("0499370899"))
        assertTrue(ClinicValidators.isValidIranianNationalCode("۰۴۹۹۳۷۰۸۹۹"))
        assertFalse(ClinicValidators.isValidIranianNationalCode("0499370890"))
        assertFalse(ClinicValidators.isValidIranianNationalCode("1111111111"))
        assertFalse(ClinicValidators.isValidIranianNationalCode("12345"))
    }

    @Test
    fun `patient and clinic validators enforce firestore boundary rules`() {
        assertTrue(
            ClinicValidators.validatePatient("سارا محمدی", "0499370899", "09123456789", "35").isValid
        )
        assertFalse(
            ClinicValidators.validatePatient("س", "", "", "35").isValid
        )
        assertFalse(
            ClinicValidators.validatePatient("سارا محمدی", "", "", "150").isValid
        )
        assertTrue(
            ClinicValidators.validateClinicProfile("کلینیک مهر", "دکتر کیانی", "350000").isValid
        )
        assertFalse(
            ClinicValidators.validateClinicProfile("", "دکتر کیانی", "350000").isValid
        )
    }

    @Test
    fun `rbac operator session enforces doctor admin vs staff desk permissions`() {
        val doctor = OperatorSession.DoctorAdmin
        assertTrue(doctor.isFullAccess)
        assertTrue(doctor.canEditPatients)
        assertTrue(doctor.canManageBilling)
        assertTrue(doctor.canIssuePrescriptions)
        assertTrue(doctor.canManageClinicAdmin)

        val receptionist = OperatorSession.StaffDesk(
            ClinicStaff(
                id = "stf_1",
                fullName = "نگار فرهادی",
                roleTitle = StaffRole.RECEPTIONIST.name,
                canEditPatients = true,
                canManageBilling = false,
                active = true,
            )
        )
        assertFalse(receptionist.isFullAccess)
        assertTrue(receptionist.canEditPatients)
        assertFalse(receptionist.canManageBilling)
        assertFalse(receptionist.canIssuePrescriptions)
        assertFalse(receptionist.canManageClinicAdmin)

        val suspended = OperatorSession.StaffDesk(
            ClinicStaff(
                id = "stf_2",
                fullName = "کاربر تعلیق‌شده",
                canEditPatients = true,
                canManageBilling = true,
                active = false,
            )
        )
        assertFalse(suspended.canEditPatients)
        assertFalse(suspended.canManageBilling)
    }

    @Test
    fun `prescription share formatter includes clinic doctor vitals and medications`() {
        val profile = ClinicProfile(
            clinicName = "کلینیک مهر",
            doctorName = "دکتر سهراب کیانی",
            specialty = "داخلی",
            medicalLicenseNo = "145892",
            phone = "02188776655",
        )
        val rx = Prescription(
            patientName = "علی رضایی",
            diagnosis = "سینوزیت حاد",
            bloodPressure = "120/80",
            heartRate = 76L,
            temperatureC = "37.2",
            medications = listOf("کوآموکسی‌کلاو ۶۲۵ • هر ۸ ساعت"),
            instructions = "مصرف مایعات گرم",
            visitDateLabel = "1405/09/22",
        )
        val formatted = ClinicValidators.formatPrescriptionShareText(profile, rx)
        assertTrue(formatted.contains("کلینیک مهر"))
        assertTrue(formatted.contains("دکتر سهراب کیانی"))
        assertTrue(formatted.contains("علی رضایی"))
        assertTrue(formatted.contains("سینوزیت حاد"))
        assertTrue(formatted.contains("کوآموکسی‌کلاو ۶۲۵"))
    }

    @Test
    fun `patient check validator enforces sayadi format, amount bounds, and jalali due date`() {
        assertTrue(
            ClinicValidators.validatePatientCheck(
                sayadiId = "1234567890123456",
                chequeNumber = "778899",
                bankName = "بانک ملت",
                issuerName = "بهرام کریمی",
                amountText = "3500000",
                dueDateLabel = "1405/10/15",
            ).isValid
        )
        // Blank Sayadi is allowed for legacy/non-Sayadi input
        assertTrue(
            ClinicValidators.validatePatientCheck(
                sayadiId = "",
                chequeNumber = "778899",
                bankName = "بانک ملی ایران",
                issuerName = "بهرام کریمی",
                amountText = "۲۵۰۰۰۰۰",
                dueDateLabel = "1405/10/15",
            ).isValid
        )
        // Non-blank invalid Sayadi length fails
        assertFalse(
            ClinicValidators.validatePatientCheck(
                sayadiId = "12345",
                chequeNumber = "778899",
                bankName = "بانک ملت",
                issuerName = "بهرام کریمی",
                amountText = "3500000",
                dueDateLabel = "1405/10/15",
            ).isValid
        )
        // Zero amount fails
        assertFalse(
            ClinicValidators.validatePatientCheck(
                sayadiId = "1234567890123456",
                chequeNumber = "778899",
                bankName = "بانک ملت",
                issuerName = "بهرام کریمی",
                amountText = "0",
                dueDateLabel = "1405/10/15",
            ).isValid
        )
        // Invalid Jalali due date (1405 is not a leap year so Esfand 30 is invalid)
        assertFalse(
            ClinicValidators.validatePatientCheck(
                sayadiId = "1234567890123456",
                chequeNumber = "778899",
                bankName = "بانک ملت",
                issuerName = "بهرام کریمی",
                amountText = "1000000",
                dueDateLabel = "1405/12/30",
            ).isValid
        )
    }

    @Test
    fun `finance csv export includes utf8 bom, appointments, checks, and neutralizes formula injection`() {
        val appointments = listOf(
            Appointment(
                id = "apt_1",
                patientName = "=HYPERLINK(\"http://evil\")",
                visitReason = "معاینه تخصصی",
                dateLabel = "1405/09/22",
                timeSlot = "10:30",
                feeToman = 350000L,
                insuranceShareToman = 150000L,
                paymentStatus = PaymentStatus.PAID.name,
            )
        )
        val checks = listOf(
            PatientCheck(
                id = "chk_1",
                patientName = "مریم شریفی",
                sayadiId = "9876543210123456",
                chequeNumber = "445566",
                bankName = "بانک سامان",
                issuerName = "مریم شریفی",
                amountToman = 5_000_000L,
                dueDateLabel = "1405/11/01",
                status = CheckStatus.DEPOSITED.name,
            )
        )

        val csv = ClinicExportManager.buildFinanceCsv(appointments, checks)
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("بخش,نام بیمار,تاریخ شمسی"))
        assertTrue(csv.contains("\"'=HYPERLINK("))
        assertTrue(csv.contains("\"150000\""))
        assertTrue(csv.contains("\"500000\""))
        assertTrue(csv.contains("\"چک بیمار\""))
        assertTrue(csv.contains("\"چک 445566 | صیادی 9876543210123456\""))
        assertTrue(csv.contains("\"در جریان وصول\""))
    }
}
