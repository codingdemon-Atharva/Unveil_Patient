package com.example.unveilpatient.issues.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.unveilpatient.data.local.HealthIssueEntity
import com.example.unveilpatient.data.repository.HealthIssueRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

private val Navy = Color(0xFF061535)
private val DarkNavy = Color(0xFF030B20)
private val Cyan = Color(0xFF19C8E8)
private val Green = Color(0xFF50E6B0)
private val LightText = Color(0xFFB8C9DD)
private val CardColor = Color(0xFF102647)

val BODY_SYSTEMS_LIST = listOf(
    "Neurological", "Cardiovascular", "Respiratory", "Gastrointestinal",
    "Musculoskeletal", "Endocrine", "Immunological", "Dermatological", "Psychological / Mood", "General / Other"
)

val DISCOMFORT_TYPES_LIST = listOf(
    "Sharp ache", "Dull pain", "Throbbing", "Burning", "Tightness", "Numbness", "Fatigue", "Other"
)

val FREQUENCIES_LIST = listOf("Constant", "Daily", "Weekly", "Intermittent", "Rare")
val STATUSES_LIST = listOf("Active", "Resolved", "Recurring")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthIssuesScreen(
    repository: HealthIssueRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val issues by repository.getAllIssues().collectAsState(initial = emptyList())

    var selectedTabFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }

    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingIssue by remember { mutableStateOf<HealthIssueEntity?>(null) }

    var detailIssue by remember { mutableStateOf<HealthIssueEntity?>(null) }
    var issueToDelete by remember { mutableStateOf<HealthIssueEntity?>(null) }

    val filteredIssues = remember(issues, selectedTabFilter, searchQuery) {
        issues.filter { issue ->
            val matchesTab = selectedTabFilter == "All" || issue.status.equals(selectedTabFilter, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                    issue.title.contains(searchQuery, ignoreCase = true) ||
                    issue.description.contains(searchQuery, ignoreCase = true) ||
                    issue.bodySystem.contains(searchQuery, ignoreCase = true) ||
                    issue.bodyLocation.contains(searchQuery, ignoreCase = true)
            matchesTab && matchesSearch
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DarkNavy, Navy)))
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("My Health Issues", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Manage complaints & track symptoms", color = LightText, fontSize = 12.sp)
            }
            Button(
                onClick = {
                    editingIssue = null
                    showAddEditDialog = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("+ Add New Issue", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(14.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search health issues or location...", color = LightText.copy(alpha = 0.6f)) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = Cyan) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Clear, "Clear", tint = LightText)
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Cyan,
                unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = Cyan,
                focusedContainerColor = CardColor,
                unfocusedContainerColor = CardColor
            ),
            singleLine = true
        )

        Spacer(Modifier.height(12.dp))

        // Status Filter Tabs
        ScrollableTabRow(
            selectedTabIndex = when (selectedTabFilter) {
                "All" -> 0
                "Active" -> 1
                "Resolved" -> 2
                "Recurring" -> 3
                else -> 0
            },
            containerColor = Color.Transparent,
            contentColor = Cyan,
            edgePadding = 0.dp
        ) {
            listOf("All", "Active", "Resolved", "Recurring").forEach { tab ->
                Tab(
                    selected = selectedTabFilter == tab,
                    onClick = { selectedTabFilter = tab },
                    text = {
                        Text(
                            tab,
                            color = if (selectedTabFilter == tab) Cyan else LightText,
                            fontWeight = if (selectedTabFilter == tab) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Issues List
        if (filteredIssues.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Healing, null, tint = LightText.copy(alpha = 0.5f), modifier = Modifier.size(54.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No health issues found", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Text("Tap \"+ Add New Issue\" to record a health concern without repeating questionnaires.", color = LightText, fontSize = 13.sp, textAlign = TextAlign.Center)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredIssues, key = { it.id }) { issue ->
                    HealthIssueItemCard(
                        issue = issue,
                        onClick = { detailIssue = issue },
                        onEdit = {
                            editingIssue = issue
                            showAddEditDialog = true
                        },
                        onDelete = { issueToDelete = issue },
                        onStatusChange = { newStatus ->
                            scope.launch {
                                repository.updateIssue(issue.copy(status = newStatus))
                            }
                        }
                    )
                }
            }
        }
    }

    // Add / Edit Dialog
    if (showAddEditDialog) {
        AddEditHealthIssueDialog(
            issue = editingIssue,
            onDismiss = {
                showAddEditDialog = false
                editingIssue = null
            },
            onSave = { title, desc, system, discomfort, location, startDate, freq, intensity, status, improving, worsening, notes ->
                scope.launch {
                    if (editingIssue == null) {
                        repository.addIssue(
                            HealthIssueEntity(
                                title = title,
                                description = desc,
                                bodySystem = system,
                                discomfortType = discomfort,
                                bodyLocation = location,
                                startDate = startDate,
                                frequency = freq,
                                intensity = intensity,
                                status = status,
                                improvingFactors = improving,
                                worseningFactors = worsening,
                                notes = notes
                            )
                        )
                    } else {
                        repository.updateIssue(
                            editingIssue!!.copy(
                                title = title,
                                description = desc,
                                bodySystem = system,
                                discomfortType = discomfort,
                                bodyLocation = location,
                                startDate = startDate,
                                frequency = freq,
                                intensity = intensity,
                                status = status,
                                improvingFactors = improving,
                                worseningFactors = worsening,
                                notes = notes
                            )
                        )
                    }
                    showAddEditDialog = false
                    editingIssue = null
                }
            }
        )
    }

    // Detail Dialog
    if (detailIssue != null) {
        HealthIssueDetailDialog(
            issue = detailIssue!!,
            onDismiss = { detailIssue = null },
            onEdit = {
                val iss = detailIssue
                detailIssue = null
                editingIssue = iss
                showAddEditDialog = true
            },
            onDelete = {
                val iss = detailIssue
                detailIssue = null
                issueToDelete = iss
            },
            onStatusChange = { newStatus ->
                scope.launch {
                    repository.updateIssue(detailIssue!!.copy(status = newStatus))
                    detailIssue = detailIssue!!.copy(status = newStatus)
                }
            }
        )
    }

    // Delete Confirmation Dialog
    if (issueToDelete != null) {
        AlertDialog(
            onDismissRequest = { issueToDelete = null },
            title = { Text("Delete Health Issue") },
            text = { Text("Are you sure you want to delete \"${issueToDelete!!.title}\"? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val iss = issueToDelete!!
                        issueToDelete = null
                        scope.launch {
                            repository.deleteIssue(iss)
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFEF5350))
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { issueToDelete = null }) {
                    Text("Cancel", color = LightText)
                }
            },
            containerColor = CardColor,
            titleContentColor = Color.White,
            textContentColor = LightText
        )
    }
}

@Composable
fun HealthIssueItemCard(
    issue: HealthIssueEntity,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatusChange: (String) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    val dateStr = dateFormat.format(Date(issue.startDate))

    val statusColor = when (issue.status.lowercase()) {
        "active" -> Cyan
        "recurring" -> Color(0xFFFFB74D)
        else -> Green
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardColor),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = issue.status,
                        color = statusColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Cyan.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = issue.bodySystem,
                        color = Cyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text("Intensity: ${issue.intensity}/10", color = if (issue.intensity >= 7) Color(0xFFEF5350) else Green, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = issue.title,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (issue.description.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = issue.description,
                    color = LightText,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Place, null, tint = LightText, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(issue.bodyLocation.ifBlank { "Not specified" }, color = LightText, fontSize = 12.sp)
                Spacer(Modifier.width(16.dp))
                Icon(Icons.Default.Schedule, null, tint = LightText, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text("Started: $dateStr", color = LightText, fontSize = 12.sp)
            }

            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.07f)))
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Frequency: ${issue.frequency}", color = LightText, fontSize = 11.sp, modifier = Modifier.weight(1f))

                IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Edit, "Edit", tint = LightText, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Default.Delete, "Delete", tint = Color(0xFFEF5350), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditHealthIssueDialog(
    issue: HealthIssueEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Long, String, Int, String, String, String, String) -> Unit
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf(issue?.title ?: "") }
    var description by remember { mutableStateOf(issue?.description ?: "") }
    var bodySystem by remember { mutableStateOf(issue?.bodySystem ?: BODY_SYSTEMS_LIST.first()) }
    var discomfortType by remember { mutableStateOf(issue?.discomfortType ?: DISCOMFORM_TYPES_DEFAULT()) }
    var bodyLocation by remember { mutableStateOf(issue?.bodyLocation ?: "") }
    var startDate by remember { mutableStateOf(issue?.startDate ?: System.currentTimeMillis()) }
    var frequency by remember { mutableStateOf(issue?.frequency ?: FREQUENCIES_LIST.first()) }
    var intensity by remember { mutableFloatStateOf((issue?.intensity ?: 3).toFloat()) }
    var status by remember { mutableStateOf(issue?.status ?: "Active") }
    var improvingFactors by remember { mutableStateOf(issue?.improvingFactors ?: "") }
    var worseningFactors by remember { mutableStateOf(issue?.worseningFactors ?: "") }
    var notes by remember { mutableStateOf(issue?.notes ?: "") }

    var expandedSystem by remember { mutableStateOf(false) }
    var expandedDiscomfort by remember { mutableStateOf(false) }
    var expandedFrequency by remember { mutableStateOf(false) }
    var expandedStatus by remember { mutableStateOf(false) }

    val calendar = Calendar.getInstance().apply { timeInMillis = startDate }
    val datePickerDialog = remember {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val newCal = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth)
                }
                startDate = newCal.timeInMillis
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )
    }

    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (issue == null) "Add New Health Issue" else "Edit Health Issue", color = Color.White)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Issue Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = textFieldColors()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description / Complaint *") },
                    modifier = Modifier.fillMaxWidth().height(80.dp),
                    colors = textFieldColors()
                )

                ExposedDropdownMenuBox(
                    expanded = expandedSystem,
                    onExpandedChange = { expandedSystem = !expandedSystem }
                ) {
                    OutlinedTextField(
                        value = bodySystem,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Affected Body System") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedSystem) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true),
                        colors = textFieldColors()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedSystem,
                        onDismissRequest = { expandedSystem = false },
                        modifier = Modifier.background(CardColor)
                    ) {
                        BODY_SYSTEMS_LIST.forEach { sys ->
                            DropdownMenuItem(text = { Text(sys, color = Color.White) }, onClick = { bodySystem = sys; expandedSystem = false })
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = expandedDiscomfort,
                    onExpandedChange = { expandedDiscomfort = !expandedDiscomfort }
                ) {
                    OutlinedTextField(
                        value = discomfortType,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Discomfort Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDiscomfort) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true),
                        colors = textFieldColors()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedDiscomfort,
                        onDismissRequest = { expandedDiscomfort = false },
                        modifier = Modifier.background(CardColor)
                    ) {
                        DISCOMFORT_TYPES_LIST.forEach { type ->
                            DropdownMenuItem(text = { Text(type, color = Color.White) }, onClick = { discomfortType = type; expandedDiscomfort = false })
                        }
                    }
                }

                OutlinedTextField(
                    value = bodyLocation,
                    onValueChange = { bodyLocation = it },
                    label = { Text("Affected Body Location (e.g. Lower back, Left knee)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = textFieldColors()
                )

                OutlinedButton(
                    onClick = { datePickerDialog.show() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Icon(Icons.Default.DateRange, null, tint = Cyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Approx. Start Date: ${dateFormat.format(Date(startDate))}")
                }

                ExposedDropdownMenuBox(
                    expanded = expandedFrequency,
                    onExpandedChange = { expandedFrequency = !expandedFrequency }
                ) {
                    OutlinedTextField(
                        value = frequency,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Frequency") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedFrequency) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true),
                        colors = textFieldColors()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedFrequency,
                        onDismissRequest = { expandedFrequency = false },
                        modifier = Modifier.background(CardColor)
                    ) {
                        FREQUENCIES_LIST.forEach { freq ->
                            DropdownMenuItem(text = { Text(freq, color = Color.White) }, onClick = { frequency = freq; expandedFrequency = false })
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = expandedStatus,
                    onExpandedChange = { expandedStatus = !expandedStatus }
                ) {
                    OutlinedTextField(
                        value = status,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Status") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedStatus) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true),
                        colors = textFieldColors()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedStatus,
                        onDismissRequest = { expandedStatus = false },
                        modifier = Modifier.background(CardColor)
                    ) {
                        STATUSES_LIST.forEach { st ->
                            DropdownMenuItem(text = { Text(st, color = Color.White) }, onClick = { status = st; expandedStatus = false })
                        }
                    }
                }

                Column {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Intensity Rating", color = LightText, fontSize = 13.sp)
                        Text("${intensity.toInt()} / 10", color = if (intensity.toInt() >= 7) Color(0xFFEF5350) else Cyan, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                    Slider(
                        value = intensity,
                        onValueChange = { intensity = it },
                        valueRange = 0f..10f,
                        steps = 9,
                        colors = SliderDefaults.colors(thumbColor = Cyan, activeTrackColor = Cyan, inactiveTrackColor = LightText.copy(alpha = 0.3f))
                    )
                }

                OutlinedTextField(
                    value = improvingFactors,
                    onValueChange = { improvingFactors = it },
                    label = { Text("Factors that Improve It (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = textFieldColors()
                )

                OutlinedTextField(
                    value = worseningFactors,
                    onValueChange = { worseningFactors = it },
                    label = { Text("Factors that Worsen It (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = textFieldColors()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Additional Notes (optional)") },
                    modifier = Modifier.fillMaxWidth().height(80.dp),
                    colors = textFieldColors()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && description.isNotBlank()) {
                        onSave(title, description, bodySystem, discomfortType, bodyLocation, startDate, frequency, intensity.toInt(), status, improvingFactors, worseningFactors, notes)
                    }
                },
                enabled = title.isNotBlank() && description.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy)
            ) {
                Text("Save Issue", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = LightText)
            }
        },
        containerColor = CardColor
    )
}

@Composable
fun HealthIssueDetailDialog(
    issue: HealthIssueEntity,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatusChange: (String) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(shape = RoundedCornerShape(6.dp), color = Cyan.copy(alpha = 0.15f)) {
                        Text(issue.status, color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = RoundedCornerShape(6.dp), color = Green.copy(alpha = 0.15f)) {
                        Text(issue.bodySystem, color = Green, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(issue.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("DESCRIPTION", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text(issue.description, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp)

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("DISCOMFORT", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Text(issue.discomfortType, color = Color.White, fontSize = 13.sp)
                    }
                    Column {
                        Text("INTENSITY", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Text("${issue.intensity} / 10", color = if (issue.intensity >= 7) Color(0xFFEF5350) else Green, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("LOCATION", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Text(issue.bodyLocation.ifBlank { "Not specified" }, color = Color.White, fontSize = 13.sp)
                    }
                    Column {
                        Text("FREQUENCY", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Text(issue.frequency, color = Color.White, fontSize = 13.sp)
                    }
                }

                Text("START DATE: ${dateFormat.format(Date(issue.startDate))}", color = LightText, fontSize = 12.sp)

                if (issue.improvingFactors.isNotBlank() || issue.worseningFactors.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    if (issue.improvingFactors.isNotBlank()) {
                        Text("Improving factors: ${issue.improvingFactors}", color = Green, fontSize = 12.sp)
                    }
                    if (issue.worseningFactors.isNotBlank()) {
                        Text("Worsening factors: ${issue.worseningFactors}", color = Color(0xFFEF5350), fontSize = 12.sp)
                    }
                }

                if (issue.notes.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("NOTES", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                    Text(issue.notes, color = Color.White, fontSize = 13.sp)
                }

                Spacer(Modifier.height(4.dp))
                Text("UPDATE STATUS", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Active", "Resolved", "Recurring").forEach { st ->
                        FilterChip(
                            selected = issue.status.equals(st, ignoreCase = true),
                            onClick = { onStatusChange(st) },
                            label = { Text(st, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Cyan,
                                selectedLabelColor = Navy,
                                containerColor = DarkNavy,
                                labelColor = LightText
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFEF5350))
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onEdit) {
                    Text("Edit", color = Cyan, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy)
                ) {
                    Text("Close", fontWeight = FontWeight.Bold)
                }
            }
        },
        containerColor = CardCardColorIfNeeded
    )
}

private val CardCardColorIfNeeded = CardColor

private fun DISCOMFORM_TYPES_DEFAULT() = DISCOMFORT_TYPES_LIST.first()

@Composable
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Cyan,
    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedLabelColor = Cyan,
    unfocusedLabelColor = LightText,
    focusedContainerColor = CardColor,
    unfocusedContainerColor = CardColor
)
