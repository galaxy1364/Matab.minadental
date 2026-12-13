package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PinLockManager
import com.example.data.local.PinVerifyResult
import com.example.data.model.Appointment
import com.example.data.model.AppointmentStatus
import com.example.data.model.ClinicProfile
import com.example.data.model.Patient
import com.example.data.model.PaymentStatus
import com.example.data.model.UiState
import com.example.ui.components.PinLockOverlay
import com.example.ui.screens.DashboardScreen
import com.example.ui.state.OperatorSession
import com.example.ui.theme.MedClinicTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `verify clinic app resources and firestore database id`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        val dbId = context.getString(R.string.firestore_database_id)
        assertEquals("مدیریت مطب", appName)
        assertTrue(dbId.isNotBlank())
    }

    @Test
    fun `pin lock manager hashes verifies and disables 4 digit pin`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val manager = PinLockManager(context)

        manager.disablePin()
        assertFalse(manager.checkPin("1234"))

        manager.setPin("2580")
        assertTrue(manager.checkPin("2580"))
        assertFalse(manager.checkPin("0000"))

        manager.disablePin()
        assertFalse(manager.checkPin("2580"))
    }

    @Test
    fun `dashboard screen renders clinic identity and active queue actions`() {
        val profile = ClinicProfile(
            id = "uid_1",
            userId = "uid_1",
            clinicName = "کلینیک تخصصی مهر",
            doctorName = "دکتر سهراب کیانی",
            specialty = "داخلی",
            medicalLicenseNo = "145892",
            defaultVisitFee = 350000L,
        )
        val patients = listOf(
            Patient(id = "pat_1", userId = "uid_1", fullName = "سارا محمدی", age = 32)
        )
        val appointments = listOf(
            Appointment(
                id = "apt_1",
                userId = "uid_1",
                patientId = "pat_1",
                patientName = "سارا محمدی",
                visitReason = "چکاپ فشار خون",
                dateLabel = "1405/09/22",
                timeSlot = "10:30",
                status = AppointmentStatus.WAITING.name,
                feeToman = 350000L,
                paymentStatus = PaymentStatus.UNPAID.name,
            )
        )

        var startedId = ""
        composeTestRule.setContent {
            MedClinicTheme {
                DashboardScreen(
                    operatorSession = OperatorSession.DoctorAdmin,
                    clinicProfileState = UiState.Success(profile),
                    patientsState = UiState.Success(patients),
                    appointmentsState = UiState.Success(appointments),
                    prescriptionsState = UiState.Success(emptyList()),
                    onEditProfile = {},
                    onAddPatient = {},
                    onAddAppointment = {},
                    onAddPrescription = {},
                    onLockScreen = {},
                    onUpdateAppointmentStatus = { id, _ -> startedId = id },
                    onOpenAppointmentsTab = {},
                    onReturnToDoctorAdmin = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_add_patient").assertIsDisplayed()
        composeTestRule.onNodeWithTag("start_visit_apt_1").assertIsDisplayed().performClick()
        assertEquals("apt_1", startedId)
    }

    @Test
    fun `pin lock overlay submits 4 digits via keypad`() {
        var submittedPin = ""
        composeTestRule.setContent {
            MedClinicTheme {
                PinLockOverlay(
                    clinicName = "کلینیک مهر",
                    onVerifyPin = { pin, cb ->
                        submittedPin = pin
                        cb(PinVerifyResult.Success)
                    },
                    onSignOutRequested = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pin_key_2").performClick()
        composeTestRule.onNodeWithTag("pin_key_5").performClick()
        composeTestRule.onNodeWithTag("pin_key_8").performClick()
        composeTestRule.onNodeWithTag("pin_key_0").performClick()
        composeTestRule.waitForIdle()

        assertEquals("2580", submittedPin)
    }
}
