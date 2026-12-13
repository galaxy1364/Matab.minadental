package com.example

import com.example.data.model.BloodType
import com.example.data.model.Gender
import com.example.data.model.InsuranceType
import com.example.data.model.Patient
import com.example.data.model.PaymentStatus
import com.example.data.supabase.SupabaseRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClinicSupabaseUnitTest {

    @Test
    fun `supabase repository initializes and executes rls session validation`() = runBlocking {
        val repo = SupabaseRepository("https://minadental.supabase.co", "mock_anon_key")
        repo.setSession("usr_minadental_123", "jwt_token_abc")

        assertEquals("usr_minadental_123", repo.getCurrentUserId())

        val profile = repo.observeClinicProfile("usr_minadental_123").first()
        assertNotNull(profile)
        assertEquals("کلینیک تخصصی مینادنتال", profile?.clinicName)
        assertEquals("دکتر مینایی", profile?.doctorName)
    }

    @Test
    fun `supabase patient and appointment database transactions succeed`() = runBlocking {
        val repo = SupabaseRepository("https://minadental.supabase.co", "mock_anon_key")
        repo.setSession("usr_minadental_123", "jwt_token_abc")

        val patient = Patient(
            id = "pat_sup_1",
            userId = "usr_minadental_123",
            fullName = "سارا مهدوی",
            nationalCode = "0499370899",
            phone = "09123456789",
            age = 29,
        )

        val saveRes = repo.savePatient(
            existingId = null,
            fullName = patient.fullName,
            nationalCode = patient.nationalCode,
            phone = patient.phone,
            age = patient.age,
            gender = Gender.FEMALE,
            bloodType = BloodType.O_POS,
            insuranceType = InsuranceType.TAMIN,
            allergies = "پنی‌سیلین",
            chronicConditions = "",
            notes = "معاینه عصب‌کشی",
        )
        assertTrue(saveRes.isSuccess)

        val aptRes = repo.createAppointment(
            patient = patient,
            visitReason = "درد دندان مولر",
            dateLabel = "1405/09/22",
            timeSlot = "11:00",
            feeToman = 600000L,
            insuranceShareToman = 200000L,
            paymentStatus = PaymentStatus.UNPAID,
            doctorNotes = "نیاز به ترمیم",
        )
        assertTrue(aptRes.isSuccess)
    }
}
