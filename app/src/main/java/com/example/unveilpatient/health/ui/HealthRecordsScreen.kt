package com.example.unveilpatient.health.ui

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.unveilpatient.data.local.HealthRecordEntity
import com.example.unveilpatient.data.repository.HealthRecordRepository
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

private val Navy = Color(0xFF061535)
private val DarkNavy = Color(0xFF030B20)
private val Cyan = Color(0xFF19C8E8)
private val Green = Color(0xFF50E6B0)
private val LightText = Color(0xFFB8C9DD)
private val CardColor = Color(0xFF102647)

val HEALTH_CATEGORIES = listOf(
    "Prescriptions",
    "Laboratory Reports",
    "Blood Tests",
    "Imaging Reports",
    "Previous Diagnoses",
    "Medical History",
    "Other Documents"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HealthRecordsScreen(
    repository: HealthRecordRepository,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()

    val records by repository.getAllRecords().collectAsState(initial = emptyList())

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf("All") }

    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<HealthRecordEntity?>(null) }

    var detailRecord by remember { mutableStateOf<HealthRecordEntity?>(null) }
    var recordToDelete by remember { mutableStateOf<HealthRecordEntity?>(null) }

    val filteredRecords = remember(records, searchQuery, selectedCategoryFilter) {
        records.filter { record ->
            val matchesCategory = selectedCategoryFilter == "All" || record.category == selectedCategoryFilter
            val matchesSearch = searchQuery.isBlank() ||
                    record.title.contains(searchQuery, ignoreCase = true) ||
                    record.notes.contains(searchQuery, ignoreCase = true) ||
                    record.category.contains(searchQuery, ignoreCase = true) ||
                    (record.documentName?.contains(searchQuery, ignoreCase = true) == true)
            matchesCategory && matchesSearch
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
                Text("Health Records", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                Text("Securely managed medical documents", color = LightText, fontSize = 12.sp)
            }
            Button(
                onClick = {
                    editingRecord = null
                    showAddEditDialog = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Record", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(14.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search records, notes or files...", color = LightText.copy(alpha = 0.6f)) },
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

        // Category Filter Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val categoriesWithAll = listOf("All") + HEALTH_CATEGORIES
            items(categoriesWithAll) { category ->
                val isSelected = selectedCategoryFilter == category
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedCategoryFilter = category },
                    label = { Text(category, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Cyan,
                        selectedLabelColor = Navy,
                        containerColor = CardColor,
                        labelColor = LightText
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        selectedBorderColor = Cyan,
                        borderColor = Color.White.copy(alpha = 0.15f)
                    )
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Records List
        if (filteredRecords.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.FolderOpen, null, tint = LightText.copy(alpha = 0.5f), modifier = Modifier.size(54.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No health records found", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(4.dp))
                    Text("Add prescriptions, lab reports or documents to keep them organised.", color = LightText, fontSize = 13.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredRecords, key = { it.id }) { record ->
                    HealthRecordItemCard(
                        record = record,
                        onClick = { detailRecord = record },
                        onEdit = {
                            editingRecord = record
                            showAddEditDialog = true
                        },
                        onDelete = { recordToDelete = record },
                        onAiPermissionChanged = { allowed ->
                            scope.launch {
                                repository.updateAiPermission(record.id, allowed)
                            }
                        }
                    )
                }
            }
        }
    }

    // Add / Edit Dialog
    if (showAddEditDialog) {
        AddEditHealthRecordDialog(
            record = editingRecord,
            onDismiss = {
                showAddEditDialog = false
                editingRecord = null
            },
            onSave = { title, category, recordDate, notes, uri, name, mimeType, includeAi ->
                scope.launch {
                    if (editingRecord == null) {
                        repository.addRecord(
                            HealthRecordEntity(
                                title = title,
                                category = category,
                                recordDate = recordDate,
                                notes = notes,
                                documentUri = uri,
                                documentName = name,
                                documentMimeType = mimeType,
                                includeInAiAnalysis = includeAi
                            )
                        )
                    } else {
                        repository.updateRecord(
                            editingRecord!!.copy(
                                title = title,
                                category = category,
                                recordDate = recordDate,
                                notes = notes,
                                documentUri = uri ?: editingRecord!!.documentUri,
                                documentName = name ?: editingRecord!!.documentName,
                                documentMimeType = mimeType ?: editingRecord!!.documentMimeType,
                                includeInAiAnalysis = includeAi
                            )
                        )
                    }
                    showAddEditDialog = false
                    editingRecord = null
                }
            }
        )
    }

    // Detail Dialog
    if (detailRecord != null) {
        HealthRecordDetailDialog(
            record = detailRecord!!,
            onDismiss = { detailRecord = null },
            onEdit = {
                val rec = detailRecord
                detailRecord = null
                editingRecord = rec
                showAddEditDialog = true
            },
            onDelete = {
                val rec = detailRecord
                detailRecord = null
                recordToDelete = rec
            },
            onAiPermissionChanged = { allowed ->
                scope.launch {
                    repository.updateAiPermission(detailRecord!!.id, allowed)
                    detailRecord = detailRecord!!.copy(includeInAiAnalysis = allowed)
                }
            }
        )
    }

    // Delete Confirmation Dialog
    if (recordToDelete != null) {
        AlertDialog(
            onDismissRequest = { recordToDelete = null },
            title = { Text("Delete Health Record") },
            text = { Text("Are you sure you want to delete \"${recordToDelete!!.title}\"? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        val rec = recordToDelete!!
                        recordToDelete = null
                        scope.launch {
                            repository.deleteRecord(rec)
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFEF5350))
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { recordToDelete = null }) {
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
fun HealthRecordItemCard(
    record: HealthRecordEntity,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAiPermissionChanged: (Boolean) -> Unit
) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy", Locale.getDefault()) }
    val dateStr = dateFormat.format(Date(record.recordDate))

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
                    color = Cyan.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = record.category,
                        color = Cyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(dateStr, color = LightText, fontSize = 12.sp)
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = record.title,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (record.notes.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = record.notes,
                    color = LightText,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!record.documentName.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AttachFile, null, tint = Green, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = record.documentName,
                        color = Green,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.07f)))
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Switch(
                        checked = record.includeInAiAnalysis,
                        onCheckedChange = onAiPermissionChanged,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Navy,
                            checkedTrackColor = Green,
                            uncheckedThumbColor = LightText,
                            uncheckedTrackColor = DarkNavy
                        ),
                        modifier = Modifier.scale(0.75f)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (record.includeInAiAnalysis) "AI Analysis Allowed" else "Private (AI Excluded)",
                        color = if (record.includeInAiAnalysis) Green else LightText,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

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
fun AddEditHealthRecordDialog(
    record: HealthRecordEntity?,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, String, String?, String?, String?, Boolean) -> Unit
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf(record?.title ?: "") }
    var category by remember { mutableStateOf(record?.category ?: HEALTH_CATEGORIES.first()) }
    var recordDate by remember { mutableStateOf(record?.recordDate ?: System.currentTimeMillis()) }
    var notes by remember { mutableStateOf(record?.notes ?: "") }
    var documentUri by remember { mutableStateOf(record?.documentUri) }
    var documentName by remember { mutableStateOf(record?.documentName) }
    var documentMimeType by remember { mutableStateOf(record?.documentMimeType) }
    var includeInAiAnalysis by remember { mutableStateOf(record?.includeInAiAnalysis ?: false) }

    var expandedCategory by remember { mutableStateOf(false) }

    val documentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}

            val name = queryFileName(context, uri) ?: uri.lastPathSegment ?: "Document"
            val mimeType = context.contentResolver.getType(uri) ?: "*/*"

            documentUri = uri.toString()
            documentName = name
            documentMimeType = mimeType
        }
    }

    val calendar = Calendar.getInstance().apply { timeInMillis = recordDate }
    val datePickerDialog = remember {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val newCal = Calendar.getInstance().apply {
                    set(year, month, dayOfMonth)
                }
                recordDate = newCal.timeInMillis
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
            Text(if (record == null) "Add Health Record" else "Edit Health Record", color = Color.White)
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
                    label = { Text("Record Title *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Cyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Cyan,
                        unfocusedLabelColor = LightText,
                        focusedContainerColor = CardColor,
                        unfocusedContainerColor = CardColor
                    )
                )

                // Category dropdown
                ExposedDropdownMenuBox(
                    expanded = expandedCategory,
                    onExpandedChange = { expandedCategory = !expandedCategory }
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedCategory) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Cyan,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedLabelColor = Cyan,
                            unfocusedLabelColor = LightText,
                            focusedContainerColor = CardColor,
                            unfocusedContainerColor = CardColor
                        )
                    )
                    ExposedDropdownMenu(
                        expanded = expandedCategory,
                        onDismissRequest = { expandedCategory = false },
                        modifier = Modifier.background(CardColor)
                    ) {
                        HEALTH_CATEGORIES.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat, color = Color.White) },
                                onClick = {
                                    category = cat
                                    expandedCategory = false
                                }
                            )
                        }
                    }
                }

                // Date selection button
                OutlinedButton(
                    onClick = { datePickerDialog.show() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                ) {
                    Icon(Icons.Default.DateRange, null, tint = Cyan)
                    Spacer(Modifier.width(8.dp))
                    Text("Date: ${dateFormat.format(Date(recordDate))}")
                }

                // Document Attachment
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkNavy, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text("Document Attachment (PDF, Image, etc.)", color = LightText, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    if (documentName != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Description, null, tint = Green, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(documentName ?: "Document", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = {
                                documentUri = null
                                documentName = null
                                documentMimeType = null
                            }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Default.Close, "Remove", tint = Color(0xFFEF5350))
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = { documentLauncher.launch(arrayOf("application/pdf", "image/*", "*/*")) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Cyan)
                        ) {
                            Icon(Icons.Default.AttachFile, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Select Document / Image")
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Observations") },
                    modifier = Modifier.fillMaxWidth().height(100.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Cyan,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Cyan,
                        unfocusedLabelColor = LightText,
                        focusedContainerColor = CardColor,
                        unfocusedContainerColor = CardColor
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = includeInAiAnalysis,
                        onCheckedChange = { includeInAiAnalysis = it },
                        colors = CheckboxDefaults.colors(checkedColor = Green, uncheckedColor = LightText)
                    )
                    Spacer(Modifier.width(4.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Include in AI Analysis", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Requires explicit permission (Health records remain separate from daily journal)", color = LightText, fontSize = 11.sp, lineHeight = 14.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, category, recordDate, notes, documentUri, documentName, documentMimeType, includeInAiAnalysis)
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy)
            ) {
                Text("Save Record", fontWeight = FontWeight.Bold)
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
fun HealthRecordDetailDialog(
    record: HealthRecordEntity,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAiPermissionChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val dateFormat = remember { SimpleDateFormat("MMMM dd, yyyy", Locale.getDefault()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Cyan.copy(alpha = 0.15f)
                ) {
                    Text(record.category, color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text(record.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.DateRange, null, tint = Cyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Date: ${dateFormat.format(Date(record.recordDate))}", color = LightText, fontSize = 13.sp)
                }

                if (record.notes.isNotBlank()) {
                    Column {
                        Text("NOTES", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(record.notes, color = Color.White, fontSize = 14.sp, lineHeight = 20.sp)
                    }
                }

                if (!record.documentUri.isNullOrBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(DarkNavy, RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text("ATTACHED DOCUMENT", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Description, null, tint = Green, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = record.documentName ?: "Document",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Button(
                                onClick = {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(Uri.parse(record.documentUri), record.documentMimeType ?: "*/*")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(intent)
                                    } catch (_: Exception) {}
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Green, contentColor = Navy),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text("View", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Switch(
                        checked = record.includeInAiAnalysis,
                        onCheckedChange = onAiPermissionChanged,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Navy,
                            checkedTrackColor = Green,
                            uncheckedThumbColor = LightText,
                            uncheckedTrackColor = DarkNavy
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Include in AI Analysis", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (record.includeInAiAnalysis) "AI has permission to analyse this record" else "Excluded from AI analysis", color = LightText, fontSize = 11.sp)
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
        containerColor = CardColor
    )
}

private fun queryFileName(context: android.content.Context, uri: Uri): String? {
    var name: String? = null
    try {
        val cursor = context.contentResolver.query(uri, null, null, null, null)
        cursor?.use {
            if (it.moveToFirst()) {
                val nameIndex = it.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) {
                    name = it.getString(nameIndex)
                }
            }
        }
    } catch (_: Exception) {}
    return name
}
