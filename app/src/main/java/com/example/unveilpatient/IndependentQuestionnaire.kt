package com.example.unveilpatient

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.unveil.core.theme.SanctuaryColors
import com.unveil.core.theme.sanctuaryFilterChipColors
import com.unveil.core.theme.sanctuaryTextFieldColors

private val IndependentNavy = SanctuaryColors.WarmCupCream
private val IndependentCyan = SanctuaryColors.SirenForestGreen
private val IndependentGreen = SanctuaryColors.MatchaSage
private val IndependentLight = SanctuaryColors.MochaMuted
private val IndependentCard = SanctuaryColors.OatMilkWhite
private val IndependentInk = SanctuaryColors.EspressoInk

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IndependentQuestionnaireScreen(
    onBack: () -> Unit,
    onSubmit: (PatientProfile, String) -> Unit
) {
    // Personal profile
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var occupation by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var maritalStatus by remember { mutableStateOf("") }
    var livingArrangement by remember { mutableStateOf("") }

    // Present concerns
    var mainConcern by remember { mutableStateOf("") }
    val bodySystems = remember { mutableStateListOf<String>() }
    val symptoms = remember { mutableStateListOf<String>() }
    var concernDuration by remember { mutableStateOf("") }
    var severity by remember { mutableFloatStateOf(5f) }
    var frequency by remember { mutableStateOf("") }
    var triggers by remember { mutableStateOf("") }
    var relievingFactors by remember { mutableStateOf("") }
    var impact by remember { mutableStateOf("") }

    // Medical history
    var previousConditions by remember { mutableStateOf("") }
    var surgeries by remember { mutableStateOf("") }
    var hospitalisations by remember { mutableStateOf("") }
    var currentMedicines by remember { mutableStateOf("") }
    var supplements by remember { mutableStateOf("") }
    var allergies by remember { mutableStateOf("") }
    var previousTreatments by remember { mutableStateOf("") }
    var familyHistory by remember { mutableStateOf("") }

    // Daily health and habits
    var sleepHours by remember { mutableStateOf("") }
    var sleepQuality by remember { mutableStateOf("") }
    var sleepIssues by remember { mutableStateOf("") }
    var appetite by remember { mutableStateOf("") }
    var foodPattern by remember { mutableStateOf("") }
    var foodPreferences by remember { mutableStateOf("") }
    var bowelPattern by remember { mutableStateOf("") }
    var waterIntake by remember { mutableStateOf("") }
    var activity by remember { mutableStateOf("") }
    var screenTime by remember { mutableStateOf("") }
    var tobacco by remember { mutableStateOf("") }
    var caffeine by remember { mutableStateOf("") }
    var alcohol by remember { mutableStateOf("") }

    // Emotional and behavioural context
    var stressLevel by remember { mutableFloatStateOf(5f) }
    val emotions = remember { mutableStateListOf<String>() }
    var stressSources by remember { mutableStateOf("") }
    var copingMethods by remember { mutableStateOf("") }
    var socialSupport by remember { mutableStateOf("") }
    var moodChanges by remember { mutableStateOf("") }
    var concentration by remember { mutableStateOf("") }
    var personalNotes by remember { mutableStateOf("") }

    // Optional reproductive health: opt-in is not inferred from gender.
    var reproductiveOptIn by remember { mutableStateOf("") }
    var lastPeriod by remember { mutableStateOf("") }
    var cyclePattern by remember { mutableStateOf("") }
    var periodSymptoms by remember { mutableStateOf("") }
    var reproductiveNotes by remember { mutableStateOf("") }

    val validAge = age.toIntOrNull()?.let { it in 1..120 } == true
    val isValid = name.isNotBlank() && validAge && mainConcern.isNotBlank()

    Column(
        modifier = Modifier.fillMaxSize()
            .background(IndependentNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back", tint = IndependentInk)
        }
        Text("Independent Intake", color = IndependentInk, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("A deeper private profile. Take your time and skip anything you do not wish to answer.", color = IndependentLight, fontSize = 14.sp)
        Spacer(Modifier.height(12.dp))
        Surface(
            color = SanctuaryColors.MintWash,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, IndependentCyan.copy(alpha = 0.25f))
        ) {
            Text(
                "Your answers stay encrypted in your local Unveil vault. Doctors can never request or browse them.",
                color = IndependentCyan,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(12.dp)
            )
        }

        IndependentSection("1. About You")
        IndependentField("Full name *", name, { name = it }, "Enter your name")
        IndependentField("Age *", age, { age = it.filter(Char::isDigit).take(3) }, "Enter your age", numeric = true)
        IndependentChoice("Gender", listOf("Male", "Female", "Non-binary", "Other", "Prefer not to say"), gender) { gender = it }
        IndependentField("Occupation / What do you do?", occupation, { occupation = it }, "Your occupation or current role")
        IndependentField("City or area", city, { city = it }, "City / Area (avoid full home address)")
        IndependentChoice("Marital status", listOf("Single", "Married", "In a relationship", "Separated", "Divorced", "Widowed", "Prefer not to say"), maritalStatus) { maritalStatus = it }
        IndependentChoice("Who do you currently live with?", listOf("Alone", "With parents", "With spouse / partner", "With children", "With family", "With roommates", "Other", "Prefer not to say"), livingArrangement) { livingArrangement = it }

        IndependentSection("2. Your Main Health Concerns")
        IndependentField("What would you like help understanding? *", mainConcern, { mainConcern = it }, "Describe your main concern in your own words", multiline = true)
        IndependentMultiChoice("Which areas are involved?", listOf("Nervous system", "Respiratory", "Digestive", "Musculoskeletal", "Skin", "Urinary", "Reproductive", "Cardiovascular", "General / whole body", "Other", "Not sure"), bodySystems, IndependentCyan)
        IndependentMultiChoice("What do you experience?", listOf("Pain", "Burning", "Itching", "Swelling", "Numbness", "Tingling", "Weakness", "Fatigue", "Dizziness", "Breathlessness", "Nausea", "Mood changes", "Other"), symptoms, IndependentGreen)
        IndependentChoice("How long has this concern been present?", listOf("A few days", "1–2 weeks", "2–4 weeks", "1–3 months", "3–6 months", "6–12 months", "More than a year", "Comes and goes", "Not sure"), concernDuration) { concernDuration = it }
        IndependentChoice("How often does it occur?", listOf("Constantly", "Several times a day", "Daily", "A few times a week", "Occasionally", "Only in specific situations", "Varies", "Not sure"), frequency) { frequency = it }
        Text("How intense is it usually?  ${severity.toInt()} / 10", color = IndependentInk, fontWeight = FontWeight.SemiBold)
        Slider(value = severity, onValueChange = { severity = it }, valueRange = 0f..10f, steps = 9, colors = SliderDefaults.colors(thumbColor = IndependentCyan, activeTrackColor = IndependentCyan, inactiveTrackColor = SanctuaryColors.ParchmentBorder))
        IndependentField("What seems to trigger or worsen it?", triggers, { triggers = it }, "Activities, food, time, weather, situations…", multiline = true)
        IndependentField("What makes it better or gives relief?", relievingFactors, { relievingFactors = it }, "Rest, movement, warmth, food, medicines…", multiline = true)
        IndependentChoice("How much does it affect your daily life?", listOf("Not at all", "A little", "Moderately", "A lot", "Prevents normal activities", "Varies"), impact) { impact = it }

        IndependentSection("3. Previous and Current Medical History")
        IndependentField("Have you had any significant illnesses or ongoing conditions?", previousConditions, { previousConditions = it }, "Condition, approximate year, or write None / Not sure", multiline = true)
        IndependentField("Any previous surgeries or procedures?", surgeries, { surgeries = it }, "What procedure and approximately when?", multiline = true)
        IndependentField("Any hospital admissions?", hospitalisations, { hospitalisations = it }, "Reason and approximate year, or None", multiline = true)
        IndependentField("Medicines you currently take", currentMedicines, { currentMedicines = it }, "Name, dose if known, and reason; include prescribed medicines", multiline = true)
        IndependentField("Vitamins or supplements", supplements, { supplements = it }, "Name and frequency, or None")
        IndependentField("Known allergies or sensitivities", allergies, { allergies = it }, "Medicines, foods, environment, or None", multiline = true)
        IndependentField("Treatments tried for your current concern", previousTreatments, { previousTreatments = it }, "Treatment, approximate duration, and whether it helped", multiline = true)
        IndependentField("Relevant family health history", familyHistory, { familyHistory = it }, "Conditions in close family members, if known", multiline = true)

        IndependentSection("4. Sleep and Daily Routine")
        IndependentChoice("How many hours do you usually sleep?", listOf("Less than 4", "4–5", "6–7", "8–9", "More than 9", "Varies"), sleepHours) { sleepHours = it }
        IndependentChoice("How would you rate your sleep?", listOf("Very good", "Good", "Average", "Poor", "Very poor", "Varies"), sleepQuality) { sleepQuality = it }
        IndependentField("Any sleep difficulties?", sleepIssues, { sleepIssues = it }, "Difficulty falling asleep, waking often, dreams, etc.", multiline = true)
        IndependentChoice("How is your appetite?", listOf("Normal", "Less than usual", "More than usual", "Changes frequently"), appetite) { appetite = it }
        IndependentChoice("How would you describe your usual meals?", listOf("Regular meal times", "Often skip meals", "Irregular timings", "Small frequent meals", "Varies"), foodPattern) { foodPattern = it }
        IndependentField("Food preferences or restrictions", foodPreferences, { foodPreferences = it }, "Vegetarian, non-vegetarian, allergies, restrictions, etc.")
        IndependentChoice("How are your bowel movements?", listOf("Regular", "Constipation", "Loose stools", "Alternates", "Changes frequently", "Prefer not to say"), bowelPattern) { bowelPattern = it }
        IndependentChoice("Approximate daily water intake", listOf("Less than 1 litre", "1 litre", "2 litres", "3 litres", "4 litres or more", "Not sure"), waterIntake) { waterIntake = it }
        IndependentChoice("How physically active are you?", listOf("Mostly sitting", "Light activity", "Moderately active", "Very active", "Varies"), activity) { activity = it }
        IndependentChoice("Daily recreational screen time", listOf("Less than 1 hour", "1–2 hours", "3–4 hours", "5–6 hours", "More than 6 hours", "Not sure"), screenTime) { screenTime = it }

        IndependentSection("5. Lifestyle Habits")
        IndependentChoice("Tobacco use", listOf("Never", "Previously used", "Occasionally", "Daily", "Prefer not to say"), tobacco) { tobacco = it }
        IndependentChoice("Caffeinated drinks (tea / coffee / energy drinks)", listOf("None", "1 per day", "2–3 per day", "4 or more per day", "Varies"), caffeine) { caffeine = it }
        IndependentChoice("Alcohol use", listOf("Never", "Previously used", "Occasionally", "Frequently", "Prefer not to say"), alcohol) { alcohol = it }

        IndependentSection("6. Emotional Wellbeing and Behaviour")
        Text("How would you rate your current stress? ${stressLevel.toInt()} / 10", color = IndependentInk, fontWeight = FontWeight.SemiBold)
        Slider(value = stressLevel, onValueChange = { stressLevel = it }, valueRange = 0f..10f, steps = 9, colors = SliderDefaults.colors(thumbColor = IndependentGreen, activeTrackColor = IndependentGreen, inactiveTrackColor = SanctuaryColors.ParchmentBorder))
        IndependentMultiChoice("Which feelings have you experienced recently?", listOf("Calm", "Happy", "Sad", "Worried", "Anxious", "Irritable", "Angry", "Overwhelmed", "Lonely", "Low motivation", "Restless", "Hopeful", "Other", "Prefer not to say"), emotions, IndependentGreen)
        IndependentField("What are the main sources of stress, if any?", stressSources, { stressSources = it }, "Work, studies, relationships, finances, health…", multiline = true)
        IndependentField("What helps you cope when things are difficult?", copingMethods, { copingMethods = it }, "People, activities, routines, practices…", multiline = true)
        IndependentChoice("Do you feel you have someone to talk to?", listOf("Yes, usually", "Sometimes", "Not currently", "Prefer not to say"), socialSupport) { socialSupport = it }
        IndependentField("Have you noticed changes in your mood or behaviour?", moodChanges, { moodChanges = it }, "What changed and when did you notice it?", multiline = true)
        IndependentChoice("How has your concentration been recently?", listOf("Good", "Mostly okay", "Difficulty concentrating", "Varies", "Not sure"), concentration) { concentration = it }

        IndependentSection("7. Optional Menstrual Health")
        Text("These questions are optional and are not determined by your gender selection. Answer only if relevant to you.", color = IndependentLight, fontSize = 13.sp)
        IndependentChoice("Would you like to answer menstrual health questions?", listOf("Yes", "Not relevant to me", "Prefer not to say"), reproductiveOptIn) { reproductiveOptIn = it }
        if (reproductiveOptIn == "Yes") {
            IndependentField("When did your last period begin?", lastPeriod, { lastPeriod = it }, "Approximate date or Not sure")
            IndependentChoice("How would you describe your cycle?", listOf("Usually regular", "Varies", "Irregular", "Not sure"), cyclePattern) { cyclePattern = it }
            IndependentField("Any symptoms or discomfort related to your cycle?", periodSymptoms, { periodSymptoms = it }, "Optional details", multiline = true)
            IndependentField("Anything else about reproductive health you wish to share?", reproductiveNotes, { reproductiveNotes = it }, "Optional", multiline = true)
        }

        IndependentSection("8. Anything Else")
        IndependentField("Is there anything important we have not asked?", personalNotes, { personalNotes = it }, "Share anything you feel is relevant. You can leave this blank.", multiline = true)
        Spacer(Modifier.height(12.dp))
        Text("Unveil is a personal reflection and record-keeping tool, not an emergency service or a substitute for professional medical care. Do not delay urgent care for serious or rapidly worsening symptoms.", color = IndependentLight, fontSize = 12.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(20.dp))
        Button(
            onClick = {
                val questionnaire = JSONObject().apply {
                    put("route", "Independent")
                    put("aboutYou", JSONObject().apply {
                        put("name", name.trim())
                        put("age", age.toIntOrNull() ?: 0)
                        put("gender", gender)
                        put("occupation", occupation)
                        put("cityOrArea", city)
                        put("maritalStatus", maritalStatus)
                        put("livingArrangement", livingArrangement)
                    })
                    put("mainHealthConcerns", JSONObject().apply {
                        put("description", mainConcern)
                        put("bodySystems", JSONArray(bodySystems.toList()))
                        put("symptoms", JSONArray(symptoms.toList()))
                        put("duration", concernDuration)
                        put("severity", severity.toInt())
                        put("frequency", frequency)
                        put("triggers", triggers)
                        put("relievingFactors", relievingFactors)
                        put("dailyLifeImpact", impact)
                    })
                    put("medicalHistory", JSONObject().apply {
                        put("previousConditions", previousConditions)
                        put("surgeries", surgeries)
                        put("hospitalisations", hospitalisations)
                        put("currentMedicines", currentMedicines)
                        put("supplements", supplements)
                        put("allergies", allergies)
                        put("previousTreatments", previousTreatments)
                        put("familyHistory", familyHistory)
                    })
                    put("sleepAndDailyRoutine", JSONObject().apply {
                        put("sleepHours", sleepHours)
                        put("sleepQuality", sleepQuality)
                        put("sleepIssues", sleepIssues)
                        put("appetite", appetite)
                        put("foodPattern", foodPattern)
                        put("foodPreferences", foodPreferences)
                        put("bowelPattern", bowelPattern)
                        put("waterIntake", waterIntake)
                        put("physicalActivity", activity)
                        put("screenTime", screenTime)
                    })
                    put("lifestyleHabits", JSONObject().apply {
                        put("tobacco", tobacco)
                        put("caffeine", caffeine)
                        put("alcohol", alcohol)
                    })
                    put("emotionalWellbeing", JSONObject().apply {
                        put("stressLevel", stressLevel.toInt())
                        put("recentFeelings", JSONArray(emotions.toList()))
                        put("stressSources", stressSources)
                        put("copingMethods", copingMethods)
                        put("socialSupport", socialSupport)
                        put("moodOrBehaviourChanges", moodChanges)
                        put("concentration", concentration)
                    })
                    put("menstrualHealth", JSONObject().apply {
                        put("optIn", reproductiveOptIn)
                        put("lastPeriod", lastPeriod)
                        put("cyclePattern", cyclePattern)
                        put("symptoms", periodSymptoms)
                        put("notes", reproductiveNotes)
                    })
                    put("additionalInformation", personalNotes)
                }
                onSubmit(
                    PatientProfile(
                        name = name.trim(),
                        age = age.toIntOrNull() ?: 0,
                        gender = gender,
                        occupation = occupation,
                        location = city,
                        maritalStatus = maritalStatus,
                        registrationType = "Independent",
                        mainConcern = mainConcern,
                        bodySystems = bodySystems.toList()
                    ),
                    questionnaire.toString()
                )
            },
            enabled = isValid,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = IndependentCyan,
                contentColor = Color.White,
                disabledContainerColor = SanctuaryColors.ParchmentBorder,
                disabledContentColor = SanctuaryColors.MochaMuted
            )
        ) {
            Text("Complete Registration", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
        if (!isValid) Text("Please enter your name, a valid age and your main concern to continue.", color = IndependentLight, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun IndependentSection(title: String) {
    Spacer(Modifier.height(24.dp))
    Text(title, color = IndependentCyan, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun IndependentField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    multiline: Boolean = false,
    numeric: Boolean = false
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        Text(label, color = IndependentInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = IndependentLight.copy(alpha = .75f)) },
            modifier = Modifier.fillMaxWidth().then(if (multiline) Modifier.height(105.dp) else Modifier),
            singleLine = !multiline,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text),
            colors = sanctuaryTextFieldColors(containerColor = SanctuaryColors.OatMilkWhite)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IndependentChoice(title: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(title, color = IndependentInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    label = { Text(option) },
                    colors = sanctuaryFilterChipColors(IndependentCyan)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IndependentMultiChoice(title: String, options: List<String>, selected: List<String>, selectedColor: Color) {
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(title, color = IndependentInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Text("Select all that apply", color = IndependentLight, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { option ->
                val checked = option in selected
                FilterChip(
                    selected = checked,
                    onClick = {
                        @Suppress("UNCHECKED_CAST")
                        val mutable = selected as? androidx.compose.runtime.snapshots.SnapshotStateList<String>
                        if (checked) mutable?.remove(option) else mutable?.add(option)
                    },
                    label = { Text(option) },
                    colors = sanctuaryFilterChipColors(selectedColor)
                )
            }
        }
    }
}
