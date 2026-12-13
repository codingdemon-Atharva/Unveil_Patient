package com.example.unveilpatient

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF061535)
private val DarkNavy = Color(0xFF030B20)
private val Cyan = Color(0xFF19C8E8)
private val Green = Color(0xFF50E6B0)
private val LightText = Color(0xFFB8C9DD)

private enum class AppScreen {
    WELCOME,
    REGISTRATION,
    CLINIC_QUESTIONNAIRE,
    INDEPENDENT_QUESTIONNAIRE,
    CLINIC_FORM,
    CLINIC_COMPLAINTS,
    CLINIC_PAIN_LOCATION
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { UnveilApp() }
    }
}

@Composable
fun UnveilApp() {
    var currentScreen by remember { mutableStateOf(AppScreen.WELCOME) }

    BackHandler(enabled = currentScreen != AppScreen.WELCOME) {
        currentScreen = when (currentScreen) {
            AppScreen.REGISTRATION -> AppScreen.WELCOME
            AppScreen.CLINIC_QUESTIONNAIRE,
            AppScreen.INDEPENDENT_QUESTIONNAIRE -> AppScreen.REGISTRATION
            AppScreen.CLINIC_FORM -> AppScreen.CLINIC_QUESTIONNAIRE
            AppScreen.CLINIC_COMPLAINTS -> AppScreen.CLINIC_FORM
            AppScreen.CLINIC_PAIN_LOCATION -> AppScreen.CLINIC_COMPLAINTS
            else -> AppScreen.WELCOME
        }
    }

    MaterialTheme {
        when (currentScreen) {
            AppScreen.WELCOME -> WelcomeScreen {
                currentScreen = AppScreen.REGISTRATION
            }

            AppScreen.REGISTRATION -> RegistrationScreen(
                onBack = { currentScreen = AppScreen.WELCOME },
                onClinicSelected = { currentScreen = AppScreen.CLINIC_QUESTIONNAIRE },
                onIndependentSelected = { currentScreen = AppScreen.INDEPENDENT_QUESTIONNAIRE }
            )

            AppScreen.CLINIC_QUESTIONNAIRE -> QuestionnaireIntroScreen(
                title = "Clinic Registration",
                duration = "Approximately 10 minutes",
                description = "Answer a few essential questions about yourself and your current health complaints while you wait for your consultation.",
                onBack = { currentScreen = AppScreen.REGISTRATION },
                onStart = { currentScreen = AppScreen.CLINIC_FORM }
            )

            AppScreen.INDEPENDENT_QUESTIONNAIRE -> QuestionnaireIntroScreen(
                title = "Independent Registration",
                duration = "Approximately 15–20 minutes",
                description = "Take your time to tell us about yourself, your health history, daily experiences and current concerns.",
                onBack = { currentScreen = AppScreen.REGISTRATION },
                onStart = { }
            )

            AppScreen.CLINIC_FORM -> ClinicQuestionnaireScreen(
                onBack = { currentScreen = AppScreen.CLINIC_QUESTIONNAIRE },
                onContinue = { currentScreen = AppScreen.CLINIC_COMPLAINTS }
            )

            AppScreen.CLINIC_COMPLAINTS -> ClinicComplaintScreen(
                onBack = { currentScreen = AppScreen.CLINIC_FORM },
                onContinue = { currentScreen = AppScreen.CLINIC_PAIN_LOCATION }
            )

            AppScreen.CLINIC_PAIN_LOCATION -> ClinicPainLocationScreen(
                onBack = { currentScreen = AppScreen.CLINIC_COMPLAINTS },
                onContinue = { }
            )
        }
    }
}

@Composable
fun WelcomeScreen(onGetStarted: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DarkNavy, Navy, Color(0xFF071F3C))))
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.weight(1f))
            Image(
                painter = painterResource(R.drawable.unveil_logo),
                contentDescription = "Unveil logo",
                modifier = Modifier.fillMaxWidth().height(260.dp)
            )
            Text(
                "Your Private Space",
                fontSize = 25.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            Spacer(Modifier.height(12.dp))
            Text(
                "Express freely. Reflect privately. Understand yourself.",
                fontSize = 15.sp,
                color = LightText,
                textAlign = TextAlign.Center,
                lineHeight = 23.sp
            )
            Spacer(Modifier.weight(1f))
            Button(
                onClick = onGetStarted,
                modifier = Modifier.fillMaxWidth().height(58.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy)
            ) {
                Text("Get Started", fontSize = 17.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(18.dp))
            Text("Your experiences belong to you.", fontSize = 13.sp, color = Green)
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
fun RegistrationScreen(
    onBack: () -> Unit,
    onClinicSelected: () -> Unit,
    onIndependentSelected: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(DarkNavy, Navy)))
            .padding(horizontal = 22.dp, vertical = 20.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Go back", tint = Color.White)
        }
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
            icon = {
                Icon(Icons.Default.LocalHospital, null, tint = Cyan, modifier = Modifier.size(34.dp))
            },
            onClick = onClinicSelected
        )
        Spacer(Modifier.height(22.dp))
        RegistrationCard(
            title = "I'm Joining Independently",
            subtitle = "Create your personal profile and explore a more detailed questionnaire.",
            duration = "ABOUT 15–20 MINUTES",
            accentColor = Green,
            icon = {
                Icon(Icons.Default.Person, null, tint = Green, modifier = Modifier.size(34.dp))
            },
            onClick = onIndependentSelected
        )
        Spacer(Modifier.weight(1f))
        Text(
            "Both options give you access to your own private space.",
            color = LightText,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(bottom = 18.dp)
        )
    }
}

@Composable
fun RegistrationCard(
    title: String,
    subtitle: String,
    duration: String,
    icon: @Composable () -> Unit,
    accentColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF102647)),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f))
    ) {
        Column(Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(58.dp)
                        .background(accentColor.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) { icon() }
                Spacer(Modifier.weight(1f))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, "Continue", tint = accentColor)
            }
            Spacer(Modifier.height(22.dp))
            Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Color.White)
            Spacer(Modifier.height(10.dp))
            Text(subtitle, fontSize = 14.sp, color = LightText, lineHeight = 21.sp)
            Spacer(Modifier.height(20.dp))
            Surface(shape = RoundedCornerShape(8.dp), color = accentColor.copy(alpha = 0.12f)) {
                Text(
                    duration,
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun QuestionnaireIntroScreen(
    title: String,
    duration: String,
    description: String,
    onBack: () -> Unit,
    onStart: () -> Unit
) {
    Column(Modifier.fillMaxSize().background(Navy).padding(24.dp)) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Go back", tint = Color.White)
        }
        Spacer(Modifier.height(50.dp))
        Text(title, fontSize = 29.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(16.dp))
        Text(duration, fontSize = 15.sp, color = Cyan)
        Spacer(Modifier.height(25.dp))
        Text(description, fontSize = 16.sp, color = LightText, lineHeight = 25.sp)
        Spacer(Modifier.weight(1f))
        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy)
        ) {
            Text("Start Questionnaire", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}



@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClinicComplaintScreen(onBack: () -> Unit, onContinue: () -> Unit) {
    var complaintDescription by remember { mutableStateOf("") }
    val selectedSystems = remember { mutableStateListOf<String>() }
    val selectedPainTypes = remember { mutableStateListOf<String>() }
    var duration by remember { mutableStateOf("") }
    var severity by remember { mutableFloatStateOf(5f) }

    val bodySystems = listOf(
        "Nervous System", "Respiratory", "Digestive", "Musculoskeletal",
        "Skin", "Urinary", "Reproductive", "Other"
    )
    val painTypes = listOf(
        "Sharp pain", "Numbness", "Swelling", "Irritation", "Body ache",
        "Burning sensation", "Stinging pain", "Throbbing pain",
        "Cramping", "Tingling", "Dull pain", "Other"
    )
    val durations = listOf(
        "Today", "1–3 days", "4–7 days", "1–2 weeks", "2–4 weeks",
        "1–3 months", "3–6 months", "More than 6 months", "Recurrent", "Not sure"
    )

    Column(
        modifier = Modifier.fillMaxSize().background(Navy)
            .verticalScroll(rememberScrollState()).padding(22.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Go back", tint = Color.White)
        }
        Spacer(Modifier.height(12.dp))
        Text("Complaint Details", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(8.dp))
        Text(
            "Tell us about the health concern you are experiencing.",
            fontSize = 15.sp, color = LightText, lineHeight = 22.sp
        )
        Spacer(Modifier.height(28.dp))

        Text("1. Describe your complaint", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = complaintDescription,
            onValueChange = { complaintDescription = it },
            placeholder = { Text("Describe what you are experiencing...", color = LightText.copy(alpha = 0.6f)) },
            modifier = Modifier.fillMaxWidth().height(130.dp),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Cyan,
                unfocusedBorderColor = LightText.copy(alpha = 0.4f),
                cursorColor = Cyan
            )
        )

        Spacer(Modifier.height(28.dp))
        Text("2. Which body system is affected?", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text("You can select more than one.", color = LightText, fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        MultiSelectChips(bodySystems, selectedSystems, Cyan)

        Spacer(Modifier.height(28.dp))
        Text("3. What type of discomfort are you experiencing?", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text("Select all that apply.", color = LightText, fontSize = 13.sp)
        Spacer(Modifier.height(12.dp))
        MultiSelectChips(painTypes, selectedPainTypes, Green)

        Spacer(Modifier.height(28.dp))
        Text("4. Since when have you experienced this?", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))
        durations.forEach { option ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable { duration = option },
                shape = RoundedCornerShape(12.dp),
                color = if (duration == option) Cyan.copy(alpha = 0.15f) else Color(0xFF102647),
                border = BorderStroke(1.dp, if (duration == option) Cyan else LightText.copy(alpha = 0.2f))
            ) {
                Row(Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(
                        selected = duration == option,
                        onClick = { duration = option },
                        colors = RadioButtonDefaults.colors(selectedColor = Cyan, unselectedColor = LightText)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(option, color = Color.White, fontSize = 14.sp)
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        Text("5. How severe is the discomfort?", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text("Move the slider to indicate the level of discomfort.", color = LightText, fontSize = 13.sp)
        Spacer(Modifier.height(18.dp))
        Text(
            severity.toInt().toString(),
            color = Cyan, fontSize = 36.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.CenterHorizontally)
        )
        Slider(
            value = severity,
            onValueChange = { severity = it },
            valueRange = 0f..10f,
            steps = 9,
            colors = SliderDefaults.colors(
                thumbColor = Cyan, activeTrackColor = Cyan,
                inactiveTrackColor = LightText.copy(alpha = 0.3f)
            )
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("0 - No discomfort", color = LightText, fontSize = 12.sp)
            Text("10 - Worst possible", color = LightText, fontSize = 12.sp)
        }

        Spacer(Modifier.height(32.dp))
        Button(
            onClick = onContinue,
            enabled = complaintDescription.isNotBlank() && selectedSystems.isNotEmpty() && duration.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Cyan, contentColor = Navy, disabledContainerColor = Color.Gray
            )
        ) {
            Text("Continue", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null)
        }
        Spacer(Modifier.height(25.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiSelectChips(
    options: List<String>,
    selectedOptions: List<String>,
    selectedColor: Color
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            FilterChip(
                selected = option in selectedOptions,
                onClick = {
                    if (option in selectedOptions) {
                        (selectedOptions as? MutableList<String>)?.remove(option)
                    } else {
                        (selectedOptions as? MutableList<String>)?.add(option)
                    }
                },
                label = { Text(option) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = selectedColor,
                    selectedLabelColor = Navy,
                    labelColor = LightText
                )
            )
        }
    }
}


// PAIN LOCATION SCREEN

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClinicPainLocationScreen(onBack: () -> Unit, onContinue: () -> Unit) {
    val bodyPartOptions = linkedMapOf(
        "Head" to listOf("Front", "Back", "Left side", "Right side", "Above / top"),
        "Eyes" to listOf("Left eye", "Right eye", "Both eyes", "Eyelid", "Waterline"),
        "Ears" to listOf("Left ear", "Right ear", "Both ears"),
        "Nose" to listOf("Entire nose", "Left side", "Right side", "Tip"),
        "Mouth" to listOf("Mouth", "Teeth", "Jaw", "Gums", "Tongue"),
        "Neck" to listOf("Left", "Right", "Middle", "Back of neck"),
        "Throat" to listOf("Entire throat", "Left side", "Right side"),
        "Chest" to listOf("Centre", "Left side", "Right side"),
        "Abdomen" to listOf("Upper", "Lower", "Middle", "Left side", "Right side"),
        "Back" to listOf("Upper back", "Middle back", "Lower back", "Left side", "Right side"),
        "Shoulders" to listOf("Left", "Right", "Both"),
        "Arms" to listOf("Left arm", "Right arm", "Both arms", "Upper arm", "Forearm"),
        "Elbows" to listOf("Left", "Right", "Both"),
        "Hands" to listOf("Left hand", "Right hand", "Both hands", "Palm", "Back of hand"),
        "Fingers" to listOf("Left hand", "Right hand", "Both hands", "Specific finger"),
        "Hips" to listOf("Left", "Right", "Both"),
        "Legs" to listOf("Left leg", "Right leg", "Both legs", "Thigh", "Calf"),
        "Knees" to listOf("Left", "Right", "Both"),
        "Ankles" to listOf("Left", "Right", "Both"),
        "Feet" to listOf("Left foot", "Right foot", "Both feet", "Sole", "Toes"),
        "Skin / Nails" to listOf("Skin", "Fingernails", "Toenails"),
        "Other" to listOf("Location not listed")
    )

    val selectedParts = remember { mutableStateListOf<String>() }
    val selectedLocations = remember { mutableStateMapOf<String, MutableList<String>>() }
    var expandedPart by remember { mutableStateOf("") }
    var customLocation by remember { mutableStateOf("") }
    var notSure by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().background(Navy)
            .verticalScroll(rememberScrollState()).padding(22.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Go back", tint = Color.White)
        }

        Spacer(Modifier.height(12.dp))
        Text("Pain Location", fontSize = 27.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(8.dp))
        Text(
            "Where are you experiencing the discomfort? Select one or more body parts, then choose the specific locations.",
            fontSize = 15.sp, color = LightText, lineHeight = 22.sp
        )

        Spacer(Modifier.height(26.dp))
        Text("1. Select all affected body parts", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(12.dp))

        bodyPartOptions.keys.forEach { part ->
            val isSelected = part in selectedParts
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).clickable {
                    if (isSelected) {
                        selectedParts.remove(part)
                        selectedLocations.remove(part)
                        if (expandedPart == part) expandedPart = ""
                    } else {
                        selectedParts.add(part)
                        expandedPart = part
                        notSure = false
                    }
                },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) Cyan.copy(alpha = 0.15f) else Color(0xFF102647),
                border = BorderStroke(1.dp, if (isSelected) Cyan else LightText.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(part, color = Color.White, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    Text(
                        if (isSelected) "Selected · Tap to remove" else "Tap to select",
                        color = if (isSelected) Cyan else LightText,
                        fontSize = 11.sp
                    )
                }
            }
        }

        selectedParts.forEach { part ->
            Spacer(Modifier.height(18.dp))
            Text(
                "2. Specify the location in $part",
                color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bodyPartOptions[part].orEmpty().forEach { location ->
                    val chosen = selectedLocations[part]?.contains(location) == true
                    FilterChip(
                        selected = chosen,
                        onClick = {
                            val updated = selectedLocations[part]?.toMutableList() ?: mutableListOf()
                            if (chosen) updated.remove(location) else updated.add(location)
                            selectedLocations[part] = updated
                        },
                        label = { Text(location) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Green,
                            selectedLabelColor = Navy,
                            labelColor = LightText
                        )
                    )
                }
            }

            if (part == "Other" || selectedLocations[part]?.contains("Location not listed") == true) {
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = customLocation,
                    onValueChange = { customLocation = it },
                    label = { Text("Describe the location", color = LightText) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Cyan,
                        unfocusedBorderColor = LightText.copy(alpha = 0.4f),
                        cursorColor = Cyan
                    )
                )
            }
        }

        Spacer(Modifier.height(20.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = notSure,
                onCheckedChange = {
                    notSure = it
                    if (it) {
                        selectedParts.clear()
                        selectedLocations.clear()
                        expandedPart = ""
                    }
                },
                colors = CheckboxDefaults.colors(
                    checkedColor = Cyan,
                    checkmarkColor = Navy,
                    uncheckedColor = LightText
                )
            )
            Text("I'm not sure where exactly", color = LightText, fontSize = 14.sp)
        }

        if (selectedParts.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            Text("Your selected locations", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF102647)
            ) {
                Column(Modifier.padding(14.dp)) {
                    selectedParts.forEach { part ->
                        Text(part, color = Cyan, fontWeight = FontWeight.Bold)
                        selectedLocations[part].orEmpty().forEach { location ->
                            Text("• $location", color = LightText, modifier = Modifier.padding(top = 4.dp))
                        }
                    }
                    if (customLocation.isNotBlank()) {
                        Text("Additional details: $customLocation", color = LightText, modifier = Modifier.padding(top = 6.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(30.dp))
        Button(
            onClick = onContinue,
            enabled = notSure || selectedParts.any { selectedLocations[it]?.isNotEmpty() == true },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Cyan, contentColor = Navy, disabledContainerColor = Color.Gray
            )
        ) {
            Text("Continue", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null)
        }
        Spacer(Modifier.height(25.dp))
    }
}
