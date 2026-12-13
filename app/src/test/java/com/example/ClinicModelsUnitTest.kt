package com.example

import com.example.data.model.Appointment
import com.example.data.model.AppointmentStatus
import com.example.data.model.AuditActionType
import com.example.data.model.AuditLog
import com.example.data.model.BloodType
import com.example.data.model.CheckStatus
import com.example.data.model.ClinicStaff
import com.example.data.model.Gender
import com.example.data.model.InsuranceType
import com.example.data.model.Patient
import com.example.data.model.PatientCheck
import com.example.data.model.PaymentStatus
import com.example.data.model.StaffRole
import com.example.ui.components.formatToman
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClinicModelsUnitTest {

    @Test
    fun `enums safely fall back on unknown schema values`() {
        assertEquals(Gender.MALE, Gender.fromRaw("UNEXPECTED"))
        assertEquals(BloodType.UNKNOWN, BloodType.fromRaw(null))
        assertEquals(InsuranceType.NONE, InsuranceType.fromRaw("LEGACY_INS"))
        assertEquals(AppointmentStatus.WAITING, AppointmentStatus.fromRaw("LEGACY"))
        assertEquals(PaymentStatus.UNPAID, PaymentStatus.fromRaw(""))
        assertEquals(StaffRole.RECEPTIONIST, StaffRole.fromRaw("UNKNOWN_ROLE"))
        assertEquals(CheckStatus.HELD, CheckStatus.fromRaw("INVALID_STATUS"))
        assertEquals(AuditActionType.UPDATE, AuditActionType.fromRaw("UNKNOWN_AUDIT"))
        assertEquals(AuditActionType.ARCHIVE, AuditActionType.fromRaw("ARCHIVE"))
    }

    @Test
    fun `models expose safe typed accessors and default no-arg values`() {
        val patient = Patient(
            fullName = "علی رضایی",
            gender = "FEMALE",
            bloodType = "O_POS",
            insuranceType = "TAMIN",
        )
        assertEquals(Gender.FEMALE, patient.safeGender)
        assertEquals(BloodType.O_POS, patient.safeBloodType)
        assertEquals(InsuranceType.TAMIN, patient.safeInsuranceType)
        assertFalse(patient.archived)

        val appointment = Appointment(
            status = "COMPLETED",
            paymentStatus = "PAID",
            feeToman = 350000L,
            insuranceShareToman = 120000L,
            archived = true,
        )
        assertEquals(AppointmentStatus.COMPLETED, appointment.safeStatus)
        assertEquals(PaymentStatus.PAID, appointment.safePaymentStatus)
        assertEquals(120000L, appointment.insuranceShareToman)
        assertTrue(appointment.archived)

        val staff = ClinicStaff(roleTitle = "ADMIN_MANAGER")
        assertEquals(StaffRole.ADMIN_MANAGER, staff.safeRole)

        val check = PatientCheck(status = "CLEARED", amountToman = 2_500_000L)
        assertEquals(CheckStatus.CLEARED, check.safeStatus)
        assertEquals(2_500_000L, check.amountToman)

        val audit = AuditLog(
            actorName = "دکتر سهراب کیانی",
            actorRole = "پزشک و مدیر کلینیک",
            actionType = "EXPORT",
            summary = "چاپ PDF نسخه",
        )
        assertEquals(AuditActionType.EXPORT, audit.safeActionType)
        assertEquals("چاپ PDF نسخه", audit.summary)
    }

    @Test
    fun `toman formatter formats currency cleanly in persian`() {
        assertEquals("۳۵۰٬۰۰۰ تومان", formatToman(350000L))
        assertEquals("۰ تومان", formatToman(0L))
    }
}
