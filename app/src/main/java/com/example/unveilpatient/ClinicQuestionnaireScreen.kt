package com.example.unveilpatient

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import com.unveil.core.theme.SanctuaryColors
import com.unveil.core.theme.sanctuaryFilterChipColors
import com.unveil.core.theme.sanctuaryTextFieldColors

private val ClinicNavy = SanctuaryColors.WarmCupCream
private val ClinicCyan = SanctuaryColors.SirenForestGreen
private val ClinicGreen = SanctuaryColors.MatchaSage
private val ClinicLight = SanctuaryColors.MochaMuted
private val ClinicCard = SanctuaryColors.OatMilkWhite
private val ClinicInk = SanctuaryColors.EspressoInk

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClinicQuestionnaireScreen(
    onBack: () -> Unit,
    onSubmit: (PatientProfile, String) -> Unit
) {
    // Personal information
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("") }
    var occupation by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var maritalStatus by remember { mutableStateOf("") }
    var religion by remember { mutableStateOf("") }
    var socioeconomicStatus by remember { mutableStateOf("") }

    // Main complaint
    var complaint by remember { mutableStateOf("") }
    val systems = remember { mutableStateListOf<String>() }
    val painTypes = remember { mutableStateListOf<String>() }
    var duration by remember { mutableStateOf("") }
    var severity by remember { mutableFloatStateOf(5f) }
    val bodyParts = linkedMapOf(
        "Head" to listOf("Front", "Back", "Left side", "Right side", "Top"),
        "Eyes" to listOf("Left eye", "Right eye", "Both eyes", "Eyelids"),
        "Ears" to listOf("Left ear", "Right ear", "Both ears"),
        "Nose" to listOf("Entire nose", "Left side", "Right side", "Tip"),
        "Mouth / Teeth / Jaw" to listOf("Mouth", "Teeth", "Jaw", "Gums", "Tongue"),
        "Neck / Throat" to listOf("Front of neck", "Back of neck", "Left", "Right", "Throat"),
        "Chest" to listOf("Centre", "Left side", "Right side"),
        "Abdomen" to listOf("Upper", "Lower", "Middle", "Left side", "Right side"),
        "Back" to listOf("Upper back", "Middle back", "Lower back", "Left side", "Right side"),
        "Shoulders" to listOf("Left", "Right", "Both"),
        "Arms / Hands" to listOf("Left arm", "Right arm", "Both arms", "Elbow", "Palm", "Fingers"),
        "Hips" to listOf("Left", "Right", "Both"),
        "Legs" to listOf("Left leg", "Right leg", "Both legs", "Thigh", "Knee", "Calf", "Ankle"),
        "Feet" to listOf("Left foot", "Right foot", "Both feet", "Sole", "Toes"),
        "Skin / Nails" to listOf("Skin", "Fingernails", "Toenails"),
        "Other" to listOf("Location not listed")
    )
    val selectedParts = remember { mutableStateListOf<String>() }
    val selectedLocations = remember { mutableStateMapOf<String, MutableList<String>>() }
    var customLocation by remember { mutableStateOf("") }
    var locationNotSure by remember { mutableStateOf(false) }

    // General health questions
    var appetite by remember { mutableStateOf("") }
    var urinationDay by remember { mutableStateOf("") }
    var urinationNight by remember { mutableStateOf("") }
    var urineColour by remember { mutableStateOf("") }
    val urinarySymptoms = remember { mutableStateListOf<String>() }
    var waterIntake by remember { mutableStateOf("") }
    var thirstLevel by remember { mutableStateOf("") }

    // Menstrual questions are shown only after a female gender selection, and remain optional.
    var menstrualOptIn by remember { mutableStateOf("") }
    var lastPeriod by remember { mutableStateOf("") }
    var cyclePattern by remember { mutableStateOf("") }
    var periodDiscomfort by remember { mutableStateOf("") }
    var periodFlow by remember { mutableStateOf("") }
    var menstrualNotes by remember { mutableStateOf("") }

    val validAge = age.toIntOrNull()?.let { it in 1..120 } == true
    val formValid = name.isNotBlank() && validAge && complaint.isNotBlank() && systems.isNotEmpty()

    Column(
        modifier = Modifier.fillMaxSize()
            .background(ClinicNavy)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Go back", tint = ClinicInk)
        }
        Text("Clinic Questionnaire", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = ClinicInk)
        Text("A short set of questions to complete while you wait. Required fields are marked *.", color = ClinicLight, fontSize = 14.sp)
        Spacer(Modifier.height(24.dp))

        SectionHeading("1. Personal Information")
        FormField("Full name *", name, { name = it }, "Enter your name")
        FormField("Age *", age, { age = it.filter(Char::isDigit).take(3) }, "Enter your age", numeric = true)
        ChoiceGroup("Gender", listOf("Male", "Female", "Other", "Prefer not to say"), gender) { gender = it }
        FormField("Occupation", occupation, { occupation = it }, "Your occupation")
        FormField("Address (optional)", address, { address = it }, "City / Area only")
        ChoiceGroup("Marital status", listOf("Single", "Married", "Divorced", "Widowed", "Prefer not to say"), maritalStatus) { maritalStatus = it }
        ChoiceGroup("Religion (optional)", listOf("Hindu", "Muslim", "Christian", "Sikh", "Buddhist", "Jain", "Other", "Prefer not to say"), religion) { religion = it }
        ChoiceGroup("Socio-economic status (optional)", listOf("Lower", "Middle", "Upper-middle", "Upper", "Prefer not to say"), socioeconomicStatus) { socioeconomicStatus = it }

        SectionHeading("2. Main Health Complaint")
        FormField("Describe your complaint *", complaint, { complaint = it }, "What are you experiencing?", multiline = true)
        MultiChoice("Which body system is affected? *", listOf("Nervous system", "Respiratory", "Digestive", "Musculoskeletal", "Skin", "Urinary", "Reproductive", "Other"), systems, ClinicCyan, "Select all that apply")
        MultiChoice("What type of discomfort do you experience?", listOf("Sharp pain", "Numbness", "Swelling", "Irritation", "Body ache", "Burning sensation", "Stinging pain", "Throbbing pain", "Cramping", "Tingling", "Dull pain", "Other"), painTypes, ClinicGreen, "Select all that apply")
        ChoiceGroup("Since when have you experienced this?", listOf("Today", "1–3 days", "4–7 days", "1–2 weeks", "2–4 weeks", "1–3 months", "3–6 months", "More than 6 months", "Recurrent", "Not sure"), duration) { duration = it }
        Text("How severe is the discomfort?", color = ClinicInk, fontWeight = FontWeight.SemiBold)
        Text("${severity.toInt()} / 10", color = ClinicCyan, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
        Slider(value = severity, onValueChange = { severity = it }, valueRange = 0f..10f, steps = 9, colors = SliderDefaults.colors(thumbColor = ClinicCyan, activeTrackColor = ClinicCyan, inactiveTrackColor = SanctuaryColors.ParchmentBorder))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("0 · No discomfort", color = ClinicLight, fontSize = 11.sp)
            Text("10 · Worst possible", color = ClinicLight, fontSize = 11.sp)
        }

        SectionHeading("3. Location of the Complaint")
        Text("Select one or more body parts, then choose the specific location.", color = ClinicLight, fontSize = 13.sp)
        bodyParts.forEach { (part, locations) ->
            val selected = part in selectedParts
            Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp).clickable {
                    if (selected) { selectedParts.remove(part); selectedLocations.remove(part) }
                    else { selectedParts.add(part); locationNotSure = false }
                },
                color = if (selected) SanctuaryColors.MintWash else ClinicCard,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (selected) ClinicCyan else SanctuaryColors.ParchmentBorder)
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(part, color = ClinicInk, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.weight(1f))
                    Text(if (selected) "Selected" else "Tap to select", color = if (selected) ClinicCyan else ClinicLight, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
            if (selected) {
                Text("Specific location in $part", color = ClinicInk, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    locations.forEach { location ->
                        val checked = selectedLocations[part]?.contains(location) == true
                        FilterChip(
                            selected = checked,
                            onClick = {
                                val updated = selectedLocations[part]?.toMutableList() ?: mutableListOf()
                                if (checked) updated.remove(location) else updated.add(location)
                                selectedLocations[part] = updated
                            },
                            label = { Text(location) },
                            colors = sanctuaryFilterChipColors(ClinicGreen)
                        )
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = locationNotSure, onCheckedChange = { locationNotSure = it; if (it) { selectedParts.clear(); selectedLocations.clear() } }, colors = CheckboxDefaults.colors(checkedColor = ClinicCyan, checkmarkColor = Color.White))
            Text("I'm not sure where exactly", color = ClinicLight, fontSize = 13.sp)
        }
        if ("Other" in selectedParts) FormField("Describe the location", customLocation, { customLocation = it }, "Specify the location")

        SectionHeading("4. Appetite")
        ChoiceGroup("How is your appetite currently?", listOf("Normal", "Decreased", "Increased", "Varies"), appetite) { appetite = it }

        SectionHeading("5. Urination")
        ChoiceGroup("How often do you urinate during the day?", listOf("1–3 times", "4–6 times", "7–9 times", "10+ times", "Not sure"), urinationDay) { urinationDay = it }
        ChoiceGroup("How often do you wake at night to urinate?", listOf("Never", "Once", "Twice", "3 or more times", "Not sure"), urinationNight) { urinationNight = it }
        ChoiceGroup("What is your usual urine colour?", listOf("Very pale / clear", "Pale yellow", "Yellow", "Dark yellow", "Other / unusual", "Not sure"), urineColour) { urineColour = it }
        MultiChoice("Do you experience any of these?", listOf("Burning", "Pain", "Unusual discharge", "Difficulty passing urine", "Frequent urge", "None of these"), urinarySymptoms, ClinicGreen, "Select all that apply")

        SectionHeading("6. Thirst and Water Intake")
        ChoiceGroup("Approximately how much water do you drink daily?", listOf("Less than 1 litre", "About 1 litre", "About 2 litres", "About 3 litres", "4 litres or more", "Not sure"), waterIntake) { waterIntake = it }
        ChoiceGroup("How would you describe your thirst?", listOf("Normal", "Less than usual", "More than usual", "Frequently thirsty"), thirstLevel) { thirstLevel = it }

        if (gender == "Female") {
            SectionHeading("7. Menstrual Health · Optional")
            Text("These questions are optional. Answer only if relevant to you.", color = ClinicLight, fontSize = 13.sp)
            ChoiceGroup("Would you like to answer menstrual health questions?", listOf("Yes, I would like to answer", "Not relevant to me", "Prefer not to say"), menstrualOptIn) { menstrualOptIn = it }
            if (menstrualOptIn == "Yes, I would like to answer") {
                FormField("When did your last period begin?", lastPeriod, { lastPeriod = it }, "Approximate date or Not sure")
                ChoiceGroup("How would you describe your cycle?", listOf("Usually regular", "Varies month to month", "About every 2 months", "About every 3 months or longer", "Irregular", "Not sure"), cyclePattern) { cyclePattern = it }
                ChoiceGroup("Do you experience discomfort during periods?", listOf("No discomfort", "Mild", "Moderate", "Severe", "Varies"), periodDiscomfort) { periodDiscomfort = it }
                ChoiceGroup("How would you describe the flow?", listOf("Light", "Moderate", "Heavy", "Varies", "Not sure"), periodFlow) { periodFlow = it }
                FormField("Anything else to share? (Optional)", menstrualNotes, { menstrualNotes = it }, "Additional details")
            }
        }

        Spacer(Modifier.height(18.dp))
        Text("You can leave optional questions unanswered. Your answers are not automatically shared with a clinic or doctor.", color = ClinicLight, fontSize = 12.sp)
        Spacer(Modifier.height(18.dp))
        Button(
            onClick = {
                val questionnaire = JSONObject().apply {
                    put("route", "Clinic")
                    put("personalInformation", JSONObject().apply {
                        put("name", name.trim())
                        put("age", age.toIntOrNull() ?: 0)
                        put("gender", gender)
                        put("occupation", occupation)
                        put("addressOrArea", address)
                        put("maritalStatus", maritalStatus)
                        put("religion", religion)
                        put("socioEconomicStatus", socioeconomicStatus)
                    })
                    put("mainComplaint", JSONObject().apply {
                        put("description", complaint)
                        put("bodySystems", JSONArray(systems.toList()))
                        put("painTypes", JSONArray(painTypes.toList()))
                        put("duration", duration)
                        put("severity", severity.toInt())
                    })
                    put("complaintLocation", JSONObject().apply {
                        put("selectedBodyParts", JSONArray(selectedParts.toList()))
                        put("specificLocations", JSONObject().apply {
                            selectedLocations.forEach { (part, locations) -> put(part, JSONArray(locations)) }
                        })
                        put("customLocation", customLocation)
                        put("notSure", locationNotSure)
                    })
                    put("generalHealth", JSONObject().apply {
                        put("appetite", appetite)
                        put("urinationDayFrequency", urinationDay)
                        put("urinationNightFrequency", urinationNight)
                        put("urineColour", urineColour)
                        put("urinarySymptoms", JSONArray(urinarySymptoms.toList()))
                        put("waterIntake", waterIntake)
                        put("thirstLevel", thirstLevel)
                    })
                    put("menstrualHealth", JSONObject().apply {
                        put("optIn", menstrualOptIn)
                        put("lastPeriod", lastPeriod)
                        put("cyclePattern", cyclePattern)
                        put("discomfort", periodDiscomfort)
                        put("flow", periodFlow)
                        put("notes", menstrualNotes)
                    })
                }
                onSubmit(
                    PatientProfile(
                        name = name.trim(),
                        age = age.toIntOrNull() ?: 0,
                        gender = gender,
                        occupation = occupation,
                        location = address,
                        maritalStatus = maritalStatus,
                        registrationType = "Clinic",
                        mainConcern = complaint,
                        bodySystems = systems.toList()
                    ),
                    questionnaire.toString()
                )
            },
            enabled = formValid,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = ClinicCyan,
                contentColor = Color.White,
                disabledContainerColor = SanctuaryColors.ParchmentBorder,
                disabledContentColor = SanctuaryColors.MochaMuted
            )
        ) {
            Text("Save to Private Vault", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
        }
        if (!formValid) {
            Text("Please enter your name, a valid age, complaint description and at least one affected body system.", color = ClinicLight, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
        }
        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun SectionHeading(title: String) {
    Spacer(Modifier.height(24.dp))
    Text(title, color = ClinicCyan, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    Spacer(Modifier.height(10.dp))
}

@Composable
private fun FormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    multiline: Boolean = false,
    numeric: Boolean = false
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        Text(label, color = ClinicInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, color = ClinicLight.copy(alpha = .75f)) },
            modifier = Modifier.fillMaxWidth().then(if (multiline) Modifier.height(110.dp) else Modifier),
            singleLine = !multiline,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = if (numeric) androidx.compose.ui.text.input.KeyboardType.Number else androidx.compose.ui.text.input.KeyboardType.Text),
            colors = sanctuaryTextFieldColors(containerColor = SanctuaryColors.OatMilkWhite)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceGroup(title: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(title, color = ClinicInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { option ->
                FilterChip(
                    selected = selected == option,
                    onClick = { onSelect(option) },
                    label = { Text(option) },
                    colors = sanctuaryFilterChipColors(ClinicCyan)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MultiChoice(title: String, options: List<String>, selected: List<String>, selectedColor: Color, helper: String = "") {
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        Text(title, color = ClinicInk, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        if (helper.isNotBlank()) Text(helper, color = ClinicLight, fontSize = 12.sp)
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
