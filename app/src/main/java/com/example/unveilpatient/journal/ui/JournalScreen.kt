package com.example.unveilpatient.journal.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.unveilpatient.data.local.JournalEntryEntity
import com.example.unveilpatient.data.repository.JournalRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val JournalNavy = Color(0xFF061535)
private val JournalDarkNavy = Color(0xFF030B20)
private val JournalCyan = Color(0xFF19C8E8)
private val JournalGreen = Color(0xFF50E6B0)
private val JournalLightText = Color(0xFFB8C9DD)
private val JournalCard = Color(0xFF102647)

val journalCategories = listOf(
    "Physical",
    "Emotional",
    "Behavioural",
    "Sleep",
    "Appetite",
    "General"
)

val journalMoods = listOf(
    "Happy",
    "Calm",
    "Neutral",
    "Sad",
    "Anxious",
    "Angry",
    "Stressed",
    "Other"
)

fun getCategoryColor(category: String): Color {
    return when (category) {
        "Physical" -> Color(0xFF19C8E8)
        "Emotional" -> Color(0xFF50E6B0)
        "Behavioural" -> Color(0xFFFFB74D)
        "Sleep" -> Color(0xFF7E57C2)
        "Appetite" -> Color(0xFF26A69A)
        else -> Color(0xFF4FC3F7)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JournalScreen(
    repository: JournalRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    val entries by repository.getAllEntries()
        .collectAsState(initial = emptyList())

    var selectedCategoryFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var aiFilterOnly by remember { mutableStateOf(false) }

    var showForm by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<JournalEntryEntity?>(null) }
    var showDeleteDialog by remember { mutableStateOf<JournalEntryEntity?>(null) }

    // Form fields
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("General") }
    var mood by remember { mutableStateOf("") }
    var intensity by remember { mutableFloatStateOf(5f) }
    var includeInAi by remember { mutableStateOf(false) }
    var entryTimestamp by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val filteredEntries = remember(entries, selectedCategoryFilter, searchQuery, aiFilterOnly) {
        entries.filter { entry ->
            val matchesCategory = (selectedCategoryFilter == "All") || (entry.category.equals(selectedCategoryFilter, ignoreCase = true))
            val matchesAi = !aiFilterOnly || entry.includeInAiAnalysis
            val matchesQuery = searchQuery.isBlank() ||
                    entry.title.contains(searchQuery, ignoreCase = true) ||
                    entry.description.contains(searchQuery, ignoreCase = true) ||
                    entry.category.contains(searchQuery, ignoreCase = true) ||
                    (entry.mood?.contains(searchQuery, ignoreCase = true) == true)

            matchesCategory && matchesAi && matchesQuery
        }
    }

    val groupedEntries = remember(filteredEntries) {
        groupEntriesByDate(filteredEntries)
    }

    Scaffold(
        containerColor = JournalDarkNavy,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (showForm) {
                                if (editingEntry != null) "Edit Entry" else "New Entry"
                            } else "Daily Journal",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        if (!showForm) {
                            Text(
                                text = "${entries.size} recorded ${if (entries.size == 1) "experience" else "experiences"}",
                                color = JournalLightText,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (showForm) {
                            showForm = false
                            editingEntry = null
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = JournalDarkNavy
                ),
                actions = {
                    if (!showForm) {
                        IconButton(onClick = {
                            editingEntry = null
                            title = ""
                            description = ""
                            category = "General"
                            mood = ""
                            intensity = 5f
                            includeInAi = false // Privacy requirement: OFF by default
                            entryTimestamp = System.currentTimeMillis()
                            errorMessage = null
                            showForm = true
                        }) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = "Add Entry",
                                tint = JournalCyan
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (!showForm) {
                // LIST VIEW
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    // Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        placeholder = { Text("Search entries...", color = JournalLightText.copy(alpha = 0.6f)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = JournalCyan) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Clear, contentDescription = "Clear", tint = JournalLightText)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = JournalCyan,
                            unfocusedBorderColor = JournalLightText.copy(alpha = 0.4f),
                            focusedContainerColor = JournalCard,
                            unfocusedContainerColor = JournalCard
                        )
                    )

                    // Category Filter Chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedCategoryFilter == "All" && !aiFilterOnly,
                                onClick = {
                                    selectedCategoryFilter = "All"
                                    aiFilterOnly = false
                                },
                                label = { Text("All (${entries.size})") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JournalCyan,
                                    selectedLabelColor = JournalNavy,
                                    containerColor = JournalCard,
                                    labelColor = JournalLightText
                                )
                            )
                        }

                        item {
                            FilterChip(
                                selected = aiFilterOnly,
                                onClick = { aiFilterOnly = !aiFilterOnly },
                                label = { Text("✦ AI Approved") },
                                leadingIcon = {
                                    Icon(
                                        Icons.Default.Psychology,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (aiFilterOnly) JournalNavy else JournalGreen
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = JournalGreen,
                                    selectedLabelColor = JournalNavy,
                                    containerColor = JournalCard,
                                    labelColor = JournalGreen
                                )
                            )
                        }

                        items(journalCategories) { cat ->
                            val count = entries.count { it.category.equals(cat, ignoreCase = true) }
                            FilterChip(
                                selected = selectedCategoryFilter == cat && !aiFilterOnly,
                                onClick = {
                                    selectedCategoryFilter = cat
                                    aiFilterOnly = false
                                },
                                label = { Text("$cat ($count)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = getCategoryColor(cat),
                                    selectedLabelColor = JournalNavy,
                                    containerColor = JournalCard,
                                    labelColor = JournalLightText
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    if (filteredEntries.isEmpty()) {
                        EmptyJournalState(
                            isFiltered = searchQuery.isNotEmpty() || selectedCategoryFilter != "All" || aiFilterOnly,
                            onAddFirstEntry = {
                                editingEntry = null
                                title = ""
                                description = ""
                                category = "General"
                                mood = ""
                                intensity = 5f
                                includeInAi = false
                                entryTimestamp = System.currentTimeMillis()
                                errorMessage = null
                                showForm = true
                            },
                            onClearFilters = {
                                searchQuery = ""
                                selectedCategoryFilter = "All"
                                aiFilterOnly = false
                            }
                        )
                    } else {
                        // SCROLLABLE LIST WITH DATE-BASED GROUPING
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(bottom = 80.dp)
                        ) {
                            groupedEntries.forEach { (dateHeader, entriesForDate) ->
                                item(key = "header_$dateHeader") {
                                    DateSectionHeader(dateHeader = dateHeader, count = entriesForDate.size)
                                }

                                items(
                                    items = entriesForDate,
                                    key = { it.id }
                                ) { entry ->
                                    JournalEntryCard(
                                        entry = entry,
                                        onEdit = {
                                            editingEntry = entry
                                            title = entry.title
                                            description = entry.description
                                            category = entry.category
                                            mood = entry.mood.orEmpty()
                                            intensity = (entry.intensity ?: 5).toFloat()
                                            includeInAi = entry.includeInAiAnalysis
                                            entryTimestamp = entry.entryDate
                                            errorMessage = null
                                            showForm = true
                                        },
                                        onDelete = {
                                            showDeleteDialog = entry
                                        },
                                        onAiPermissionChange = { allowed ->
                                            scope.launch {
                                                repository.updateAiPermission(entry.id, allowed)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating Action Button
                FloatingActionButton(
                    onClick = {
                        editingEntry = null
                        title = ""
                        description = ""
                        category = "General"
                        mood = ""
                        intensity = 5f
                        includeInAi = false
                        entryTimestamp = System.currentTimeMillis()
                        errorMessage = null
                        showForm = true
                    },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(24.dp),
                    containerColor = JournalCyan,
                    contentColor = JournalNavy
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Entry")
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Add Entry", fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // SCROLLABLE FORM VIEW (Fixes scrolling requirement)
                JournalForm(
                    title = title,
                    onTitleChange = { title = it },
                    description = description,
                    onDescriptionChange = { description = it },
                    category = category,
                    onCategoryChange = { category = it },
                    mood = mood,
                    onMoodChange = { mood = it },
                    intensity = intensity,
                    onIntensityChange = { intensity = it },
                    includeInAi = includeInAi,
                    onAiChange = { includeInAi = it },
                    entryTimestamp = entryTimestamp,
                    onDateChange = { entryTimestamp = it },
                    errorMessage = errorMessage,
                    isEditing = editingEntry != null,
                    onCancel = {
                        showForm = false
                        editingEntry = null
                    },
                    onSave = {
                        val finalTitle = title.ifBlank { "$category Entry" }.trim()
                        if (description.isBlank()) {
                            errorMessage = "Please enter a description of your experience."
                        } else {
                            scope.launch {
                                try {
                                    val existing = editingEntry
                                    if (existing == null) {
                                        repository.addEntry(
                                            JournalEntryEntity(
                                                title = finalTitle,
                                                description = description.trim(),
                                                category = category,
                                                mood = mood.ifBlank { null },
                                                intensity = intensity.toInt(),
                                                entryDate = entryTimestamp,
                                                includeInAiAnalysis = includeInAi
                                            )
                                        )
                                    } else {
                                        repository.updateEntry(
                                            existing.copy(
                                                title = finalTitle,
                                                description = description.trim(),
                                                category = category,
                                                mood = mood.ifBlank { null },
                                                intensity = intensity.toInt(),
                                                entryDate = entryTimestamp,
                                                includeInAiAnalysis = includeInAi
                                            )
                                        )
                                    }

                                    showForm = false
                                    editingEntry = null
                                    errorMessage = null

                                } catch (exception: Exception) {
                                    errorMessage = "Unable to save your entry. Please try again."
                                }
                            }
                        }
                    }
                )
            }
        }
    }

    showDeleteDialog?.let { entry ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("Delete Entry?", color = Color.White, fontWeight = FontWeight.Bold) },
            text = { Text("This entry will be permanently removed from your private journal.", color = JournalLightText) },
            containerColor = JournalCard,
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            repository.deleteEntry(entry)
                        }
                        showDeleteDialog = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935))
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("Cancel", color = JournalLightText)
                }
            }
        )
    }
}

@Composable
private fun DateSectionHeader(dateHeader: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(JournalCyan)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = dateHeader,
                color = JournalCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                letterSpacing = 0.5.sp
            )
        }

        Surface(
            color = JournalCard,
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "$count ${if (count == 1) "entry" else "entries"}",
                color = JournalLightText,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JournalForm(
    title: String,
    onTitleChange: (String) -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    category: String,
    onCategoryChange: (String) -> Unit,
    mood: String,
    onMoodChange: (String) -> Unit,
    intensity: Float,
    onIntensityChange: (Float) -> Unit,
    includeInAi: Boolean,
    onAiChange: (Boolean) -> Unit,
    entryTimestamp: Long,
    onDateChange: (Long) -> Unit,
    errorMessage: String?,
    isEditing: Boolean,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    val context = LocalContext.current
    val calendar = remember(entryTimestamp) {
        Calendar.getInstance().apply { timeInMillis = entryTimestamp }
    }

    val showDatePicker = {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val newCalendar = Calendar.getInstance().apply {
                    timeInMillis = entryTimestamp
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }

                // After picking date, prompt for time
                TimePickerDialog(
                    context,
                    { _, hourOfDay, minute ->
                        newCalendar.set(Calendar.HOUR_OF_DAY, hourOfDay)
                        newCalendar.set(Calendar.MINUTE, minute)
                        onDateChange(newCalendar.timeInMillis)
                    },
                    newCalendar.get(Calendar.HOUR_OF_DAY),
                    newCalendar.get(Calendar.MINUTE),
                    false
                ).show()
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    // FULLY SCROLLABLE COLUMN for form view
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {

        Text(
            text = if (isEditing) "Edit Journal Entry" else "Record an Experience",
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = "Document your observations, symptoms and personal feelings.",
            color = JournalLightText,
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(modifier = Modifier.height(18.dp))

        // Date Picker Button
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { showDatePicker() },
            colors = CardDefaults.cardColors(containerColor = JournalCard),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, JournalCyan.copy(alpha = 0.3f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CalendarToday,
                        contentDescription = "Date",
                        tint = JournalCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Entry Date & Time", color = JournalLightText, style = MaterialTheme.typography.labelSmall)
                        Text(
                            SimpleDateFormat("EEE, dd MMM yyyy 'at' hh:mm a", Locale.getDefault()).format(Date(entryTimestamp)),
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }
                Text("Change", color = JournalCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Title Field
        JournalTextField(
            value = title,
            onValueChange = onTitleChange,
            label = "Entry Title (Optional)"
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Description Field
        JournalTextField(
            value = description,
            onValueChange = onDescriptionChange,
            label = "Describe your experience*",
            minLines = 4
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Category Selection
        Text(
            "Category*",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
        Text(
            "Select the main area this observation relates to",
            color = JournalLightText,
            fontSize = 12.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            journalCategories.forEach { cat ->
                val selected = category == cat
                val catColor = getCategoryColor(cat)

                Surface(
                    onClick = { onCategoryChange(cat) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) catColor else JournalCard,
                    border = BorderStroke(1.dp, if (selected) catColor else JournalLightText.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (selected) JournalNavy else catColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = cat,
                            color = if (selected) JournalNavy else Color.White,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Mood Selection
        Text(
            "How were you feeling?",
            color = Color.White,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            journalMoods.forEach { item ->
                val selected = mood == item
                Surface(
                    onClick = { onMoodChange(if (selected) "" else item) },
                    shape = RoundedCornerShape(20.dp),
                    color = if (selected) JournalGreen else JournalCard,
                    border = BorderStroke(1.dp, if (selected) JournalGreen else JournalLightText.copy(alpha = 0.2f))
                ) {
                    Text(
                        text = item,
                        color = if (selected) JournalNavy else JournalLightText,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Intensity Slider
        val intensityLabel = when (intensity.toInt()) {
            in 0..2 -> "Mild / Low"
            in 3..5 -> "Moderate"
            in 6..8 -> "Significant"
            else -> "Severe / High"
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Intensity Rating",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )

            Text(
                "${intensity.toInt()}/10 — $intensityLabel",
                color = JournalCyan,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }

        Slider(
            value = intensity,
            onValueChange = onIntensityChange,
            valueRange = 0f..10f,
            steps = 9,
            colors = SliderDefaults.colors(
                thumbColor = JournalCyan,
                activeTrackColor = JournalCyan,
                inactiveTrackColor = JournalCard
            )
        )

        Spacer(modifier = Modifier.height(20.dp))

        // AI Permission Card (Requirement: OFF by default, patient controllable)
        Card(
            colors = CardDefaults.cardColors(containerColor = JournalCard),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, if (includeInAi) JournalGreen.copy(alpha = 0.5f) else Color.Transparent)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (includeInAi) Icons.Default.Psychology else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (includeInAi) JournalGreen else JournalLightText,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "AI Analysis Permission",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    Switch(
                        checked = includeInAi,
                        onCheckedChange = onAiChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = JournalNavy,
                            checkedTrackColor = JournalGreen,
                            uncheckedThumbColor = JournalLightText,
                            uncheckedTrackColor = JournalNavy
                        )
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (includeInAi) {
                        "Approved: This entry will be included in your private, on-device AI pattern analysis."
                    } else {
                        "Private (Default): This entry is kept strictly private and will NOT be included in AI analysis."
                    },
                    color = if (includeInAi) JournalGreen else JournalLightText,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF3E1316)),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(
                    errorMessage,
                    color = Color(0xFFFF8A80),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Save & Cancel Actions
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, JournalLightText.copy(alpha = 0.5f))
            ) {
                Text("Cancel", color = Color.White)
            }

            Button(
                onClick = onSave,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = JournalCyan,
                    contentColor = JournalNavy
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(
                    if (isEditing) "Update Entry" else "Save Entry",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@Composable
private fun JournalTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    minLines: Int = 1
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        minLines = minLines,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedBorderColor = JournalCyan,
            unfocusedBorderColor = JournalLightText.copy(alpha = 0.4f),
            focusedLabelColor = JournalCyan,
            unfocusedLabelColor = JournalLightText,
            cursorColor = JournalCyan,
            focusedContainerColor = JournalCard,
            unfocusedContainerColor = JournalCard
        )
    )
}

@Composable
private fun JournalEntryCard(
    entry: JournalEntryEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAiPermissionChange: (Boolean) -> Unit
) {
    val catColor = getCategoryColor(entry.category)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = JournalCard),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category badge
                Surface(
                    color = catColor.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(catColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = entry.category,
                            color = catColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                // Date Time Label
                Text(
                    text = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(entry.entryDate)),
                    color = JournalLightText,
                    style = MaterialTheme.typography.labelSmall
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = entry.title,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = entry.description,
                color = JournalLightText,
                fontSize = 14.sp,
                lineHeight = 20.sp
            )

            if (!entry.mood.isNullOrBlank() || entry.intensity != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    entry.mood?.takeIf { it.isNotBlank() }?.let { mood ->
                        Surface(
                            color = JournalGreen.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Mood: $mood",
                                color = JournalGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    entry.intensity?.let { intensity ->
                        Surface(
                            color = JournalCyan.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Intensity: $intensity/10",
                                color = JournalCyan,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = Color.White.copy(alpha = 0.08f)
            )

            // AI Permission Toggle directly on card
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (entry.includeInAiAnalysis) Icons.Default.Psychology else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (entry.includeInAiAnalysis) JournalGreen else JournalLightText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (entry.includeInAiAnalysis) "Approved for AI" else "Private (AI OFF)",
                        color = if (entry.includeInAiAnalysis) JournalGreen else JournalLightText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = entry.includeInAiAnalysis,
                        onCheckedChange = onAiPermissionChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = JournalNavy,
                            checkedTrackColor = JournalGreen,
                            uncheckedThumbColor = JournalLightText,
                            uncheckedTrackColor = JournalNavy
                        ),
                        modifier = Modifier.height(24.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = JournalCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = Color(0xFFFF6B6B),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyJournalState(
    isFiltered: Boolean,
    onAddFirstEntry: () -> Unit,
    onClearFilters: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 40.dp, bottom = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Surface(
                color = JournalCyan.copy(alpha = 0.12f),
                shape = CircleShape,
                modifier = Modifier.size(70.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = JournalCyan,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (isFiltered) "No matching entries found" else "Your journal starts here",
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (isFiltered)
                    "Try clearing your search or filter options to see all entries."
                else
                    "Record your daily experiences, symptoms, emotions, and changes over time.",
                color = JournalLightText,
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 16.dp),
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (isFiltered) {
                OutlinedButton(
                    onClick = onClearFilters,
                    border = BorderStroke(1.dp, JournalCyan),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = JournalCyan)
                ) {
                    Text("Clear Filters")
                }
            } else {
                Button(
                    onClick = onAddFirstEntry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JournalCyan,
                        contentColor = JournalNavy
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add First Entry", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

fun groupEntriesByDate(entries: List<JournalEntryEntity>): Map<String, List<JournalEntryEntity>> {
    val todayCal = Calendar.getInstance()
    val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

    val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(todayCal.time)
    val yesterdayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(yesterdayCal.time)

    val dateFormatKey = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val displayFormat = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault())

    return entries.groupBy { entry ->
        val entryDateStr = dateFormatKey.format(Date(entry.entryDate))
        when (entryDateStr) {
            todayStr -> "Today"
            yesterdayStr -> "Yesterday"
            else -> displayFormat.format(Date(entry.entryDate))
        }
    }
}
