package com.prio.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.prio.data.DataExportImport
import com.prio.data.DocumentManager
import com.prio.data.GoogleTasksImporter
import com.prio.data.TestDataGenerator
import com.prio.domain.store.TaskStore
import java.io.File

/**
 * Import mode for external imports
 */
enum class ImportMode {
    ADD,    // Add to existing data
    REPLACE // Replace all existing data
}

/**
 * Developer Options Screen
 * Provides tools for testing and data management (dev-only)
 */
@Composable
fun DeveloperOptionsScreen(
    documentManager: DocumentManager,
    taskStore: TaskStore,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var showTestDataDialog by remember { mutableStateOf(false) }
    var showWipeConfirmDialog by remember { mutableStateOf(false) }
    var showExportFormatDialog by remember { mutableStateOf(false) }
    var showRestoreFormatDialog by remember { mutableStateOf(false) }
    var showImportModeDialog by remember { mutableStateOf(false) }
    
    // Remember selected format for restore
    var selectedRestoreFormat by remember { mutableStateOf<DataExportImport.ExportFormat?>(null) }
    var selectedGoogleTasksFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectedImportMode by remember { mutableStateOf<ImportMode?>(null) }
    var showImportProgressDialog by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    
    // Export file picker launchers (one for each format to avoid deprecation warning)
    val exportBinaryFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        uri?.let {
            try {
                val result = DataExportImport.exportBinaryToUri(context, documentManager, it)
                Toast.makeText(
                    context,
                    "Exported successfully (${formatFileSize(result.sizeBytes)})",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "Export failed: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    
    val exportJsonFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let {
            try {
                val result = DataExportImport.exportJsonToUri(context, documentManager, it)
                Toast.makeText(
                    context,
                    "Exported successfully (${formatFileSize(result.sizeBytes)})",
                    Toast.LENGTH_LONG
                ).show()
            } catch (e: Exception) {
                Toast.makeText(
                    context,
                    "Export failed: ${e.message}",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    
    // Restore backup file picker launcher
    val restoreFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedRestoreFormat?.let { format ->
                try {
                    val result = when (format) {
                        DataExportImport.ExportFormat.BINARY -> {
                            DataExportImport.importBinaryFromUri(context, documentManager, it)
                        }
                        DataExportImport.ExportFormat.JSON -> {
                            DataExportImport.importJsonFromUri(context, documentManager, it)
                        }
                    }
                    if (result.success) {
                        taskStore.refresh()
                        Toast.makeText(
                            context,
                            "Restored ${result.tasksCount} tasks, ${result.tagsCount} tags, ${result.viewsCount} views",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        Toast.makeText(
                            context,
                            "Restore failed: ${result.error}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        "Restore failed: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            selectedRestoreFormat = null
        }
    }
    
    // Google Tasks import file picker launcher
    val googleTasksFilePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            selectedGoogleTasksFileUri = it
            showImportModeDialog = true
        }
    }
    
    // Handle Android back button
    BackHandler {
        onDismiss()
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        // Header
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back"
                    )
                }
                Text(
                    text = "Developer Options",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }
        
        // Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Test Data Generation Section
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Test Data",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Generate test data to stress test the system. This will REPLACE all existing data.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showTestDataDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Test Data")
                    }
                }
            }
            
            // Backup Section
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Backup",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Export and restore your Prio data",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    // Export Backup
                    OutlinedButton(
                        onClick = { showExportFormatDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Export Backup")
                    }
                    
                    // Restore Backup
                    OutlinedButton(
                        onClick = { showRestoreFormatDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Restore Backup")
                    }
                }
            }
            
            // Import Section
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Import",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Import data from other sources",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    // Import from Google Tasks
                    OutlinedButton(
                        onClick = {
                            googleTasksFilePickerLauncher.launch("application/json")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Import from Google Tasks")
                    }
                }
            }
            
            // Wipe Data Section
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Danger Zone",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    
                    // Wipe Data
                    OutlinedButton(
                        onClick = { showWipeConfirmDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Wipe All Data")
                    }
                }
            }
        }
    }
    
    // Dialogs
    if (showTestDataDialog) {
        TestDataGeneratorDialog(
            onDismiss = { showTestDataDialog = false },
            onGenerate = { config ->
                try {
                    val result = TestDataGenerator.generateTestData(documentManager, config)
                    taskStore.refresh() // Notify UI to refresh
                    Toast.makeText(
                        context,
                        "Generated ${result.tasksCreated} tasks, ${result.tagsCreated} tags, ${result.viewsCreated} views in ${result.timeMs}ms",
                        Toast.LENGTH_LONG
                    ).show()
                    showTestDataDialog = false
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        "Generation failed: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }
    
    if (showWipeConfirmDialog) {
        WipeDataConfirmDialog(
            onDismiss = { showWipeConfirmDialog = false },
            onConfirm = {
                try {
                    documentManager.wipeAllData()
                    taskStore.refresh() // Notify UI to refresh
                    Toast.makeText(context, "All data wiped", Toast.LENGTH_SHORT).show()
                    showWipeConfirmDialog = false
                } catch (e: Exception) {
                    Toast.makeText(
                        context,
                        "Wipe failed: ${e.message}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }
    
    if (showExportFormatDialog) {
        ExportFormatDialog(
            onDismiss = { showExportFormatDialog = false },
            onSelectFormat = { format ->
                showExportFormatDialog = false
                // Launch file picker with appropriate file name and launcher
                when (format) {
                    DataExportImport.ExportFormat.BINARY -> {
                        exportBinaryFilePickerLauncher.launch("prio_backup.automerge")
                    }
                    DataExportImport.ExportFormat.JSON -> {
                        exportJsonFilePickerLauncher.launch("prio_backup.json")
                    }
                }
            }
        )
    }
    
    if (showRestoreFormatDialog) {
        RestoreFormatDialog(
            onDismiss = { showRestoreFormatDialog = false },
            onSelectFormat = { format ->
                selectedRestoreFormat = format
                showRestoreFormatDialog = false
                // Launch file picker with appropriate MIME type
                val mimeType = when (format) {
                    DataExportImport.ExportFormat.BINARY -> "application/octet-stream"
                    DataExportImport.ExportFormat.JSON -> "application/json"
                }
                restoreFilePickerLauncher.launch(mimeType)
            }
        )
    }
    
    if (showImportModeDialog && selectedGoogleTasksFileUri != null) {
        ImportModeDialog(
            onDismiss = {
                showImportModeDialog = false
                selectedGoogleTasksFileUri = null
            },
            onSelectMode = { mode: ImportMode ->
                selectedImportMode = mode
                showImportModeDialog = false
                
                // Perform import in background
                selectedGoogleTasksFileUri?.let { uri ->
                    showImportProgressDialog = true
                    
                    coroutineScope.launch {
                        try {
                            val result = withContext(Dispatchers.IO) {
                                GoogleTasksImporter.importGoogleTasks(
                                    context = context,
                                    documentManager = documentManager,
                                    taskStore = taskStore,
                                    jsonUri = uri,
                                    replaceExisting = (mode == ImportMode.REPLACE)
                                )
                            }
                            
                            showImportProgressDialog = false
                            
                            if (result.success) {
                                Toast.makeText(
                                    context,
                                    "Imported ${result.viewsCreated} lists, ${result.tasksCreated} tasks, ${result.tagsCreated} tags",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else {
                                Toast.makeText(
                                    context,
                                    "Import failed: ${result.error}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        } catch (e: Exception) {
                            showImportProgressDialog = false
                            Toast.makeText(
                                context,
                                "Import failed: ${e.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        } finally {
                            selectedGoogleTasksFileUri = null
                            selectedImportMode = null
                        }
                    }
                }
            }
        )
    }
    
    // Import progress dialog
    if (showImportProgressDialog) {
        AlertDialog(
            onDismissRequest = { /* Don't allow dismissing during import */ },
            title = { Text("Importing Google Tasks") },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(48.dp)
                    )
                }
            },
            confirmButton = { /* No button during import */ }
        )
    }
}

/**
 * Test Data Generator Dialog
 */
@Composable
fun TestDataGeneratorDialog(
    onDismiss: () -> Unit,
    onGenerate: (TestDataGenerator.Config) -> Unit
) {
    var numTasks by remember { mutableStateOf("100") }
    var numTags by remember { mutableStateOf("10") }
    var numViews by remember { mutableStateOf("5") }
    var tagDistribution by remember { mutableStateOf("0.7") }
    var completedRatio by remember { mutableStateOf("0.2") }
    var withDueDates by remember { mutableStateOf("0.5") }
    var withPriorities by remember { mutableStateOf("0.4") }
    var recurringRatio by remember { mutableStateOf("0.1") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Generate Test Data") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = numTasks,
                    onValueChange = { numTasks = it },
                    label = { Text("Number of Tasks") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = numTags,
                    onValueChange = { numTags = it },
                    label = { Text("Number of Tags") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = numViews,
                    onValueChange = { numViews = it },
                    label = { Text("Number of Views") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = tagDistribution,
                    onValueChange = { tagDistribution = it },
                    label = { Text("Tag Distribution (0.0-1.0)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = completedRatio,
                    onValueChange = { completedRatio = it },
                    label = { Text("Completed Ratio (0.0-1.0)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = withDueDates,
                    onValueChange = { withDueDates = it },
                    label = { Text("Tasks with Due Dates (0.0-1.0)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = withPriorities,
                    onValueChange = { withPriorities = it },
                    label = { Text("Tasks with Priorities (0.0-1.0)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = recurringRatio,
                    onValueChange = { recurringRatio = it },
                    label = { Text("Recurring Ratio (0.0-1.0)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val config = TestDataGenerator.Config(
                        numTasks = numTasks.toIntOrNull() ?: 100,
                        numTags = numTags.toIntOrNull() ?: 10,
                        numViews = numViews.toIntOrNull() ?: 5,
                        tagDistribution = tagDistribution.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.7f,
                        completedRatio = completedRatio.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.2f,
                        withDueDates = withDueDates.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.5f,
                        withPriorities = withPriorities.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.4f,
                        recurringRatio = recurringRatio.toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.1f
                    )
                    onGenerate(config)
                }
            ) {
                Text("Generate")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Wipe Data Confirmation Dialog
 */
@Composable
fun WipeDataConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
        },
        title = { Text("Wipe All Data?") },
        text = {
            Text("This will permanently delete all tasks, tags, and views. This action cannot be undone.")
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error
                )
            ) {
                Text("Wipe All Data")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Export Format Selection Dialog
 */
@Composable
fun ExportFormatDialog(
    onDismiss: () -> Unit,
    onSelectFormat: (DataExportImport.ExportFormat) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Export Format") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Choose the format for your export:")
                Spacer(Modifier.height(8.dp))
                
                // Binary option
                OutlinedButton(
                    onClick = { onSelectFormat(DataExportImport.ExportFormat.BINARY) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.Start,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Binary (.automerge)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Fast, preserves full history, smaller file size",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                
                // JSON option
                OutlinedButton(
                    onClick = { onSelectFormat(DataExportImport.ExportFormat.JSON) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.Start,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("JSON (.json)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Portable, human-readable, fixable",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Restore Format Selection Dialog
 */
@Composable
fun RestoreFormatDialog(
    onDismiss: () -> Unit,
    onSelectFormat: (DataExportImport.ExportFormat) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Restore Format") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Choose the format of the backup file you want to restore:")
                Spacer(Modifier.height(8.dp))
                
                // Binary option
                OutlinedButton(
                    onClick = { onSelectFormat(DataExportImport.ExportFormat.BINARY) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Binary (.automerge)")
                }
                
                // JSON option
                OutlinedButton(
                    onClick = { onSelectFormat(DataExportImport.ExportFormat.JSON) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("JSON (.json)")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Import Mode Selection Dialog (Add vs Replace)
 */
@Composable
fun ImportModeDialog(
    onDismiss: () -> Unit,
    onSelectMode: (ImportMode) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import Mode") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("How would you like to import the data?")
                Spacer(Modifier.height(8.dp))
                
                // Add option
                OutlinedButton(
                    onClick = { onSelectMode(ImportMode.ADD) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.Start,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Add to existing data", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Imported data will be added alongside your current tasks",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
                
                // Replace option
                OutlinedButton(
                    onClick = { onSelectMode(ImportMode.REPLACE) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Column(
                        horizontalAlignment = Alignment.Start,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Replace all data", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "This will delete all existing data before importing",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

/**
 * Format file size for display
 */
private fun formatFileSize(bytes: Long): String {
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    return when {
        mb >= 1.0 -> String.format("%.2f MB", mb)
        kb >= 1.0 -> String.format("%.2f KB", kb)
        else -> "$bytes bytes"
    }
}
