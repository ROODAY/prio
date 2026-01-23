package com.prio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import com.prio.data.DocumentManager
import com.prio.data.PreferencesManager
import com.prio.domain.models.PredicateNode
import com.prio.domain.models.SortBy
import com.prio.domain.models.Tag
import com.prio.domain.models.Task
import com.prio.domain.models.TaskStatus
import com.prio.domain.models.View
import com.prio.domain.store.TaskStore
import com.prio.ui.addFilterWithMutualExclusivity
import com.prio.ui.FilterType
import com.prio.ui.toFilterTypes
import com.prio.ui.toPredicateNode

@Composable
fun TaskListScreen(
    taskStore: TaskStore,
    documentManager: DocumentManager,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val preferencesManager = remember { PreferencesManager(context) }
    
    var tasks by remember { mutableStateOf<List<Task>>(emptyList()) }
    var tags by remember { mutableStateOf<List<Tag>>(emptyList()) }
    var views by remember { mutableStateOf<List<View>>(emptyList()) }
    var selectedViewId by remember { mutableStateOf<String?>(null) }
    var showCreateViewDialog by remember { mutableStateOf(false) }
    var editingViewId by remember { mutableStateOf<String?>(null) }
    var editingTaskId by remember { mutableStateOf<String?>(null) }
    var showCreateTaskDialog by remember { mutableStateOf(false) }
    var deletingTaskId by remember { mutableStateOf<String?>(null) }
    var showReorderViewsDialog by remember { mutableStateOf(false) }
    var showDeveloperOptions by remember { mutableStateOf(false) }
    
    // Function to update tasks based on selected view
    val updateTasksForView: () -> Unit = {
        tasks = if (selectedViewId != null) {
            taskStore.getTasksForView(selectedViewId!!)
        } else {
            taskStore.getTasks()
        }
    }
    
    // Load initial tasks, tags, and views
    LaunchedEffect(Unit) {
        views = taskStore.getViews()
        tags = taskStore.getTags()
        // If no views exist, create a default "All Tasks" view
        // Check if "All Tasks" already exists to avoid duplicates
        if (views.isEmpty() || views.none { it.name == "All Tasks" }) {
            val allTasksViewId = taskStore.addView(mapOf(
                "name" to "All Tasks",
                "sortBy" to SortBy.ENTRY,
                "predicate" to PredicateNode.BooleanValue(true) // Show all tasks
            ))
            selectedViewId = allTasksViewId
            views = taskStore.getViews()
        } else {
            // Try to restore last selected view, otherwise select first view or "All Tasks"
            val lastSelectedViewId = preferencesManager.getLastSelectedViewId()
            selectedViewId = if (lastSelectedViewId != null && views.any { it.id == lastSelectedViewId }) {
                lastSelectedViewId
            } else {
                views.find { it.name == "All Tasks" }?.id ?: views.firstOrNull()?.id
            }
        }
        updateTasksForView()
    }
    
    // Subscribe to store updates
    DisposableEffect(taskStore) {
        val unsubscribe = taskStore.subscribe {
            views = taskStore.getViews()
            tags = taskStore.getTags()
            updateTasksForView()
        }
        onDispose {
            unsubscribe()
        }
    }
    
    // Update tasks when view changes and save to preferences
    LaunchedEffect(selectedViewId) {
        selectedViewId?.let { viewId ->
            preferencesManager.saveLastSelectedViewId(viewId)
        }
        updateTasksForView()
    }
    
    // Performance optimization: Pre-compute tags map for O(1) lookups
    val tagsMap = remember(tags) {
        tags.associateBy { it.id }
    }
    
    // Performance optimization: Filter tasks once and memoize
    val filteredTasks = remember(tasks) {
        tasks.filter { it.status != TaskStatus.DELETED }
    }
    
    // Show edit dialog if task is being edited
    editingTaskId?.let { taskId ->
        val task = tasks.find { it.id == taskId }
        task?.let {
            TaskEditDialog(
                task = it,
                allTags = tags,
                onDismiss = { editingTaskId = null },
                onSave = { title, description, selectedTagIds ->
                    taskStore.updateTask(taskId, mapOf(
                        "title" to title,
                        "description" to description,
                        "tagIds" to selectedTagIds
                    ))
                    editingTaskId = null
                },
                onCreateTag = { tagName ->
                    taskStore.addTag(tagName) // Returns tag ID
                }
            )
        }
    }
    
    Column(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        // Header (Google Tasks style - "Prio" centered, settings on right)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Spacer to center "Prio"
                Spacer(modifier = Modifier.width(48.dp)) // Same width as settings button
                
                // Centered title
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Prio",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                
                // Settings button
                IconButton(
                    onClick = { showDeveloperOptions = true },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        
        // Horizontal scrolling tab bar for views (Google Tasks style)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // View tabs
                views.forEach { view ->
                    val isSelected = view.id == selectedViewId
                    var showViewOptions by remember { mutableStateOf(false) }
                    var longPressHandled by remember { mutableStateOf(false) }
                    
                    Box {
                        // Use Surface instead of FilterChip for better gesture control
                        Surface(
                            modifier = Modifier
                                .pointerInput(view.id) {
                                    detectTapGestures(
                                        onTap = {
                                            if (!longPressHandled) {
                                                selectedViewId = view.id
                                            }
                                            longPressHandled = false
                                        },
                                        onLongPress = {
                                            longPressHandled = true
                                            showViewOptions = true
                                        }
                                    )
                                },
                            shape = RoundedCornerShape(20.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Text(
                                text = view.name,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1
                            )
                        }
                        
                        // View options menu (Edit or Reorder)
                        DropdownMenu(
                            expanded = showViewOptions,
                            onDismissRequest = { 
                                showViewOptions = false
                                longPressHandled = false
                            }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Edit") },
                                onClick = {
                                    editingViewId = view.id
                                    showViewOptions = false
                                    longPressHandled = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Reorder Lists") },
                                onClick = {
                                    showReorderViewsDialog = true
                                    showViewOptions = false
                                    longPressHandled = false
                                }
                            )
                        }
                    }
                }
                
                // "New List" button at the end
                FilterChip(
                    selected = false,
                    onClick = { showCreateViewDialog = true },
                    label = { 
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Text("New List")
                        }
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
        
        // Reorder views dialog (triggered by long-press on view name)
        if (showReorderViewsDialog) {
            ReorderViewsDialog(
                views = views,
                onDismiss = { showReorderViewsDialog = false },
                onReorder = { finalOrder ->
                    // Apply the final order all at once
                    val viewIds = finalOrder.map { it.id }
                    taskStore.reorderViews(viewIds)
                    views = taskStore.getViews()
                }
            )
        }
        
        // Create view dialog
        if (showCreateViewDialog) {
            CreateViewDialog(
                onDismiss = { showCreateViewDialog = false },
                onCreate = { name ->
                    val newViewId = taskStore.addView(mapOf(
                        "name" to name,
                        "sortBy" to SortBy.ENTRY,
                        "predicate" to PredicateNode.BooleanValue(true) // Default: show all tasks
                    ))
                    selectedViewId = newViewId
                    views = taskStore.getViews()
                    showCreateViewDialog = false
                }
            )
        }
        
        // Edit view dialog
        editingViewId?.let { viewId ->
            val view = views.find { it.id == viewId }
            view?.let {
                EditViewDialog(
                    view = it,
                    allTags = tags,
                    onDismiss = { editingViewId = null },
                    onSave = { name, predicate ->
                        taskStore.updateView(viewId, mapOf(
                            "name" to name,
                            "predicate" to predicate
                        ))
                        views = taskStore.getViews()
                        editingViewId = null
                    }
                )
            }
        }
        
        // Create task dialog (with recurrence option)
        if (showCreateTaskDialog) {
            CreateTaskDialog(
                initialTitle = "",
                allTags = tags,
                onDismiss = { 
                    showCreateTaskDialog = false
                },
                onCreate = { title, description, selectedTagIds, recurPattern ->
                    if (recurPattern != null) {
                        // Create recurring task
                        taskStore.createRecurringTask(
                            mapOf(
                                "title" to title,
                                "description" to description,
                                "tagIds" to selectedTagIds,
                                "due" to System.currentTimeMillis() // Default to now, user can edit later
                            ),
                            recurPattern
                        )
                    } else {
                        // Create regular task
                        taskStore.addTask(mapOf(
                            "title" to title,
                            "description" to description,
                            "tagIds" to selectedTagIds
                        ))
                    }
                    showCreateTaskDialog = false
                },
                onCreateTag = { tagName ->
                    taskStore.addTag(tagName)
                }
            )
        }
        
        // Delete recurring instance confirmation dialog
        deletingTaskId?.let { taskId ->
            val task = tasks.find { it.id == taskId }
            task?.let {
                DeleteRecurringTaskDialog(
                    task = it,
                    onDismiss = { deletingTaskId = null },
                    onDeleteThis = {
                        // Delete just this instance, generate next
                        taskStore.deleteRecurringInstance(taskId, deleteAll = false)
                        deletingTaskId = null
                    },
                    onDeleteAll = {
                        // Delete parent (stops recurrence)
                        taskStore.deleteRecurringInstance(taskId, deleteAll = true)
                        deletingTaskId = null
                    }
                )
            }
        }
        
        // Task list with FAB overlay
        Box(
            modifier = Modifier.weight(1f)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 8.dp, bottom = 88.dp) // Extra bottom padding for FAB
            ) {
                items(
                    items = filteredTasks,
                    key = { it.id }
                ) { task ->
                    // Performance optimization: Use pre-computed map instead of filtering
                    val taskTags = remember(task.tagIds, tagsMap) {
                        task.tagIds.mapNotNull { tagsMap[it] }
                    }
                    TaskItem(
                        task = task,
                        tags = taskTags,
                        onToggle = { 
                            // Check if it's a recurring instance
                            if (task.instanceOf != null) {
                                taskStore.completeRecurringInstance(task.id)
                            } else {
                                taskStore.toggleTask(task.id)
                            }
                        },
                        onEdit = { editingTaskId = task.id },
                        onDelete = { 
                            // Check if it's a recurring instance
                            if (task.instanceOf != null) {
                                deletingTaskId = task.id
                            } else {
                                taskStore.deleteTask(task.id)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    )
                }
            }
            
            // Floating Action Button for adding tasks (Google Tasks style)
            FloatingActionButton(
                onClick = { showCreateTaskDialog = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add task"
                )
            }
        }
    }
    
    // Show developer options screen
    if (showDeveloperOptions) {
        DeveloperOptionsScreen(
            documentManager = documentManager,
            taskStore = taskStore,
            onDismiss = { showDeveloperOptions = false }
        )
    }
}

@Composable
fun TaskItem(
    task: Task,
    tags: List<Tag>,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCompleted = task.status == TaskStatus.COMPLETED
    
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Checkbox (Google Tasks style - larger touch target)
        Checkbox(
            checked = isCompleted,
            onCheckedChange = { onToggle() },
            modifier = Modifier.size(24.dp)
        )
        
        // Content
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Title
            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isCompleted) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textDecoration = if (isCompleted) {
                    TextDecoration.LineThrough
                } else {
                    null
                }
            )
            
            // Description (if present)
            if (task.description.isNotBlank()) {
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    maxLines = 2
                )
            }
            
            // Tags (Google Tasks style - small chips)
            if (tags.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    tags.forEach { tag ->
                        TagChip(tag = tag)
                    }
                }
            }
        }
        
        // Delete button (only show on hover/long press in future, for now always visible)
        IconButton(
            onClick = onDelete,
            modifier = Modifier.size(40.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Delete task",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun TagChip(tag: Tag) {
    Surface(
        modifier = Modifier
            .height(20.dp)
            .clip(RoundedCornerShape(10.dp)),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Text(
            text = tag.name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            maxLines = 1
        )
    }
}

@Composable
fun TaskEditDialog(
    task: Task,
    allTags: List<Tag>,
    onDismiss: () -> Unit,
    onSave: (String, String, List<String>) -> Unit,
    onCreateTag: (String) -> String
) {
    var title by remember { mutableStateOf(task.title) }
    var description by remember { mutableStateOf(task.description) }
    var selectedTagIds by remember { mutableStateOf(task.tagIds.toSet()) }
    var newTagName by remember { mutableStateOf("") }
    var showTagInput by remember { mutableStateOf(false) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                "Edit Task",
                style = MaterialTheme.typography.titleLarge
            ) 
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Title field
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                
                // Description field
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp)
                )
                
                // Tags section
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Tags",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    // Selected tags
                    if (selectedTagIds.isNotEmpty()) {
                        WrappingRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = 6.dp,
                            verticalSpacing = 6.dp
                        ) {
                            allTags.filter { selectedTagIds.contains(it.id) }.forEach { tag ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        selectedTagIds = selectedTagIds - tag.id
                                    },
                                    label = { Text(tag.name) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Remove tag",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                    
                    // Available tags
                    if (allTags.isNotEmpty()) {
                        WrappingRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = 6.dp,
                            verticalSpacing = 6.dp
                        ) {
                            allTags.filter { !selectedTagIds.contains(it.id) }.forEach { tag ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        selectedTagIds = selectedTagIds + tag.id
                                    },
                                    label = { Text(tag.name) }
                                )
                            }
                        }
                    }
                    
                    // Add new tag
                    if (showTagInput) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newTagName,
                                onValueChange = { newTagName = it },
                                placeholder = { Text("Tag name") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                            FilledTonalButton(
                                onClick = {
                                    if (newTagName.isNotBlank()) {
                                        val tagId = onCreateTag(newTagName)
                                        selectedTagIds = selectedTagIds + tagId
                                        newTagName = ""
                                        showTagInput = false
                                    }
                                },
                                enabled = newTagName.isNotBlank(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Add")
                            }
                            TextButton(onClick = { 
                                showTagInput = false
                                newTagName = ""
                            }) {
                                Text("Cancel")
                            }
                        }
                    } else {
                        TextButton(
                            onClick = { showTagInput = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("+ Add tag")
                        }
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButton(
                onClick = {
                    if (title.isNotBlank()) {
                        onSave(title, description, selectedTagIds.toList())
                    }
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

/**
 * Stable alternative to FlowRow - wraps content using Column + Row
 * This manually wraps items into rows that fill the available width
 */
@Composable
fun WrappingRow(
    modifier: Modifier = Modifier,
    horizontalSpacing: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") verticalSpacing: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    // For simplicity and stability, use a Column with a single Row
    // This works well for tag chips in a dialog where horizontal scrolling is acceptable
    // If wrapping is needed, we can enhance this later, but for now this is stable
    // Note: verticalSpacing parameter is reserved for future wrapping implementation
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(horizontalSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        content()
    }
}

@Composable
fun FilterChip(
    filter: FilterType,
    onRemove: () -> Unit
) {
    Surface(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp)),
        color = if (filter is FilterType.NoTags) {
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        },
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = filter.getDisplayName(),
                style = MaterialTheme.typography.labelSmall,
                color = if (filter is FilterType.NoTags) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Remove filter",
                    modifier = Modifier.size(14.dp),
                    tint = if (filter is FilterType.NoTags) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }
        }
    }
}

@Composable
fun AddFilterDialog(
    allTags: List<Tag>,
    @Suppress("UNUSED_PARAMETER") existingFilters: List<FilterType>, // Kept for future use (e.g., preventing duplicate filters)
    onDismiss: () -> Unit,
    onAddFilter: (FilterType) -> Unit
) {
    var dialogState by remember { mutableStateOf<FilterDialogState>(FilterDialogState.TypeSelector) }
    
    var selectedTagId by remember { mutableStateOf<String?>(null) }
    var selectedStatus by remember { mutableStateOf<TaskStatus?>(null) }
    var selectedPriority by remember { mutableStateOf<com.prio.domain.models.TaskPriority?>(null) }
    
    // Filter type selector dialog
    if (dialogState is FilterDialogState.TypeSelector) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(
                    "Add Filter",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterTypeOptionItem(
                        name = "Has Tag",
                        description = "Tasks with this tag",
                        onClick = {
                            dialogState = FilterDialogState.TagSelector
                        }
                    )
                    FilterTypeOptionItem(
                        name = "No Tags",
                        description = "Tasks with no tags",
                        onClick = {
                            onAddFilter(FilterType.NoTags)
                            onDismiss()
                        }
                    )
                    FilterTypeOptionItem(
                        name = "Status",
                        description = "Filter by task status",
                        onClick = {
                            dialogState = FilterDialogState.StatusSelector
                        }
                    )
                    FilterTypeOptionItem(
                        name = "Priority",
                        description = "Filter by priority",
                        onClick = {
                            dialogState = FilterDialogState.PrioritySelector
                        }
                    )
                }
            },
            confirmButton = {
                // Empty confirm button - not used for type selector
                Spacer(modifier = Modifier.width(0.dp))
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
    
    // Tag selector dialog
    if (dialogState is FilterDialogState.TagSelector) {
        AlertDialog(
            onDismissRequest = {
                dialogState = FilterDialogState.TypeSelector
                selectedTagId = null
            },
            title = {
                Text(
                    "Select Tag",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(allTags.size) { index ->
                        val tag = allTags[index]
                        ViewSelectorItem(
                            name = tag.name,
                            isSelected = tag.id == selectedTagId,
                            onClick = { selectedTagId = tag.id }
                        )
                    }
                }
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        selectedTagId?.let { tagId ->
                            val tag = allTags.find { it.id == tagId }
                            if (tag != null) {
                                onAddFilter(FilterType.HasTag(tagId, tag.name))
                                onDismiss()
                            }
                        }
                    },
                    enabled = selectedTagId != null,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        dialogState = FilterDialogState.TypeSelector
                        selectedTagId = null
                    },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Back")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
    
    // Status selector dialog
    if (dialogState is FilterDialogState.StatusSelector) {
        AlertDialog(
            onDismissRequest = {
                dialogState = FilterDialogState.TypeSelector
                selectedStatus = null
            },
            title = {
                Text(
                    "Select Status",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val statuses = TaskStatus.values().filter { it != TaskStatus.DELETED }
                    items(statuses.size) { index ->
                        val status = statuses[index]
                        ViewSelectorItem(
                            name = status.name,
                            isSelected = status == selectedStatus,
                            onClick = { selectedStatus = status }
                        )
                    }
                }
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        selectedStatus?.let {
                            onAddFilter(FilterType.Status(it))
                            onDismiss()
                        }
                    },
                    enabled = selectedStatus != null,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        dialogState = FilterDialogState.TypeSelector
                        selectedStatus = null
                    },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Back")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
    
    // Priority selector dialog
    if (dialogState is FilterDialogState.PrioritySelector) {
        AlertDialog(
            onDismissRequest = {
                dialogState = FilterDialogState.TypeSelector
                selectedPriority = null
            },
            title = {
                Text(
                    "Select Priority",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val priorities = com.prio.domain.models.TaskPriority.values()
                    items(priorities.size) { index ->
                        val priority = priorities[index]
                        ViewSelectorItem(
                            name = priority.name,
                            isSelected = priority == selectedPriority,
                            onClick = { selectedPriority = priority }
                        )
                    }
                }
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        selectedPriority?.let {
                            onAddFilter(FilterType.Priority(it))
                            onDismiss()
                        }
                    },
                    enabled = selectedPriority != null,
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        dialogState = FilterDialogState.TypeSelector
                        selectedPriority = null
                    },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Back")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

private sealed class FilterDialogState {
    object TypeSelector : FilterDialogState()
    object TagSelector : FilterDialogState()
    object StatusSelector : FilterDialogState()
    object PrioritySelector : FilterDialogState()
}


@Composable
fun FilterTypeOptionItem(
    name: String,
    description: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ViewSelectorDialog(
    views: List<View>,
    selectedViewId: String?,
    onDismiss: () -> Unit,
    onViewSelected: (String?) -> Unit,
    onCreateView: () -> Unit,
    onEditView: (String) -> Unit,
    onReorderView: (String, Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                "Views",
                style = MaterialTheme.typography.titleLarge
            ) 
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(views.size) { index ->
                    val view = views[index]
                    ViewSelectorItem(
                        name = view.name,
                        isSelected = view.id == selectedViewId,
                        onClick = { onViewSelected(view.id) },
                        onEdit = { onEditView(view.id) },
                        canMoveUp = index > 0,
                        canMoveDown = index < views.size - 1,
                        onMoveUp = { onReorderView(view.id, index - 1) },
                        onMoveDown = { onReorderView(view.id, index + 1) }
                    )
                }
            }
        },
        confirmButton = {
            FilledTonalButton(
                onClick = onCreateView,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("+ New View")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Close")
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun ViewSelectorItem(
    name: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    onEdit: (() -> Unit)? = null,
    canMoveUp: Boolean = false,
    canMoveDown: Boolean = false,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onClick
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Reorder buttons
            if (canMoveUp && onMoveUp != null) {
                IconButton(
                    onClick = onMoveUp,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Move up",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            if (canMoveDown && onMoveDown != null) {
                IconButton(
                    onClick = onMoveDown,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Move down",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            // Edit button
            if (onEdit != null) {
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text("Edit")
                }
            }
        }
    }
}

@Composable
fun CreateViewDialog(
    onDismiss: () -> Unit,
    onCreate: (String) -> Unit
) {
    var viewName by remember { mutableStateOf("") }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                "Create View",
                style = MaterialTheme.typography.titleLarge
            ) 
        },
        text = {
            OutlinedTextField(
                value = viewName,
                onValueChange = { viewName = it },
                label = { Text("View name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                placeholder = { Text("e.g., Work, Personal, Today") }
            )
        },
        confirmButton = {
            FilledTonalButton(
                onClick = {
                    if (viewName.isNotBlank()) {
                        onCreate(viewName)
                    }
                },
                enabled = viewName.isNotBlank(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun EditViewDialog(
    view: View,
    allTags: List<Tag>,
    onDismiss: () -> Unit,
    onSave: (String, PredicateNode) -> Unit
) {
    var viewName by remember { mutableStateOf(view.name) }
    var filters by remember { 
        mutableStateOf(
            view.predicate.toFilterTypes(allTags.associateBy { it.id })
        )
    }
    var showAddFilterDialog by remember { mutableStateOf(false) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                "Edit View",
                style = MaterialTheme.typography.titleLarge
            ) 
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    // View name
                    OutlinedTextField(
                        value = viewName,
                        onValueChange = { viewName = it },
                        label = { Text("View name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp)
                    )
                }
                
                item {
                    // Filters section
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Filters",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        
                        // Current filters as chips
                        if (filters.isEmpty()) {
                            Text(
                                text = "No filters (shows all tasks)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            WrappingRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalSpacing = 6.dp,
                                verticalSpacing = 6.dp
                            ) {
                                filters.forEach { filter ->
                                    FilterChip(
                                        filter = filter,
                                        onRemove = {
                                            filters = filters.filter { it != filter }
                                        }
                                    )
                                }
                            }
                        }
                        
                        // Add filter button
                        TextButton(
                            onClick = { showAddFilterDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("+ Add Filter")
                        }
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButton(
                onClick = {
                    if (viewName.isNotBlank()) {
                        val predicate = filters.toPredicateNode()
                        onSave(viewName, predicate)
                    }
                },
                enabled = viewName.isNotBlank(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
    
    // Add filter dialog
    if (showAddFilterDialog) {
        AddFilterDialog(
            allTags = allTags,
            existingFilters = filters,
            onDismiss = { showAddFilterDialog = false },
            onAddFilter = { newFilter ->
                filters = addFilterWithMutualExclusivity(newFilter, filters)
                showAddFilterDialog = false
            }
        )
    }
}

/**
 * Dialog for creating a new task with recurrence option
 */
@Composable
fun CreateTaskDialog(
    initialTitle: String,
    allTags: List<Tag>,
    onDismiss: () -> Unit,
    onCreate: (String, String, List<String>, String?) -> Unit,
    onCreateTag: (String) -> String
) {
    var title by remember { mutableStateOf(initialTitle) }
    var description by remember { mutableStateOf("") }
    var selectedTagIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var newTagName by remember { mutableStateOf("") }
    var showTagInput by remember { mutableStateOf(false) }
    var selectedRecurPattern by remember { mutableStateOf<String?>(null) }
    var showRecurSelector by remember { mutableStateOf(false) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                "New Task",
                style = MaterialTheme.typography.titleLarge
            ) 
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Title field
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp)
                )
                
                // Description field
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp)
                )
                
                // Recurrence section
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Repeat",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    if (selectedRecurPattern != null) {
                        FilterChip(
                            selected = true,
                            onClick = { showRecurSelector = true },
                            label = { 
                                Text(
                                    when (selectedRecurPattern) {
                                        "daily" -> "Daily"
                                        "weekly" -> "Weekly"
                                        "monthly" -> "Monthly"
                                        else -> selectedRecurPattern ?: ""
                                    }
                                )
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove recurrence",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                    } else {
                        TextButton(
                            onClick = { showRecurSelector = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("+ Add recurrence")
                        }
                    }
                }
                
                // Tags section
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Tags",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    
                    // Selected tags
                    if (selectedTagIds.isNotEmpty()) {
                        WrappingRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = 6.dp,
                            verticalSpacing = 6.dp
                        ) {
                            allTags.filter { selectedTagIds.contains(it.id) }.forEach { tag ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        selectedTagIds = selectedTagIds - tag.id
                                    },
                                    label = { Text(tag.name) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Remove tag",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                )
                            }
                        }
                    }
                    
                    // Available tags
                    if (allTags.isNotEmpty()) {
                        WrappingRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalSpacing = 6.dp,
                            verticalSpacing = 6.dp
                        ) {
                            allTags.filter { !selectedTagIds.contains(it.id) }.forEach { tag ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        selectedTagIds = selectedTagIds + tag.id
                                    },
                                    label = { Text(tag.name) }
                                )
                            }
                        }
                    }
                    
                    // Add new tag
                    if (showTagInput) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newTagName,
                                onValueChange = { newTagName = it },
                                placeholder = { Text("Tag name") },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                            FilledTonalButton(
                                onClick = {
                                    if (newTagName.isNotBlank()) {
                                        val tagId = onCreateTag(newTagName)
                                        selectedTagIds = selectedTagIds + tagId
                                        newTagName = ""
                                        showTagInput = false
                                    }
                                },
                                enabled = newTagName.isNotBlank(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Add")
                            }
                            TextButton(onClick = { 
                                showTagInput = false
                                newTagName = ""
                            }) {
                                Text("Cancel")
                            }
                        }
                    } else {
                        TextButton(
                            onClick = { showTagInput = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("+ Add tag")
                        }
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButton(
                onClick = {
                    if (title.isNotBlank()) {
                        onCreate(title, description, selectedTagIds.toList(), selectedRecurPattern)
                    }
                },
                enabled = title.isNotBlank(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
    
    // Recurrence pattern selector
    if (showRecurSelector) {
        AlertDialog(
            onDismissRequest = { showRecurSelector = false },
            title = { Text("Repeat") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("daily", "weekly", "monthly").forEach { pattern ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedRecurPattern = pattern
                                    showRecurSelector = false
                                }
                                .padding(vertical = 12.dp, horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedRecurPattern == pattern,
                                onClick = {
                                    selectedRecurPattern = pattern
                                    showRecurSelector = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (pattern) {
                                    "daily" -> "Daily"
                                    "weekly" -> "Weekly"
                                    "monthly" -> "Monthly"
                                    else -> pattern
                                },
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                    
                    if (selectedRecurPattern != null) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        TextButton(
                            onClick = {
                                selectedRecurPattern = null
                                showRecurSelector = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Remove recurrence")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showRecurSelector = false },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Done")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

/**
 * Dialog for confirming deletion of a recurring task instance
 */
@Composable
fun DeleteRecurringTaskDialog(
    task: Task,
    onDismiss: () -> Unit,
    onDeleteThis: () -> Unit,
    onDeleteAll: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                "Delete recurring task?",
                style = MaterialTheme.typography.titleLarge
            ) 
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "\"${task.title}\"",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "This is a recurring task. What would you like to do?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Delete all future occurrences
                FilledTonalButton(
                    onClick = onDeleteAll,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    )
                ) {
                    Text("Delete all future occurrences")
                }
                
                // Delete just this occurrence
                OutlinedButton(
                    onClick = onDeleteThis,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("Delete this occurrence only")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}

/**
 * Dialog for reordering views with drag-to-reorder functionality
 */
@Composable
fun ReorderViewsDialog(
    views: List<View>,
    onDismiss: () -> Unit,
    onReorder: (List<View>) -> Unit
) {
    var reorderedViews by remember { mutableStateOf(views) }
    var draggedViewId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    var draggedItemStartIndex by remember { mutableStateOf<Int?>(null) }
    var draggedItemCurrentIndex by remember { mutableStateOf<Int?>(null) }
    
    // Initialize reorderedViews when views change
    LaunchedEffect(views) {
        reorderedViews = views
    }
    
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Text(
                "Reorder Lists",
                style = MaterialTheme.typography.titleLarge
            ) 
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                reorderedViews.forEachIndexed { index, view ->
                    val isDragged = draggedViewId == view.id
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = if (isDragged) dragOffsetY.dp else 0.dp)
                            .pointerInput(view.id) {
                                var localStartIndex: Int? = null
                                var localCurrentIndex: Int? = null
                                var localOffsetY = 0f
                                
                                detectDragGestures(
                                    onDragStart = {
                                        // Use the loop index as the start position
                                        localStartIndex = index
                                        localCurrentIndex = index
                                        localOffsetY = 0f
                                        draggedViewId = view.id
                                        draggedItemStartIndex = index
                                        draggedItemCurrentIndex = index
                                        dragOffsetY = 0f
                                    },
                                    onDrag = { _, dragAmount ->
                                        localOffsetY += dragAmount.y
                                        dragOffsetY = localOffsetY
                                        
                                        // Calculate target index based on cumulative offset from start position
                                        val itemHeight = 60f
                                        val startIdx = localStartIndex ?: return@detectDragGestures
                                        val currentIdx = localCurrentIndex ?: return@detectDragGestures
                                        
                                        val indexDelta = (localOffsetY / itemHeight).toInt()
                                        val targetIndex = (startIdx + indexDelta)
                                            .coerceIn(0, reorderedViews.size - 1)
                                        
                                        // Only reorder when target index is different from current tracked position
                                        if (targetIndex != currentIdx) {
                                            // Update local tracking
                                            localCurrentIndex = targetIndex
                                            draggedItemCurrentIndex = targetIndex
                                            
                                            // Reorder in the list
                                            val newList = reorderedViews.toMutableList()
                                            val item = newList.removeAt(currentIdx)
                                            newList.add(targetIndex, item)
                                            reorderedViews = newList
                                            
                                            // Adjust offset to account for the item moving to new position
                                            val positionChange = targetIndex - currentIdx
                                            localOffsetY -= positionChange * itemHeight
                                            dragOffsetY = localOffsetY
                                        }
                                    },
                                    onDragEnd = {
                                        draggedViewId = null
                                        dragOffsetY = 0f
                                        draggedItemStartIndex = null
                                        draggedItemCurrentIndex = null
                                    }
                                )
                            }
                            .background(
                                if (isDragged) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                RoundedCornerShape(8.dp)
                            )
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Drag handle (text-based)
                        Text(
                            text = "⋮⋮",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        
                        // View name
                        Text(
                            text = view.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButton(
                onClick = {
                    // Apply the final order all at once
                    onReorder(reorderedViews)
                    onDismiss()
                },
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(20.dp)
            ) {
                Text("Cancel")
            }
        },
        shape = RoundedCornerShape(24.dp)
    )
}
