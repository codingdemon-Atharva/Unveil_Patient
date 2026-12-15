package com.example.unveilpatient

import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalInformation
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import com.example.unveilpatient.ai.ui.AIInsightsRoute
import com.example.unveilpatient.data.local.ConsentBlackBoxLedger
import com.example.unveilpatient.data.local.ConsentBlackBoxRepository
import com.example.unveilpatient.data.local.PatientDao
import com.example.unveilpatient.data.local.PatientEntity
import com.example.unveilpatient.data.local.UnveilDatabase
import com.example.unveilpatient.data.local.toPatientProfile
import com.example.unveilpatient.data.repository.PatientRepository
import com.example.unveilpatient.data.security.VaultAccessManager
import com.example.unveilpatient.data.security.VaultBackupManager
import com.example.unveilpatient.doctor.ui.DoctorSharingRoute
import com.example.unveilpatient.health.ui.HealthRecordsRoute
import com.example.unveilpatient.issues.ui.HealthIssuesRoute
import com.example.unveilpatient.journal.ui.JournalRoute
import com.example.unveilpatient.ui.components.GroundingBreathPacerCard
import com.example.unveilpatient.ui.theme.UnveilPatientTheme
import com.unveil.core.protocol.MaskingShieldLevel
import com.unveil.core.theme.SanctuaryCard
import com.unveil.core.theme.SanctuaryColors
import com.unveil.core.theme.SanctuaryDivider
import com.unveil.core.theme.sanctuaryTextFieldColors
import com.unveil.core.theme.SanctuaryOutlinedButton
import com.unveil.core.theme.SanctuaryPillBadge
import com.unveil.core.theme.SanctuaryPrimaryButton
import com.unveil.core.theme.SanctuarySectionHeader
import com.unveil.core.theme.SanctuaryTonalCard
import com.unveil.core.theme.sanctuaryFilterChipColors
import com.unveil.core.theme.sanctuarySwitchColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class AppScreen { WELCOME, REGISTRATION, CLINIC_QUESTIONNAIRE, INDEPENDENT_QUESTIONNAIRE, DASHBOARD }
private enum class DashboardSection { HOME, PROFILE, JOURNAL, HEALTH_RECORDS, HEALTH_ISSUES, INSIGHTS, DOCTOR_SHARING, PRIVACY, SETTINGS }

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        setContent { UnveilApp() }
    }
}

@Composable
fun UnveilApp() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()

    var currentScreen by remember { mutableStateOf(AppScreen.WELCOME) }
    var dashboardSection by remember { mutableStateOf(DashboardSection.HOME) }
    var patientRecord by remember { mutableStateOf<PatientEntity?>(null) }
    var repository by remember { mutableStateOf<PatientRepository?>(null) }
    var isLoadingDatabase by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }
    var storageError by remember { mutableStateOf<String?>(null) }
    var patientDao by remember { mutableStateOf<PatientDao?>(null) }
    var isDecoyVaultMode by remember { mutableStateOf(false) }
    var showVaultPinDialog by remember { mutableStateOf(false) }
    var vaultPinInput by remember { mutableStateOf("") }
    var vaultPinError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            val initialized = withContext(Dispatchers.IO) {
                val database = UnveilDatabase.getInstance(context)
                val dao = database.patientDao()
                val repo = PatientRepository(dao)
                Triple(dao, repo, repo.getPatient())
            }
            patientDao = initialized.first
            repository = initialized.second
            patientRecord = initialized.third
            isLoadingDatabase = false
        } catch (error: Exception) {
            storageError = error.message ?: "Unable to open the encrypted patient vault."
            isLoadingDatabase = false
        }
    }

    val submitPatient: (PatientProfile, String) -> Unit = { profile, questionnaireJson ->
        scope.launch {
            val activeRepository = repository
            if (activeRepository == null) {
                storageError = "The database is not ready. Please restart the app and try again."
            } else {
                isSaving = true
                try {
                    val savedRecord = withContext(Dispatchers.IO) {
                        activeRepository.savePatient(profile, questionnaireJson)
                        activeRepository.getPatient()
                    }
                    patientRecord = savedRecord
                    dashboardSection = DashboardSection.HOME
                    currentScreen = AppScreen.DASHBOARD
                } catch (error: Exception) {
                    storageError = error.message ?: "Your information could not be saved. Please try again."
                } finally {
                    isSaving = false
                }
            }
        }
    }

    UnveilPatientTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = SanctuaryColors.WarmCupCream
        ) {
            if (isLoadingDatabase) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(SanctuaryColors.WarmCupCream)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = SanctuaryColors.SirenForestGreen)
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Unlocking your private sanctuary…",
                            style = MaterialTheme.typography.bodyLarge,
                            color = SanctuaryColors.MochaMuted
                        )
                    }
                }
                return@Surface
            }

            if (storageError != null && repository == null) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(SanctuaryColors.WarmCupCream)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Vault could not be opened",
                            style = MaterialTheme.typography.headlineMedium,
                            color = SanctuaryColors.EspressoInk
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            storageError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SanctuaryColors.MochaMuted
                        )
                        Spacer(Modifier.height(18.dp))
                        SanctuaryPrimaryButton(
                            text = "Retry Vault Unlock",
                            onClick = {
                                storageError = null
                                isLoadingDatabase = true
                                scope.launch {
                                    try {
                                        val initialized = withContext(Dispatchers.IO) {
                                            val database = UnveilDatabase.getInstance(context)
                                            val dao = database.patientDao()
                                            val repo = PatientRepository(dao)
                                            Triple(dao, repo, repo.getPatient())
                                        }
                                        patientDao = initialized.first
                                        repository = initialized.second
                                        patientRecord = initialized.third
                                        isLoadingDatabase = false
                                    } catch (error: Exception) {
                                        storageError = error.message ?: "Vault initialization failed."
                                        isLoadingDatabase = false
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                return@Surface
            }

            BackHandler(enabled = currentScreen != AppScreen.WELCOME || dashboardSection != DashboardSection.HOME) {
                when (currentScreen) {
                    AppScreen.DASHBOARD -> {
                        if (dashboardSection != DashboardSection.HOME) {
                            dashboardSection = DashboardSection.HOME
                        } else {
                            currentScreen = AppScreen.WELCOME
                        }
                    }
                    AppScreen.REGISTRATION -> currentScreen = AppScreen.WELCOME
                    AppScreen.CLINIC_QUESTIONNAIRE, AppScreen.INDEPENDENT_QUESTIONNAIRE ->
                        currentScreen = AppScreen.REGISTRATION
                    else -> currentScreen = AppScreen.WELCOME
                }
            }

            val patientProfile = patientRecord?.toPatientProfile()

            if (isDecoyVaultMode) {
                DecoyWellnessDashboardScreen(
                    onLock = {
                        isDecoyVaultMode = false
                        currentScreen = AppScreen.WELCOME
                    }
                )
                return@Surface
            }

            when (currentScreen) {
                AppScreen.WELCOME -> WelcomeScreen {
                    if (VaultAccessManager.isPinConfigured(context)) {
                        vaultPinInput = ""
                        vaultPinError = null
                        showVaultPinDialog = true
                    } else {
                        currentScreen = if (patientRecord == null) AppScreen.REGISTRATION else AppScreen.DASHBOARD
                    }
                }
                AppScreen.REGISTRATION -> RegistrationScreen(
                    onBack = { currentScreen = AppScreen.WELCOME },
                    onClinicSelected = { currentScreen = AppScreen.CLINIC_QUESTIONNAIRE },
                    onIndependentSelected = { currentScreen = AppScreen.INDEPENDENT_QUESTIONNAIRE }
                )
                AppScreen.CLINIC_QUESTIONNAIRE -> ClinicQuestionnaireScreen(
                    onBack = { currentScreen = AppScreen.REGISTRATION },
                    onSubmit = submitPatient
                )
                AppScreen.INDEPENDENT_QUESTIONNAIRE -> IndependentQuestionnaireScreen(
                    onBack = { currentScreen = AppScreen.REGISTRATION },
                    onSubmit = submitPatient
                )
                AppScreen.DASHBOARD -> MainDashboardScreen(
                    profile = patientProfile,
                    patientDao = patientDao,
                    section = dashboardSection,
                    onSectionSelected = { dashboardSection = it },
                    onEditProfile = { currentScreen = AppScreen.REGISTRATION },
                    onSignOut = {
                        dashboardSection = DashboardSection.HOME
                        currentScreen = AppScreen.WELCOME
                    }
                )
            }

            if (showVaultPinDialog) {
                AlertDialog(
                    onDismissRequest = { showVaultPinDialog = false },
                    containerColor = SanctuaryColors.OatMilkWhite,
                    title = {
                        Text(
                            "Unlock Your Sanctuary Vault",
                            color = SanctuaryColors.EspressoInk
                        )
                    },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Enter your Vault PIN to access your encrypted entries.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SanctuaryColors.MochaMuted
                            )
                            OutlinedTextField(
                                value = vaultPinInput,
                                onValueChange = {
                                    vaultPinInput = it
                                    vaultPinError = null
                                },
                                label = { Text("Vault PIN") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                colors = sanctuaryTextFieldColors()
                            )
                            if (vaultPinError != null) {
                                Text(
                                    vaultPinError.orEmpty(),
                                    color = SanctuaryColors.TerracottaAlert,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                when (VaultAccessManager.verifyPin(context, vaultPinInput.trim())) {
                                    VaultAccessManager.UnlockResult.PRIMARY_UNLOCK,
                                    VaultAccessManager.UnlockResult.NO_PIN_CONFIGURED -> {
                                        isDecoyVaultMode = false
                                        showVaultPinDialog = false
                                        vaultPinInput = ""
                                        currentScreen = if (patientRecord == null) {
                                            AppScreen.REGISTRATION
                                        } else {
                                            AppScreen.DASHBOARD
                                        }
                                    }
                                    VaultAccessManager.UnlockResult.DURESS_DECOY_UNLOCK -> {
                                        isDecoyVaultMode = true
                                        showVaultPinDialog = false
                                        vaultPinInput = ""
                                        scope.launch(Dispatchers.IO) {
                                            runCatching {
                                                val ledger = ConsentBlackBoxRepository(
                                                    UnveilDatabase.getInstance(context).consentBlackBoxDao()
                                                )
                                                ledger.appendEvent(
                                                    sessionId = "DECOY-" + (System.currentTimeMillis() % 100_000),
                                                    doctorIdentifier = "LOCAL_VAULT_GATE",
                                                    maskingLevel = 3,
                                                    recordCount = 0,
                                                    trustMatchCode = "0000",
                                                    eventType = ConsentBlackBoxLedger.EVENT_DURESS_TRIGGERED
                                                )
                                            }
                                        }
                                    }
                                    VaultAccessManager.UnlockResult.INVALID_PIN -> {
                                        vaultPinError = "Incorrect Vault PIN. Please try again."
                                    }
                                }
                            }
                        ) {
                            Text("Unlock", color = SanctuaryColors.SirenForestGreen, fontWeight = FontWeight.SemiBold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showVaultPinDialog = false }) {
                            Text("Cancel", color = SanctuaryColors.MochaMuted)
                        }
                    }
                )
            }

            if (isSaving) {
                AlertDialog(
                    onDismissRequest = {},
                    containerColor = SanctuaryColors.OatMilkWhite,
                    title = { Text("Saving to encrypted vault", color = SanctuaryColors.EspressoInk) },
                    text = {
                        Text(
                            "Encrypting with SQLCipher AES-256 on this device only.",
                            color = SanctuaryColors.MochaMuted
                        )
                    },
                    confirmButton = {}
                )
            }

            if (storageError != null && repository != null) {
                AlertDialog(
                    onDismissRequest = { storageError = null },
                    containerColor = SanctuaryColors.OatMilkWhite,
                    title = { Text("Could not save", color = SanctuaryColors.EspressoInk) },
                    text = { Text(storageError.orEmpty(), color = SanctuaryColors.MochaMuted) },
                    confirmButton = {
                        TextButton(onClick = { storageError = null }) {
                            Text("OK", color = SanctuaryColors.SirenForestGreen)
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun WelcomeScreen(onGetStarted: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SanctuaryColors.WarmCupCream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))
        SanctuaryPillBadge(
            text = "100% On-Device · Zero Cloud",
            containerColor = SanctuaryColors.MintWash,
            contentColor = SanctuaryColors.SirenForestGreen,
            icon = Icons.Default.VerifiedUser
        )
        Spacer(Modifier.weight(1f))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp),
            shape = RoundedCornerShape(28.dp),
            color = SanctuaryColors.OatMilkWhite,
            border = androidx.compose.foundation.BorderStroke(1.dp, SanctuaryColors.ParchmentBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.unveil_logo),
                    contentDescription = "Unveil logo",
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(Modifier.height(28.dp))
        Text(
            "Your Private Sanctuary",
            style = MaterialTheme.typography.headlineLarge,
            color = SanctuaryColors.EspressoInk,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Express freely. Mask sensitive names & trauma safely. Share only what helps your doctor heal you.",
            style = MaterialTheme.typography.bodyLarge,
            color = SanctuaryColors.MochaMuted,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.weight(1f))
        SanctuaryPrimaryButton(
            text = "Enter Sanctuary",
            onClick = onGetStarted,
            icon = Icons.AutoMirrored.Filled.ArrowForward,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Only you hold the keys. Nothing ever leaves this device without your biometric push.",
            style = MaterialTheme.typography.labelMedium,
            color = SanctuaryColors.MatchaSage,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
fun RegistrationScreen(
    onBack: () -> Unit,
    onClinicSelected: () -> Unit,
    onIndependentSelected: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SanctuaryColors.WarmCupCream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Go back", tint = SanctuaryColors.EspressoInk)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Let's set up your space.",
            style = MaterialTheme.typography.headlineLarge,
            color = SanctuaryColors.EspressoInk
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Choose how you are joining Unveil today:",
            style = MaterialTheme.typography.bodyLarge,
            color = SanctuaryColors.MochaMuted
        )
        Spacer(Modifier.height(24.dp))

        RegistrationCard(
            title = "I'm at a Clinic",
            subtitle = "Complete a focused intake while preparing to push a masked brief to your doctor.",
            duration = "ABOUT 10 MINUTES",
            accentColor = SanctuaryColors.SirenForestGreen,
            badgeBg = SanctuaryColors.MintWash,
            icon = {
                Icon(
                    Icons.Default.LocalHospital,
                    null,
                    tint = SanctuaryColors.SirenForestGreen,
                    modifier = Modifier.size(28.dp)
                )
            },
            onClick = onClinicSelected
        )

        Spacer(Modifier.height(16.dp))

        RegistrationCard(
            title = "I'm Joining Independently",
            subtitle = "Build a personal private vault, log life events over time, and uncover hidden health patterns.",
            duration = "ABOUT 15–20 MINUTES",
            accentColor = SanctuaryColors.MatchaSage,
            badgeBg = SanctuaryColors.MintWash,
            icon = {
                Icon(
                    Icons.Default.Person,
                    null,
                    tint = SanctuaryColors.MatchaSage,
                    modifier = Modifier.size(28.dp)
                )
            },
            onClick = onIndependentSelected
        )

        Spacer(Modifier.height(24.dp))
        Text(
            "Both routes store everything locally with AES-256 SQLCipher encryption.",
            style = MaterialTheme.typography.bodyMedium,
            color = SanctuaryColors.MochaMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun RegistrationCard(
    title: String,
    subtitle: String,
    duration: String,
    accentColor: Color,
    badgeBg: Color = SanctuaryColors.MintWash,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    SanctuaryCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        borderColor = accentColor.copy(alpha = 0.25f)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(52.dp)
                    .background(badgeBg, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
            Spacer(Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, "Continue", tint = accentColor)
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = SanctuaryColors.EspressoInk)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SanctuaryColors.MochaMuted)
        Spacer(Modifier.height(14.dp))
        SanctuaryPillBadge(
            text = duration,
            containerColor = badgeBg,
            contentColor = accentColor
        )
    }
}

private data class DashboardOption(
    val title: String,
    val description: String,
    val section: DashboardSection,
    val icon: ImageVector,
    val badgeBg: Color,
    val iconTint: Color
)

@Composable
private fun MainDashboardScreen(
    profile: PatientProfile?,
    patientDao: PatientDao?,
    section: DashboardSection,
    onSectionSelected: (DashboardSection) -> Unit,
    onEditProfile: () -> Unit,
    onSignOut: () -> Unit
) {
    val options = remember {
        listOf(
            DashboardOption(
                "My Profile",
                "View personal details",
                DashboardSection.PROFILE,
                Icons.Default.Person,
                SanctuaryColors.MintWash,
                SanctuaryColors.SirenForestGreen
            ),
            DashboardOption(
                "Daily Journal",
                "Express life events freely",
                DashboardSection.JOURNAL,
                Icons.Default.EditNote,
                SanctuaryColors.CaramelWash,
                SanctuaryColors.CaramelWarmth
            ),
            DashboardOption(
                "Health Records",
                "Medications & body history",
                DashboardSection.HEALTH_RECORDS,
                Icons.Default.MedicalInformation,
                SanctuaryColors.MintWash,
                SanctuaryColors.MatchaSage
            ),
            DashboardOption(
                "Health Issues",
                "Track active symptoms",
                DashboardSection.HEALTH_ISSUES,
                Icons.Default.Bolt,
                SanctuaryColors.CaramelWash,
                SanctuaryColors.CaramelWarmth
            ),
            DashboardOption(
                "AI Insights",
                "Masked NPU pattern engine",
                DashboardSection.INSIGHTS,
                Icons.Default.AutoAwesome,
                SanctuaryColors.MintWash,
                SanctuaryColors.SirenForestGreen
            ),
            DashboardOption(
                "Share with Doctor",
                "Scan Clinic QR & push brief",
                DashboardSection.DOCTOR_SHARING,
                Icons.Default.QrCodeScanner,
                SanctuaryColors.MintWash,
                SanctuaryColors.DoctorPineHeader
            ),
            DashboardOption(
                "Privacy & Ledger",
                "Consent & black-box trail",
                DashboardSection.PRIVACY,
                Icons.Default.Lock,
                SanctuaryColors.SecondaryFoam,
                SanctuaryColors.EspressoInk
            ),
            DashboardOption(
                "Sanctuary Settings",
                "Calm breath & vault backup",
                DashboardSection.SETTINGS,
                Icons.Default.Settings,
                SanctuaryColors.SecondaryFoam,
                SanctuaryColors.MochaMuted
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SanctuaryColors.WarmCupCream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        if (section == DashboardSection.HOME) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "UNVEIL SANCTUARY",
                        color = SanctuaryColors.SirenForestGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.8.sp
                    )
                    Text(
                        "Your private space",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SanctuaryColors.EspressoInk
                    )
                }
                SanctuaryPillBadge(
                    text = "Local Vault",
                    containerColor = SanctuaryColors.MintWash,
                    contentColor = SanctuaryColors.MatchaSage,
                    icon = Icons.Default.Shield
                )
            }

            Spacer(Modifier.height(16.dp))

            SanctuaryCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = SanctuaryColors.SirenForestGreen.copy(alpha = 0.25f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "WELCOME BACK",
                        color = SanctuaryColors.SirenForestGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    )
                    SanctuaryPillBadge(
                        text = "Patient-Owned Push",
                        containerColor = SanctuaryColors.CaramelWash,
                        contentColor = SanctuaryColors.CaramelWarmth
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    profile?.name?.ifBlank { "Your Sanctuary" } ?: "Your Sanctuary",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SanctuaryColors.EspressoInk
                )
                Text(
                    "${profile?.registrationType?.ifBlank { "Personal" } ?: "Personal"} vault · ${profile?.age?.takeIf { it > 0 }?.let { "$it yrs" } ?: "Encrypted"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SanctuaryColors.MochaMuted
                )
                Spacer(Modifier.height(10.dp))
                SanctuaryTonalCard(
                    containerColor = SanctuaryColors.SecondaryFoam,
                    contentPadding = 12.dp
                ) {
                    Text(
                        profile?.mainConcern?.ifBlank { "Your private health story stays encrypted here until you decide to share a masked brief." }
                            ?: "Your private health story stays encrypted here until you decide to share a masked brief.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SanctuaryColors.EspressoInk,
                        maxLines = 2
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(
                        onClick = { onSectionSelected(DashboardSection.PROFILE) },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            "Profile details →",
                            color = SanctuaryColors.SirenForestGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    TextButton(
                        onClick = { onSectionSelected(DashboardSection.DOCTOR_SHARING) },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            "Prepare Clinic Share →",
                            color = SanctuaryColors.MatchaSage,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Text(
                "SANCTUARY TOOLS",
                color = SanctuaryColors.MochaMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp
            )
            Spacer(Modifier.height(10.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(options) { option ->
                    SanctuaryCard(
                        onClick = { onSectionSelected(option.section) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp),
                        contentPadding = 14.dp
                    ) {
                        Column(
                            Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(option.badgeBg, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = option.title,
                                    tint = option.iconTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    option.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = SanctuaryColors.EspressoInk
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    option.description,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 11.sp,
                                        lineHeight = 14.sp
                                    ),
                                    color = SanctuaryColors.MochaMuted,
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Note: Sub-routes like JournalRoute/HealthRecords/HealthIssues/Insights/DoctorSharing render their own back bars,
            // while PROFILE / PRIVACY / SETTINGS use the shared top back button here.
            if (section == DashboardSection.PROFILE || section == DashboardSection.PRIVACY || section == DashboardSection.SETTINGS) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSectionSelected(DashboardSection.HOME) }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            "Back to dashboard",
                            tint = SanctuaryColors.EspressoInk
                        )
                    }
                    Text(
                        text = when (section) {
                            DashboardSection.PROFILE -> "My Profile"
                            DashboardSection.PRIVACY -> "Privacy & Black-Box"
                            DashboardSection.SETTINGS -> "Sanctuary Settings"
                            else -> ""
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = SanctuaryColors.EspressoInk
                    )
                }
                Spacer(Modifier.height(6.dp))
            }

            when (section) {
                DashboardSection.PROFILE -> ProfileDetails(profile, onEditProfile)
                DashboardSection.JOURNAL -> JournalRoute(onBack = { onSectionSelected(DashboardSection.HOME) })
                DashboardSection.HEALTH_RECORDS -> HealthRecordsRoute(onBack = { onSectionSelected(DashboardSection.HOME) })
                DashboardSection.HEALTH_ISSUES -> HealthIssuesRoute(onBack = { onSectionSelected(DashboardSection.HOME) })
                DashboardSection.INSIGHTS -> {
                    if (patientDao != null) {
                        val appContext = LocalContext.current.applicationContext
                        val database = remember(appContext) { UnveilDatabase.getInstance(appContext) }
                        AIInsightsRoute(
                            patientDao = patientDao,
                            journalEntryDao = database.journalEntryDao(),
                            healthRecordDao = database.healthRecordDao(),
                            onBack = { onSectionSelected(DashboardSection.HOME) }
                        )
                    } else {
                        PlaceholderSection(
                            "AI Insights",
                            "Your encrypted patient vault is not mounted yet.",
                            "Return home and retry"
                        )
                    }
                }
                DashboardSection.DOCTOR_SHARING -> DoctorSharingRoute(onBack = { onSectionSelected(DashboardSection.HOME) })
                DashboardSection.PRIVACY -> PrivacyAndLedgerSection()
                DashboardSection.SETTINGS -> SettingsSection(onSignOut)
                else -> Unit
            }
        }
    }
}

@Composable
private fun PrivacyAndLedgerSection() {
    val context = LocalContext.current.applicationContext
    val db = remember(context) { UnveilDatabase.getInstance(context) }
    val ledgerRepo = remember(db) { ConsentBlackBoxRepository(db.consentBlackBoxDao()) }
    val ledgerEntries by ledgerRepo.observeLedger().collectAsState(initial = emptyList())

    var defaultShield by remember { mutableStateOf(MaskingShieldLevel.LEVEL_1_CONTEXTUAL_CLINICAL) }
    var decoyVaultConfigured by remember { mutableStateOf(VaultAccessManager.isDuressPinConfigured(context)) }
    var showPinDialog by remember { mutableStateOf(false) }
    var chainValid by remember(ledgerEntries) {
        mutableStateOf(ConsentBlackBoxLedger.verifyChainIntegrity(ledgerEntries.asReversed()))
    }
    var primaryPinInput by remember { mutableStateOf("") }
    var duressPinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SanctuaryCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = SanctuaryColors.MintWash,
            borderColor = SanctuaryColors.SirenForestGreen.copy(alpha = 0.28f)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.VerifiedUser, null, tint = SanctuaryColors.SirenForestGreen)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        "Patient-Owned Push Guarantee",
                        style = MaterialTheme.typography.titleMedium,
                        color = SanctuaryColors.SirenForestGreen
                    )
                    Text(
                        "Doctors can never browse or query your vault. Only briefs you explicitly preview and push over BLE V2 leave your phone.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SanctuaryColors.EspressoInk
                    )
                }
            }
        }

        SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
            SanctuarySectionHeader(
                title = "Default Masking Shield",
                subtitle = "Controls how strictly AI redacts events before clinic preview"
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MaskingShieldLevel.entries.forEach { level ->
                    FilterChip(
                        selected = defaultShield == level,
                        onClick = { defaultShield = level },
                        label = { Text("L${level.level}", fontWeight = FontWeight.SemiBold) },
                        colors = sanctuaryFilterChipColors()
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "${defaultShield.shortTitle}: ${defaultShield.description}",
                style = MaterialTheme.typography.bodyMedium,
                color = SanctuaryColors.MochaMuted
            )
        }

        SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Key,
                            null,
                            tint = SanctuaryColors.CaramelWarmth,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Duress / Decoy Vault PIN",
                            style = MaterialTheme.typography.titleMedium,
                            color = SanctuaryColors.EspressoInk
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (decoyVaultConfigured) {
                            "PBKDF2-SHA256 Primary & Duress PIN active. Coerced unlock shows benign check-in space only."
                        } else {
                            "Configure a separate Duress PIN so coerced unlocks hide your real journal vault."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SanctuaryColors.MochaMuted
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = decoyVaultConfigured,
                    onCheckedChange = { showPinDialog = true },
                    colors = sanctuarySwitchColors()
                )
            }
        }

        SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
            SanctuarySectionHeader(
                title = "Consent Black-Box Audit Trail",
                subtitle = "Tamper-evident SHA-256 hash chain + CRC-16 integrity check",
                trailing = {
                    SanctuaryPillBadge(
                        text = if (chainValid) "Chain Verified" else "Tamper Alert",
                        containerColor = if (chainValid) SanctuaryColors.MintWash else SanctuaryColors.TerracottaWash,
                        contentColor = if (chainValid) SanctuaryColors.MatchaSage else SanctuaryColors.TerracottaAlert
                    )
                }
            )
            Spacer(Modifier.height(12.dp))
            if (ledgerEntries.isEmpty()) {
                SanctuaryTonalCard(containerColor = SanctuaryColors.SecondaryFoam, contentPadding = 14.dp) {
                    Text(
                        "No push or backup events logged yet. Every clinic handshake, Trust Match Code, and OP_EPHEMERAL_WIPED receipt will append immutably here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SanctuaryColors.MochaMuted
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ledgerEntries.take(8).forEach { entry ->
                        SanctuaryTonalCard(containerColor = SanctuaryColors.SecondaryFoam, contentPadding = 12.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    entry.eventType,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SanctuaryColors.SirenForestGreen
                                )
                                Text(
                                    "L${entry.maskingLevel} · ${entry.recordCount} rec · #${entry.trustMatchCode}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SanctuaryColors.EspressoInk
                                )
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "Session ${entry.sessionId} · Hash ${entry.entryHash.take(16)}...",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = SanctuaryColors.MochaMuted
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = SanctuaryColors.OatMilkWhite,
            title = { Text("Configure Vault & Duress PINs", color = SanctuaryColors.EspressoInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = primaryPinInput,
                        onValueChange = { primaryPinInput = it; pinError = null },
                        label = { Text("Primary Vault PIN (min 4 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = sanctuaryTextFieldColors()
                    )
                    OutlinedTextField(
                        value = duressPinInput,
                        onValueChange = { duressPinInput = it; pinError = null },
                        label = { Text("Duress Decoy PIN (distinct, min 4)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = sanctuaryTextFieldColors()
                    )
                    if (pinError != null) {
                        Text(pinError.orEmpty(), color = SanctuaryColors.TerracottaAlert, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        runCatching {
                            VaultAccessManager.configurePins(
                                context,
                                primaryPinInput.trim(),
                                duressPinInput.trim().takeIf { it.isNotEmpty() }
                            )
                        }.onSuccess {
                            decoyVaultConfigured = VaultAccessManager.isDuressPinConfigured(context)
                            primaryPinInput = ""
                            duressPinInput = ""
                            pinError = null
                            showPinDialog = false
                        }.onFailure { err ->
                            pinError = err.message ?: "Invalid PIN combination."
                        }
                    }
                ) {
                    Text("Save PINs", color = SanctuaryColors.SirenForestGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) {
                    Text("Cancel", color = SanctuaryColors.MochaMuted)
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(onSignOut: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var npuEnabled by remember { mutableStateOf(true) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupPassphrase by remember { mutableStateOf("") }
    var backupStatus by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GroundingBreathPacerCard()

        SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Memory,
                            null,
                            tint = SanctuaryColors.SirenForestGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "On-Device NPU Acceleration",
                            style = MaterialTheme.typography.titleMedium,
                            color = SanctuaryColors.EspressoInk
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Prioritize Qualcomm Hexagon NPU (QNN HTP) for local clinical masking & thermal throttling guard.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SanctuaryColors.MochaMuted
                    )
                }
                Spacer(Modifier.width(12.dp))
                Switch(
                    checked = npuEnabled,
                    onCheckedChange = { npuEnabled = it },
                    colors = sanctuarySwitchColors()
                )
            }
        }

        SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
            SanctuarySectionHeader(
                title = "Encrypted Offline Vault Backup",
                subtitle = "Export single-file .unveilvault archive protected by PBKDF2 + AES-256-GCM"
            )
            Spacer(Modifier.height(12.dp))
            SanctuaryOutlinedButton(
                text = "Export Encrypted .unveilvault",
                onClick = { showBackupDialog = true },
                icon = Icons.Default.Lock,
                modifier = Modifier.fillMaxWidth()
            )
            if (backupStatus != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    backupStatus.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = SanctuaryColors.MatchaSage
                )
            }
        }

        SanctuaryPrimaryButton(
            text = "Lock & Return to Welcome",
            onClick = onSignOut,
            containerColor = SanctuaryColors.TerracottaAlert,
            icon = Icons.AutoMirrored.Filled.Logout,
            modifier = Modifier.fillMaxWidth()
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            containerColor = SanctuaryColors.OatMilkWhite,
            title = { Text("Encrypt Offline Backup", color = SanctuaryColors.EspressoInk) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Choose a strong passphrase (min 8 characters). This password is never stored anywhere.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SanctuaryColors.MochaMuted
                    )
                    OutlinedTextField(
                        value = backupPassphrase,
                        onValueChange = { backupPassphrase = it },
                        label = { Text("Backup Passphrase") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        colors = sanctuaryTextFieldColors()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = backupPassphrase.length >= 8,
                    onClick = {
                        val phrase = backupPassphrase
                        backupPassphrase = ""
                        showBackupDialog = false
                        scope.launch {
                            runCatching {
                                withContext(Dispatchers.IO) {
                                    val file = VaultBackupManager.exportEncryptedArchiveToAppStorage(context, phrase)
                                    val db = UnveilDatabase.getInstance(context)
                                    ConsentBlackBoxRepository(db.consentBlackBoxDao()).appendEvent(
                                        sessionId = "BACKUP",
                                        doctorIdentifier = "LOCAL_ARCHIVE",
                                        maskingLevel = 0,
                                        recordCount = 1,
                                        trustMatchCode = "0000",
                                        eventType = ConsentBlackBoxLedger.EVENT_BACKUP_EXPORTED
                                    )
                                    file
                                }
                            }.onSuccess { file ->
                                backupStatus = "Exported encrypted archive (${file.length()} bytes): ${file.name}"
                            }.onFailure { err ->
                                backupStatus = "Backup failed: ${err.message}"
                            }
                        }
                    }
                ) {
                    Text("Export Archive", color = SanctuaryColors.SirenForestGreen, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackupDialog = false }) {
                    Text("Cancel", color = SanctuaryColors.MochaMuted)
                }
            }
        )
    }
}

@Composable
private fun ProfileDetails(profile: PatientProfile?, onEditProfile: () -> Unit) {
    if (profile == null) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("No profile saved yet.", style = MaterialTheme.typography.bodyLarge, color = SanctuaryColors.MochaMuted)
            Spacer(Modifier.height(16.dp))
            SanctuaryPrimaryButton(text = "Create Profile", onClick = onEditProfile)
        }
        return
    }

    val initials = profile.name.trim().splitToSequence(Regex("\\s+"))
        .filter { it.isNotBlank() }
        .take(2)
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifBlank { "U" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp)
    ) {
        SanctuaryCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = SanctuaryColors.SirenForestGreen.copy(alpha = 0.25f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(SanctuaryColors.SirenForestGreen),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        initials,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        profile.name.ifBlank { "Unveil Patient" },
                        style = MaterialTheme.typography.titleLarge,
                        color = SanctuaryColors.EspressoInk
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        listOfNotNull(
                            profile.age.takeIf { it > 0 }?.let { "$it years" },
                            profile.gender.takeIf { it.isNotBlank() }
                        ).joinToString(" · ").ifBlank { "Personal sanctuary profile" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SanctuaryColors.MochaMuted
                    )
                    Spacer(Modifier.height(8.dp))
                    SanctuaryPillBadge(
                        text = profile.registrationType.ifBlank { "Patient" },
                        containerColor = SanctuaryColors.MintWash,
                        contentColor = SanctuaryColors.SirenForestGreen
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        ProfileSectionTitle("PERSONAL DETAILS", "Stored strictly inside your local SQLCipher vault")
        Spacer(Modifier.height(8.dp))
        SanctuaryCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            ProfileInfoRow("Full name", profile.name)
            ProfileInfoRow("Age", profile.age.takeIf { it > 0 }?.toString() ?: "Not provided")
            ProfileInfoRow("Gender", profile.gender)
            ProfileInfoRow("Occupation", profile.occupation)
            ProfileInfoRow("Location", profile.location)
            ProfileInfoRow("Marital status", profile.maritalStatus, showDivider = false)
        }

        Spacer(Modifier.height(18.dp))
        ProfileSectionTitle("HEALTH OVERVIEW", "Your primary concern shared during intake")
        Spacer(Modifier.height(8.dp))
        SanctuaryCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = SanctuaryColors.MatchaSage.copy(alpha = 0.25f)
        ) {
            Text(
                "MAIN CONCERN",
                color = SanctuaryColors.MatchaSage,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                profile.mainConcern.ifBlank { "No main concern added yet." },
                style = MaterialTheme.typography.bodyLarge,
                color = SanctuaryColors.EspressoInk
            )
            if (profile.bodySystems.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text(
                    "AFFECTED BODY SYSTEMS",
                    color = SanctuaryColors.MochaMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Spacer(Modifier.height(8.dp))
                profile.bodySystems.forEach { system ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 6.dp)
                    ) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(SanctuaryColors.MatchaSage)
                        )
                        Spacer(Modifier.width(9.dp))
                        Text(system, style = MaterialTheme.typography.bodyMedium, color = SanctuaryColors.EspressoInk)
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SanctuaryCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SanctuaryColors.MintWash),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CheckCircle, null, tint = SanctuaryColors.SirenForestGreen)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "Vault Registration Active",
                        style = MaterialTheme.typography.titleMedium,
                        color = SanctuaryColors.EspressoInk
                    )
                    Text(
                        "${profile.registrationType.ifBlank { "Patient" }} intake path",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SanctuaryColors.MochaMuted
                    )
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        SanctuaryOutlinedButton(
            text = "Update Intake Profile",
            onClick = onEditProfile,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "Your records stay under your control. Nothing is ever pushed unless you unlock and confirm.",
            style = MaterialTheme.typography.labelMedium,
            color = SanctuaryColors.MochaMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ProfileSectionTitle(title: String, subtitle: String) {
    Column {
        Text(
            title,
            color = SanctuaryColors.SirenForestGreen,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp
        )
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = SanctuaryColors.MochaMuted)
    }
}

@Composable
private fun ProfileInfoRow(label: String, rawValue: String, showDivider: Boolean = true) {
    val value = rawValue.ifBlank { "Not provided" }
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodyMedium,
                color = SanctuaryColors.MochaMuted,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = SanctuaryColors.EspressoInk,
                textAlign = TextAlign.End
            )
        }
        if (showDivider) SanctuaryDivider()
    }
}

@Composable
private fun PlaceholderSection(title: String, description: String, status: String) {
    SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.headlineMedium, color = SanctuaryColors.EspressoInk)
        Spacer(Modifier.height(8.dp))
        Text(description, style = MaterialTheme.typography.bodyLarge, color = SanctuaryColors.MochaMuted)
        Spacer(Modifier.height(16.dp))
        SanctuaryPillBadge(
            text = status,
            containerColor = SanctuaryColors.MintWash,
            contentColor = SanctuaryColors.SirenForestGreen
        )
    }
}

/**
 * Benign calm decoy workspace displayed when a coercion/duress PIN is entered.
 * Real encrypted patient logs remain untouched in SQLCipher and hidden from view.
 */
@Composable
private fun DecoyWellnessDashboardScreen(onLock: () -> Unit) {
    var hydrationCups by remember { mutableStateOf(4) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SanctuaryColors.WarmCupCream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    "DAILY WELLNESS NOTES",
                    color = SanctuaryColors.SirenForestGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
                Text(
                    "Routine Check-In",
                    style = MaterialTheme.typography.headlineMedium,
                    color = SanctuaryColors.EspressoInk
                )
            }
            SanctuaryOutlinedButton(
                text = "Lock",
                onClick = onLock
            )
        }

        SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
            SanctuarySectionHeader(
                title = "Hydration & Rest Goals",
                subtitle = "Everyday gentle wellness habits"
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Water intake logged today: $hydrationCups / 8 glasses",
                style = MaterialTheme.typography.bodyLarge,
                color = SanctuaryColors.EspressoInk
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SanctuaryPrimaryButton(
                    text = "+1 Glass Water",
                    onClick = { hydrationCups = (hydrationCups + 1).coerceAtMost(12) }
                )
                SanctuaryOutlinedButton(
                    text = "Reset",
                    onClick = { hydrationCups = 0 }
                )
            }
        }

        GroundingBreathPacerCard()

        SanctuaryCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                "Recent Habit Summary",
                style = MaterialTheme.typography.titleMedium,
                color = SanctuaryColors.EspressoInk
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "• 7.5 hrs restful sleep target maintained\n• Light 20-minute evening walk completed\n• No pending clinical notes recorded",
                style = MaterialTheme.typography.bodyMedium,
                color = SanctuaryColors.MochaMuted
            )
        }
    }
}
