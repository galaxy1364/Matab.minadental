package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.firebase.ClinicRepository
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOutClinic
import com.example.data.local.BiometricUnlockHelper
import com.example.data.local.PinLockManager
import com.example.data.local.PinVerifyResult
import com.example.data.model.CheckStatus
import com.example.data.model.ClinicProfile
import com.example.data.model.ClinicStaff
import com.example.data.model.Patient
import com.example.data.model.PatientCheck
import com.example.data.model.UiState
import com.example.domain.ClinicExportManager
import com.example.domain.ClinicValidators
import com.example.ui.components.PinLockOverlay
import com.example.ui.screens.AddEditPatientDialog
import com.example.ui.screens.AdminManagementScreen
import com.example.ui.screens.AppointmentsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ClinicProfileDialog
import com.example.ui.screens.ClinicalRecordsScreen
import com.example.ui.screens.CreateAppointmentDialog
import com.example.ui.screens.CreateEditCheckDialog
import com.example.ui.screens.CreatePrescriptionDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ElevateToDoctorDialog
import com.example.ui.screens.PatientsScreen
import com.example.ui.screens.PinSetupDialog
import com.example.ui.screens.StaffMemberDialog
import com.example.ui.state.ClinicViewModel
import com.example.ui.theme.MedClinicTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private data class ClinicNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val clinicDestinations = listOf(
    ClinicNavItem("dashboard", "پیشخوان", Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
    ClinicNavItem("patients", "بیماران", Icons.Filled.Groups, Icons.Outlined.Groups),
    ClinicNavItem("appointments", "نوبت‌ها", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    ClinicNavItem("records", "نسخه و مالی", Icons.Filled.Medication, Icons.Outlined.Medication),
    ClinicNavItem("admin", "مدیریت", Icons.Filled.AdminPanelSettings, Icons.Outlined.AdminPanelSettings),
)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MedClinicTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            ClinicWorkspaceShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty().ifBlank { "دکتر" },
                userEmail = user.email,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClinicWorkspaceShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ClinicViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ClinicViewModel(
                    repository = ClinicRepository(db),
                    pinLockManager = PinLockManager(app),
                    currentUserId = currentUserId,
                )
            }
        },
    )

    val clinicProfileState by viewModel.clinicProfileState.collectAsStateWithLifecycle()
    val patientsState by viewModel.patientsState.collectAsStateWithLifecycle()
    val appointmentsState by viewModel.appointmentsState.collectAsStateWithLifecycle()
    val prescriptionsState by viewModel.prescriptionsState.collectAsStateWithLifecycle()
    val checksState by viewModel.checksState.collectAsStateWithLifecycle()
    val staffState by viewModel.staffState.collectAsStateWithLifecycle()
    val auditLogsState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val pinLockState by viewModel.pinLockState.collectAsStateWithLifecycle()
    val isScreenLocked by viewModel.isScreenLocked.collectAsStateWithLifecycle()
    val operatorSession by viewModel.operatorSession.collectAsStateWithLifecycle()
    val biometricAvailable = remember(context) { BiometricUnlockHelper.isBiometricAvailable(context) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> viewModel.onAppBackgrounded()
                Lifecycle.Event.ON_START -> viewModel.onAppForegrounded()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(pinLockState.screenPrivacyEnabled, context) {
        val activity = context.findActivity() ?: return@LaunchedEffect
        if (pinLockState.screenPrivacyEnabled) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val patientsList = (patientsState as? UiState.Success)?.data.orEmpty()
    val activePatientsList = remember(patientsList) { patientsList.filter { !it.archived } }
    val appointmentsList = (appointmentsState as? UiState.Success)?.data.orEmpty()
    val prescriptionsList = (prescriptionsState as? UiState.Success)?.data.orEmpty()
    val checksList = (checksState as? UiState.Success)?.data.orEmpty()
    val profile: ClinicProfile? = (clinicProfileState as? UiState.Success)?.data

    // Dialog states & sub-tab state
    var recordsSelectedTab by remember { mutableIntStateOf(0) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var editingPatient by remember { mutableStateOf<Patient?>(null) }
    var showPatientDialog by remember { mutableStateOf(false) }
    var appointmentPreselectedPatient by remember { mutableStateOf<Patient?>(null) }
    var showAppointmentDialog by remember { mutableStateOf(false) }
    var rxPreselectedPatient by remember { mutableStateOf<Patient?>(null) }
    var showPrescriptionDialog by remember { mutableStateOf(false) }
    var editingCheck by remember { mutableStateOf<PatientCheck?>(null) }
    var checkPreselectedPatient by remember { mutableStateOf<Patient?>(null) }
    var showCheckDialog by remember { mutableStateOf(false) }
    var editingStaff by remember { mutableStateOf<ClinicStaff?>(null) }
    var showStaffDialog by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showElevateDialog by remember { mutableStateOf(false) }

    val handleReturnToDoctorAdmin: () -> Unit = {
        if (pinLockState.isLockEnabled) {
            showElevateDialog = true
        } else {
            viewModel.returnToDoctorAdminMode(null) {}
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "dashboard"

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val currentTitle = clinicDestinations.firstOrNull { it.route == currentRoute }?.label ?: "مدیریت مطب"

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        clinicDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.navigationBars,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    text = if (currentRoute == "dashboard" && profile != null) {
                                        profile.clinicName
                                    } else {
                                        currentTitle
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            actions = {
                                IconButton(
                                    onClick = { viewModel.lockScreenNow() },
                                    modifier = Modifier.testTag("topbar_lock_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = "قفل صفحه مطب",
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background,
                            ),
                        )
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                clinicDestinations.forEach { dest ->
                                    val selected = currentRoute == dest.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label,
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = dest.label,
                                                maxLines = 1,
                                            )
                                        },
                                        modifier = Modifier.testTag("nav_${dest.route}"),
                                    )
                                }
                            }
                        }
                    },
                    floatingActionButton = {
                        when (currentRoute) {
                            "patients" -> if (operatorSession.canEditPatients) {
                                ExtendedFloatingActionButton(
                                    onClick = {
                                        editingPatient = null
                                        showPatientDialog = true
                                    },
                                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                                    text = { Text("بیمار جدید") },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.testTag("fab_add_patient"),
                                )
                            }
                            "appointments" -> ExtendedFloatingActionButton(
                                onClick = {
                                    appointmentPreselectedPatient = null
                                    showAppointmentDialog = true
                                },
                                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                                text = { Text("نوبت جدید") },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.testTag("fab_add_appointment"),
                            )
                            "records" -> if (recordsSelectedTab == 2) {
                                if (operatorSession.canManageBilling) {
                                    ExtendedFloatingActionButton(
                                        onClick = {
                                            editingCheck = null
                                            checkPreselectedPatient = null
                                            showCheckDialog = true
                                        },
                                        icon = { Icon(Icons.Default.Add, contentDescription = null) },
                                        text = { Text("ثبت چک") },
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.testTag("fab_add_check"),
                                    )
                                }
                            } else if (operatorSession.canIssuePrescriptions) {
                                ExtendedFloatingActionButton(
                                    onClick = {
                                        rxPreselectedPatient = null
                                        showPrescriptionDialog = true
                                    },
                                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                                    text = { Text("نسخه جدید") },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.testTag("fab_add_prescription"),
                                )
                            }
                        }
                    },
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = "dashboard",
                            modifier = Modifier.widthIn(max = 1040.dp).fillMaxSize(),
                        ) {
                            composable("dashboard") {
                                DashboardScreen(
                                    operatorSession = operatorSession,
                                    clinicProfileState = clinicProfileState,
                                    patientsState = patientsState,
                                    appointmentsState = appointmentsState,
                                    prescriptionsState = prescriptionsState,
                                    onEditProfile = { showProfileDialog = true },
                                    onAddPatient = {
                                        editingPatient = null
                                        showPatientDialog = true
                                    },
                                    onAddAppointment = {
                                        appointmentPreselectedPatient = null
                                        showAppointmentDialog = true
                                    },
                                    onAddPrescription = {
                                        rxPreselectedPatient = null
                                        showPrescriptionDialog = true
                                    },
                                    onLockScreen = { viewModel.lockScreenNow() },
                                    onUpdateAppointmentStatus = { id, status ->
                                        viewModel.updateAppointmentStatus(id, status)
                                    },
                                    onOpenAppointmentsTab = { navigateToTab("appointments") },
                                    onReturnToDoctorAdmin = handleReturnToDoctorAdmin,
                                )
                            }
                            composable("patients") {
                                PatientsScreen(
                                    patientsState = patientsState,
                                    appointments = appointmentsList,
                                    prescriptions = prescriptionsList,
                                    checks = checksList,
                                    onAddPatient = {
                                        editingPatient = null
                                        showPatientDialog = true
                                    },
                                    onEditPatient = { patient ->
                                        editingPatient = patient
                                        showPatientDialog = true
                                    },
                                    onArchivePatient = { patient ->
                                        viewModel.setPatientArchived(patient, archived = true)
                                    },
                                    onRestorePatient = { patient ->
                                        viewModel.setPatientArchived(patient, archived = false)
                                    },
                                    onDeletePatient = { id -> viewModel.deletePatient(id) },
                                    onBookAppointmentForPatient = { patient ->
                                        appointmentPreselectedPatient = patient
                                        showAppointmentDialog = true
                                    },
                                    onWritePrescriptionForPatient = { patient ->
                                        rxPreselectedPatient = patient
                                        showPrescriptionDialog = true
                                    },
                                    onAddCheckForPatient = { patient ->
                                        editingCheck = null
                                        checkPreselectedPatient = patient
                                        showCheckDialog = true
                                    },
                                )
                            }
                            composable("appointments") {
                                AppointmentsScreen(
                                    appointmentsState = appointmentsState,
                                    onAddAppointment = {
                                        appointmentPreselectedPatient = null
                                        showAppointmentDialog = true
                                    },
                                    onUpdateStatus = { id, status ->
                                        viewModel.updateAppointmentStatus(id, status)
                                    },
                                    onUpdatePayment = { id, payment, fee ->
                                        viewModel.updateAppointmentPayment(id, payment, fee)
                                    },
                                    onArchiveAppointment = { apt ->
                                        viewModel.setAppointmentArchived(apt, archived = true)
                                    },
                                    onRestoreAppointment = { apt ->
                                        viewModel.setAppointmentArchived(apt, archived = false)
                                    },
                                    onDeleteAppointment = { id -> viewModel.deleteAppointment(id) },
                                )
                            }
                            composable("records") {
                                ClinicalRecordsScreen(
                                    selectedTab = recordsSelectedTab,
                                    onSelectTab = { recordsSelectedTab = it },
                                    operatorSession = operatorSession,
                                    prescriptionsState = prescriptionsState,
                                    appointmentsState = appointmentsState,
                                    checksState = checksState,
                                    onAddPrescription = {
                                        rxPreselectedPatient = null
                                        showPrescriptionDialog = true
                                    },
                                    onSharePrescription = { rx ->
                                        val shareText = ClinicValidators.formatPrescriptionShareText(profile, rx)
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "نسخه پزشکی ${rx.patientName}")
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "ارسال متن نسخه"))
                                    },
                                    onPrintPrescription = { rx ->
                                        ClinicExportManager.printPrescription(context, profile, rx)
                                            .onSuccess {
                                                viewModel.recordExportAudit("چاپ PDF نسخه برای ${rx.patientName}")
                                            }
                                            .onFailure { err ->
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        err.localizedMessage ?: "خطا در آماده‌سازی چاپ PDF نسخه"
                                                    )
                                                }
                                            }
                                    },
                                    onDeletePrescription = { id -> viewModel.deletePrescription(id) },
                                    onUpdateAppointmentPayment = { id, payment, fee ->
                                        viewModel.updateAppointmentPayment(id, payment, fee)
                                    },
                                    onExportFinanceCsv = {
                                        ClinicExportManager.shareFinanceCsv(context, appointmentsList, checksList)
                                            .onSuccess {
                                                viewModel.recordExportAudit("دریافت خروجی اکسل CSV صندوق و چک‌ها")
                                            }
                                            .onFailure { err ->
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(
                                                        err.localizedMessage ?: "خطا در تولید فایل خروجی CSV"
                                                    )
                                                }
                                            }
                                    },
                                    onAddCheck = {
                                        editingCheck = null
                                        checkPreselectedPatient = null
                                        showCheckDialog = true
                                    },
                                    onEditCheck = { chk ->
                                        editingCheck = chk
                                        checkPreselectedPatient = null
                                        showCheckDialog = true
                                    },
                                    onUpdateCheckStatus = { id, status ->
                                        viewModel.updateCheckStatus(id, status)
                                    },
                                    onDeleteCheck = { id -> viewModel.deletePatientCheck(id) },
                                )
                            }
                            composable("admin") {
                                AdminManagementScreen(
                                    operatorSession = operatorSession,
                                    userEmail = userEmail,
                                    clinicProfileState = clinicProfileState,
                                    staffState = staffState,
                                    auditLogsState = auditLogsState,
                                    pinLockState = pinLockState,
                                    biometricAvailable = biometricAvailable,
                                    onEditProfile = { showProfileDialog = true },
                                    onOpenPinSetup = { showPinSetupDialog = true },
                                    onDisablePin = { viewModel.disablePin() },
                                    onLockNow = { viewModel.lockScreenNow() },
                                    onToggleBiometric = { enabled ->
                                        viewModel.setBiometricUnlockEnabled(enabled)
                                    },
                                    onToggleScreenPrivacy = { enabled ->
                                        viewModel.setScreenPrivacyEnabled(enabled)
                                    },
                                    onAddStaff = {
                                        editingStaff = null
                                        showStaffDialog = true
                                    },
                                    onEditStaff = { member ->
                                        editingStaff = member
                                        showStaffDialog = true
                                    },
                                    onSwitchToStaffMode = { member ->
                                        viewModel.switchToStaffMode(member)
                                    },
                                    onReturnToDoctorAdmin = handleReturnToDoctorAdmin,
                                    onToggleStaffActive = { id, active ->
                                        viewModel.toggleStaffActive(id, active)
                                    },
                                    onDeleteStaff = { id -> viewModel.deleteStaffMember(id) },
                                    onSignOut = { signOutClinic(credentialManager, scope) },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isScreenLocked) {
            PinLockOverlay(
                clinicName = profile?.clinicName.orEmpty(),
                lockoutUntilEpochMillis = pinLockState.lockoutUntilEpochMillis,
                showBiometricButton = biometricAvailable && pinLockState.biometricUnlockEnabled,
                onBiometricUnlock = {
                    BiometricUnlockHelper.authenticate(
                        context = context,
                        onSuccess = { viewModel.unlockWithBiometricSucceeded() },
                        onError = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        },
                    )
                },
                onVerifyPin = { pin, cb -> viewModel.unlockWithPin(pin, cb) },
                onSignOutRequested = { signOutClinic(credentialManager, scope) },
            )
        }
    }

    // Modal Dialogs
    if (showProfileDialog) {
        ClinicProfileDialog(
            initial = profile,
            defaultDoctorName = userDisplayName,
            onDismiss = { showProfileDialog = false },
            onSave = { clinicName, doctorName, specialty, licenseNo, phone, address, fee ->
                viewModel.saveClinicProfile(
                    clinicName = clinicName,
                    doctorName = doctorName,
                    specialty = specialty,
                    medicalLicenseNo = licenseNo,
                    phone = phone,
                    address = address,
                    defaultVisitFee = fee,
                    isExistingProfile = profile != null,
                ) { ok -> if (ok) showProfileDialog = false }
            },
        )
    }

    if (showPatientDialog) {
        AddEditPatientDialog(
            initial = editingPatient,
            onDismiss = { showPatientDialog = false },
            onSave = { fullName, nationalCode, phone, age, gender, bloodType, insuranceType, allergies, chronic, notes ->
                viewModel.savePatient(
                    existingId = editingPatient?.id,
                    fullName = fullName,
                    nationalCode = nationalCode,
                    phone = phone,
                    age = age,
                    gender = gender,
                    bloodType = bloodType,
                    insuranceType = insuranceType,
                    allergies = allergies,
                    chronicConditions = chronic,
                    notes = notes,
                ) { ok -> if (ok) showPatientDialog = false }
            },
        )
    }

    if (showAppointmentDialog) {
        CreateAppointmentDialog(
            patients = activePatientsList,
            preselectedPatient = appointmentPreselectedPatient,
            defaultFee = profile?.defaultVisitFee ?: 350000L,
            onDismiss = { showAppointmentDialog = false },
            onSave = { patient, reason, dateLabel, timeSlot, fee, insuranceShare, payment, notes ->
                viewModel.createAppointment(
                    patient = patient,
                    visitReason = reason,
                    dateLabel = dateLabel,
                    timeSlot = timeSlot,
                    feeToman = fee,
                    insuranceShareToman = insuranceShare,
                    paymentStatus = payment,
                    doctorNotes = notes,
                ) { ok -> if (ok) showAppointmentDialog = false }
            },
        )
    }

    if (showCheckDialog) {
        CreateEditCheckDialog(
            initial = editingCheck,
            patients = activePatientsList,
            preselectedPatient = checkPreselectedPatient,
            onDismiss = { showCheckDialog = false },
            onSave = { patient, sayadiId, chequeNumber, bankName, branchName, issuerName, amountToman, dueDateLabel, status, notes ->
                viewModel.savePatientCheck(
                    existingId = editingCheck?.id,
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
                ) { ok -> if (ok) showCheckDialog = false }
            },
        )
    }

    if (showPrescriptionDialog) {
        CreatePrescriptionDialog(
            patients = activePatientsList,
            preselectedPatient = rxPreselectedPatient,
            onDismiss = { showPrescriptionDialog = false },
            onSave = { patient, diagnosis, bp, hr, temp, meds, instructions, visitDate ->
                viewModel.createPrescription(
                    patient = patient,
                    diagnosis = diagnosis,
                    bloodPressure = bp,
                    heartRate = hr,
                    temperatureC = temp,
                    medications = meds,
                    instructions = instructions,
                    visitDateLabel = visitDate,
                ) { ok -> if (ok) showPrescriptionDialog = false }
            },
        )
    }

    if (showStaffDialog) {
        StaffMemberDialog(
            initial = editingStaff,
            onDismiss = { showStaffDialog = false },
            onSave = { fullName, role, phone, canEditPatients, canManageBilling, active ->
                viewModel.saveStaffMember(
                    existingId = editingStaff?.id,
                    fullName = fullName,
                    roleTitle = role,
                    phone = phone,
                    canEditPatients = canEditPatients,
                    canManageBilling = canManageBilling,
                    active = active,
                ) { ok -> if (ok) showStaffDialog = false }
            },
        )
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            onDismiss = { showPinSetupDialog = false },
            onSavePin = { pin ->
                viewModel.configurePin(pin)
                showPinSetupDialog = false
            },
        )
    }

    if (showElevateDialog) {
        ElevateToDoctorDialog(
            onDismiss = { showElevateDialog = false },
            onVerifyPin = { pin, cb ->
                viewModel.returnToDoctorAdminMode(pin) { result ->
                    if (result is PinVerifyResult.Success) showElevateDialog = false
                    cb(result)
                }
            },
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
