package com.example.unveilpatient

import com.example.unveilpatient.data.local.PatientDao
import com.example.unveilpatient.ai.ui.AIInsightsRoute
import com.example.unveilpatient.journal.ui.JournalRoute
import com.example.unveilpatient.health.ui.HealthRecordsRoute
import com.example.unveilpatient.doctor.ui.DoctorSharingRoute
import com.example.unveilpatient.issues.ui.HealthIssuesRoute
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.unveilpatient.data.local.PatientEntity
import com.example.unveilpatient.data.local.UnveilDatabase
import com.example.unveilpatient.data.local.toPatientProfile
import com.example.unveilpatient.data.repository.PatientRepository
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF061535)
private val DarkNavy = Color(0xFF030B20)
private val Cyan = Color(0xFF19C8E8)
private val Green = Color(0xFF50E6B0)
private val LightText = Color(0xFFB8C9DD)
private val CardColor = Color(0xFF102647)

private enum class AppScreen { WELCOME, REGISTRATION, CLINIC_QUESTIONNAIRE, INDEPENDENT_QUESTIONNAIRE, DASHBOARD }
private enum class DashboardSection { HOME, PROFILE, JOURNAL, HEALTH_RECORDS, HEALTH_ISSUES, INSIGHTS, DOCTOR_SHARING, PRIVACY, SETTINGS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    var isLoadingDatabase by remember { mutableStateOf(value = true) }
    var isSaving by remember { mutableStateOf(value = false) }
    var storageError by remember { mutableStateOf<String?>(null) }
    var patientDao by remember { mutableStateOf<PatientDao?>(null) }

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
            storageError = error.message ?: "Unable to open the encrypted patient database."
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

    if (isLoadingDatabase) {
        Box(
            Modifier.fillMaxSize().background(DarkNavy),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = Cyan)
                Spacer(Modifier.height(14.dp))
                Text("Opening your private space…", color = LightText)
            }
        }
        return
    }

    if ((storageError != null) && (repository == null)) {
        Box(Modifier.fillMaxSize().background(DarkNavy).padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Storage could not be opened", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text(storageError.orEmpty(), color = LightText, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        storageError = null
                        isLoadingDatabase = true
                        scope.launch {
                            try {
                                val initialized = withContext(Dispatchers.IO) {
                                    val database = UnveilDatabase.getInstance(context)
                                    val repo = PatientRepository(database.patientDao())
                                    repo to repo.getPatient()
                                }
                                repository = initialized.first
                                patientRecord = initialized.second
                                isLoadingDatabase = false
                            } catch (error: Exception) {
                                storageError = error.message ?: "Database initialization failed."
                                isLoadingDatabase = false
                            }
                        }
                    }
                ) {
                    Text("Retry")
                }
            }
        }
        return
    }

    BackHandler(enabled = currentScreen != AppScreen.WELCOME || dashboardSection != DashboardSection.HOME) {
        when (currentScreen) {
            AppScreen.DASHBOARD -> {
                dashboardSection = DashboardSection.HOME
            }
            AppScreen.REGISTRATION -> currentScreen = AppScreen.WELCOME
            AppScreen.CLINIC_QUESTIONNAIRE, AppScreen.INDEPENDENT_QUESTIONNAIRE -> currentScreen = AppScreen.REGISTRATION
            else -> currentScreen = AppScreen.WELCOME
        }
    }

    val patientProfile = patientRecord?.toPatientProfile()

    MaterialTheme {
        when (currentScreen) {
            AppScreen.WELCOME -> WelcomeScreen {
                currentScreen = if (patientRecord == null) AppScreen.REGISTRATION else AppScreen.DASHBOARD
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
            AppScreen.DASHBOARD -> {
                MainDashboardScreen(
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
        }
    }

    if (isSaving) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Saving securely") },
            text = { Text("Your questionnaire is being saved on this device.") },
            confirmButton = {}
        )
    }

    if (storageError != null) {
        AlertDialog(
            onDismissRequest = { storageError = null },
            title = { Text("Could not save") },
            text = { Text(storageError.orEmpty()) },
            confirmButton = { TextButton(onClick = { storageError = null }) { Text("OK") } }
        )
    }
}

@Composable
fun WelcomeScreen(onGetStarted: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DarkNavy, Navy, Color(0xFF071F3C)))).padding(24.dp)) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Spacer(Modifier.weight(1f))
            Image(painterResource(R.drawable.unveil_logo), "Unveil logo", Modifier.fillMaxWidth().height(260.dp))
            Text("Your Private Space", fontSize = 25.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
            Spacer(Modifier.height(12.dp))
            Text("Express freely. Reflect privately. Understand yourself.", fontSize = 15.sp, color = LightText, textAlign = TextAlign.Center, lineHeight = 23.sp)
            Spacer(Modifier.weight(1f))
            Button(onClick = onGetStarted, modifier = Modifier.fillMaxWidth().height(58.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy)) {
                Text("Get Started", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(18.dp))
            Text("Your experiences belong to you.", fontSize = 13.sp, color = Green)
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun RegistrationScreen(onBack: () -> Unit, onClinicSelected: () -> Unit, onIndependentSelected: () -> Unit) {
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DarkNavy, Navy))).padding(horizontal = 22.dp, vertical = 20.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Go back", tint = Color.White) }
        Spacer(Modifier.height(28.dp))
        Text("Let's get started.", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(12.dp))
        Text("How are you joining Unveil today?", fontSize = 17.sp, color = LightText)
        Spacer(Modifier.height(38.dp))
        RegistrationCard(
            title = "I'm at a Clinic",
            subtitle = "Complete a quick questionnaire while waiting for your consultation.",
            duration = "ABOUT 10 MINUTES",
            accentColor = Cyan,
            icon = { Icon(Icons.Default.LocalHospital, null, tint = Cyan, modifier = Modifier.size(34.dp)) },
            onClick = onClinicSelected
        )
        Spacer(Modifier.height(22.dp))
        RegistrationCard(
            title = "I'm Joining Independently",
            subtitle = "Create your personal profile and explore a more detailed questionnaire.",
            duration = "ABOUT 15–20 MINUTES",
            accentColor = Green,
            icon = { Icon(Icons.Default.Person, null, tint = Green, modifier = Modifier.size(34.dp)) },
            onClick = onIndependentSelected
        )
        Spacer(Modifier.weight(1f))
        Text("Both options give you access to your own private space.", color = LightText, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp))
    }
}

@Composable
fun RegistrationCard(title: String, subtitle: String, duration: String, accentColor: Color, icon: @Composable () -> Unit, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick), shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = CardColor), border = BorderStroke(1.dp, accentColor.copy(alpha = .55f))) {
        Column(Modifier.padding(22.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(58.dp).background(accentColor.copy(alpha = .12f), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { icon() }
                Spacer(Modifier.weight(1f)); Icon(Icons.AutoMirrored.Filled.ArrowForward, "Continue", tint = accentColor)
            }
            Spacer(Modifier.height(22.dp))
            Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(10.dp))
            Text(subtitle, fontSize = 14.sp, color = LightText, lineHeight = 21.sp)
            Spacer(Modifier.height(20.dp))
            Surface(shape = RoundedCornerShape(8.dp), color = accentColor.copy(alpha = .12f)) { Text(duration, color = accentColor, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) }
        }
    }
}

private data class DashboardOption(val title: String, val description: String, val section: DashboardSection, val symbol: String)

@Composable
private fun MainDashboardScreen(
    profile: PatientProfile?,
    patientDao: PatientDao?,
    section: DashboardSection,
    onSectionSelected: (DashboardSection) -> Unit,
    onEditProfile: () -> Unit,
    onSignOut: () -> Unit
){
    val options = listOf(
        DashboardOption("My Profile", "View your personal information", DashboardSection.PROFILE, "👤"),
        DashboardOption("Daily Journal", "Record how your day is going", DashboardSection.JOURNAL, "📔"),
        DashboardOption("Health Records", "Review your complaints and history", DashboardSection.HEALTH_RECORDS, "🩺"),
        DashboardOption("My Health Issues", "Track complaints and symptoms", DashboardSection.HEALTH_ISSUES, "⚡"),
        DashboardOption("AI Insights", "Review patterns you choose to analyse", DashboardSection.INSIGHTS, "✦"),
        DashboardOption("Share with Doctor", "Choose what you want to share", DashboardSection.DOCTOR_SHARING, "↗"),
        DashboardOption("Privacy & Consent", "Control your data and permissions", DashboardSection.PRIVACY, "🔒"),
        DashboardOption("Settings", "App preferences and account", DashboardSection.SETTINGS, "⚙")
    )
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DarkNavy, Navy))).padding(horizontal = 20.dp, vertical = 16.dp)) {
        if (section == DashboardSection.HOME) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("UNVEIL", color = Cyan, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
                    Text("Your private space", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                Text("●", color = Green, fontSize = 18.sp)
            }
            Spacer(Modifier.height(22.dp))
            Card(colors = CardDefaults.cardColors(containerColor = CardColor), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, Cyan.copy(alpha = .35f))) {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text("WELCOME", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text(profile?.name ?: "Your Profile", color = Color.White, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Text("${profile?.registrationType ?: "Patient"} profile · ${profile?.age ?: "—"} years", color = LightText, fontSize = 13.sp)
                    Spacer(Modifier.height(12.dp))
                    Text(profile?.mainConcern ?: "Your personal health journey starts here.", color = Color.White, fontSize = 14.sp, maxLines = 2)
                    TextButton(onClick = { onSectionSelected(DashboardSection.PROFILE) }) { Text("View profile details  →", color = Cyan) }
                }
            }
            Spacer(Modifier.height(22.dp))
            Text("YOUR SPACE", color = LightText, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(12.dp))
            LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(options) { option ->
                    Card(Modifier.fillMaxWidth().height(132.dp).clickable { onSectionSelected(option.section) }, colors = CardDefaults.cardColors(containerColor = CardColor), shape = RoundedCornerShape(17.dp), border = BorderStroke(1.dp, Color.White.copy(alpha = .08f))) {
                        Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
                            Text(option.symbol, fontSize = 24.sp)
                            Column {
                                Text(option.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(option.description, color = LightText, fontSize = 11.sp, lineHeight = 15.sp, maxLines = 2)
                            }
                        }
                    }
                }
            }
        } else {
            IconButton(onClick = { onSectionSelected(DashboardSection.HOME) }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to dashboard", tint = Color.White) }
            when (section) {
                DashboardSection.PROFILE -> ProfileDetails(profile, onEditProfile)
                DashboardSection.JOURNAL -> {
                    JournalRoute(
                        onBack = {
                            onSectionSelected(DashboardSection.HOME)
                        }
                    )
                }
                DashboardSection.HEALTH_RECORDS -> {
                    HealthRecordsRoute(
                        onBack = {
                            onSectionSelected(DashboardSection.HOME)
                        }
                    )
                }
                DashboardSection.HEALTH_ISSUES -> {
                    HealthIssuesRoute(
                        onBack = {
                            onSectionSelected(DashboardSection.HOME)
                        }
                    )
                }
                DashboardSection.INSIGHTS -> {
                    if (patientDao != null) {
                        val appContext = LocalContext.current.applicationContext
                        val database = remember(appContext) { UnveilDatabase.getInstance(appContext) }
                        val journalDao = database.journalEntryDao()
                        val healthRecordDao = database.healthRecordDao()
                        AIInsightsRoute(
                            patientDao = patientDao,
                            journalEntryDao = journalDao,
                            healthRecordDao = healthRecordDao,
                            onBack = {
                                onSectionSelected(DashboardSection.HOME)
                            }
                        )
                    } else {
                        PlaceholderSection(
                            "AI Insights",
                            "Your patient database is not available.",
                            "Please try again."
                        )
                    }
                }
                DashboardSection.DOCTOR_SHARING -> {
                    DoctorSharingRoute(
                        onBack = {
                            onSectionSelected(DashboardSection.HOME)
                        }
                    )
                }
                DashboardSection.PRIVACY -> PlaceholderSection("Privacy & Consent", "Manage analysis consent, sharing permissions and your private data controls.", "Review privacy controls")
                DashboardSection.SETTINGS -> SettingsSection(onSignOut)
                else -> Unit
            }
        }
    }
}

@Composable
private fun SettingsSection(onSignOut: () -> Unit) {
    Column {
        PlaceholderSection("Settings", "Manage app preferences and account options.", "Settings controls")
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = onSignOut,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text("Sign Out", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ProfileDetails(profile: PatientProfile?, onEditProfile: () -> Unit) {
    if (profile == null) {
        Column(Modifier.fillMaxWidth().padding(top = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("My Profile", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(18.dp))
            Text("No profile is available yet.", color = LightText)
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
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)
    ) {
        Text("My Profile", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text("Your personal information, in one place.", color = LightText, fontSize = 13.sp)
        Spacer(Modifier.height(20.dp))

        // Profile identity card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = CardColor),
            border = BorderStroke(1.dp, Cyan.copy(alpha = .32f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(68.dp).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Cyan.copy(alpha = .9f), Green.copy(alpha = .8f)))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(initials, color = Navy, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(15.dp))
                Column(Modifier.weight(1f)) {
                    Text(profile.name.ifBlank { "Unveil Patient" }, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(5.dp))
                    Text(
                        listOfNotNull(profile.age.takeIf { it > 0 }?.let { "$it years" }, profile.gender.takeIf { it.isNotBlank() })
                            .joinToString(" · ").ifBlank { "Personal profile" },
                        color = LightText, fontSize = 13.sp
                    )
                    Spacer(Modifier.height(9.dp))
                    Surface(color = Cyan.copy(alpha = .13f), shape = RoundedCornerShape(50)) {
                        Text(
                            profile.registrationType.ifBlank { "Patient" },
                            color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        ProfileSectionTitle("PERSONAL DETAILS", "Your basic profile information")
        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardColor)
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                ProfileInfoRow("Full name", profile.name)
                ProfileInfoRow("Age", profile.age.takeIf { it > 0 }?.toString() ?: "Not provided")
                ProfileInfoRow("Gender", profile.gender)
                ProfileInfoRow("Occupation", profile.occupation)
                ProfileInfoRow("Location", profile.location)
                ProfileInfoRow("Marital status", profile.maritalStatus, showDivider = false)
            }
        }

        Spacer(Modifier.height(20.dp))
        ProfileSectionTitle("HEALTH OVERVIEW", "The concern you shared during registration")
        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardColor),
            border = BorderStroke(1.dp, Green.copy(alpha = .2f))
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("MAIN CONCERN", color = Green, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Spacer(Modifier.height(8.dp))
                Text(profile.mainConcern.ifBlank { "No main concern added yet." }, color = Color.White, fontSize = 15.sp, lineHeight = 22.sp)
                if (profile.bodySystems.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    Text("AFFECTED BODY SYSTEMS", color = LightText, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Spacer(Modifier.height(9.dp))
                    profile.bodySystems.forEach { system ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 7.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(Green))
                            Spacer(Modifier.width(9.dp))
                            Text(system, color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        ProfileSectionTitle("YOUR REGISTRATION", "How you started using Unveil")
        Spacer(Modifier.height(10.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardColor)
        ) {
            Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Cyan.copy(alpha = .12f)), contentAlignment = Alignment.Center) {
                    Text("✓", color = Cyan, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("Registration completed", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text("${profile.registrationType.ifBlank { "Patient" }} route", color = LightText, fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(22.dp))
        OutlinedButton(
            onClick = onEditProfile,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(15.dp),
            border = BorderStroke(1.dp, Cyan.copy(alpha = .7f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Cyan)
        ) {
            Text("Start another registration", fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Your information stays under your control. Nothing is shared with a doctor automatically.",
            color = LightText.copy(alpha = .8f), fontSize = 11.sp, lineHeight = 16.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        )
    }
}

@Composable
private fun ProfileSectionTitle(title: String, subtitle: String) {
    Column {
        Text(title, color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(3.dp))
        Text(subtitle, color = LightText, fontSize = 12.sp)
    }
}

@Composable
private fun ProfileInfoRow(label: String, rawValue: String, showDivider: Boolean = true) {
    val value = rawValue.ifBlank { "Not provided" }
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = LightText, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(12.dp))
            Text(value, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.End)
        }
        if (showDivider) Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = .07f)))
    }
}

@Composable
private fun PlaceholderSection(title: String, description: String, status: String) {
    Text(title, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(14.dp))
    Text(description, color = LightText, fontSize = 15.sp, lineHeight = 23.sp)
    Spacer(Modifier.height(25.dp))
    Card(colors = CardDefaults.cardColors(containerColor = CardColor), shape = RoundedCornerShape(15.dp)) {
        Text(status, color = Cyan, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(18.dp))
    }
}
