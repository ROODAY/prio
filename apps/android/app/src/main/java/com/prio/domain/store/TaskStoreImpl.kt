package com.prio.domain.store

import com.prio.data.DocumentManager
import com.prio.domain.models.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
// TODO: Uncomment when implementing Automerge operations
// import org.automerge.ObjectId
// import org.automerge.ObjectType
// import org.automerge.Transaction
import java.util.concurrent.CopyOnWriteArraySet
import java.util.Calendar

/**
 * TaskStoreImpl implements TaskStore using Automerge Java
 *
 * All mutations use Transaction which automatically handles persistence.
 * Subscriptions use StateFlow for reactivity.
 */
class TaskStoreImpl(
    private val documentManager: DocumentManager
) : TaskStore {
    // Always get the latest document from DocumentManager (not cached)
    // This ensures wipeAllData() and import operations work correctly
    private val document: org.automerge.Document
        get() = documentManager.getDocument()
    private val subscribers = CopyOnWriteArraySet<() -> Unit>()
    
    // StateFlow for reactive updates
    private val _updateTrigger = MutableStateFlow(0)
    val updateTrigger: StateFlow<Int> = _updateTrigger
    
    // Cache the converted AppDoc to avoid repeated conversions
    // This is invalidated whenever we mutate the document
    private var cachedAppDoc: AppDoc? = null
    private var cachedAppDocVersion: Int = -1
    
    private fun notifySubscribers() {
        _updateTrigger.value = _updateTrigger.value + 1
        // Invalidate cache when document changes
        cachedAppDoc = null
        cachedAppDocVersion = -1
        subscribers.forEach { it() }
    }
    
    private fun getDoc(): AppDoc {
        // Use cached version if available and document hasn't changed
        // Note: We can't easily detect document changes, so we invalidate on mutations
        // For reads, we'll use cache if it exists, otherwise convert
        return cachedAppDoc ?: run {
            val doc = com.prio.data.AutomergeConverter.documentToAppDoc(document)
            cachedAppDoc = doc
            doc
        }
    }
    
    // Task operations
    
    override fun getTasks(): List<Task> {
        // Ensure all recurring tasks have current instances
        checkAndReplaceAllRecurringInstances()
        
        val doc = getDoc()
        // Filter out parent tasks (status = RECURRING) - only return instances
        return doc.tasks.values
            .filter { it.status != TaskStatus.RECURRING }
            .toList()
    }
    
    override fun getTaskById(id: String): Task? {
        val doc = getDoc()
        return doc.tasks[id]
    }
    
    override fun addTask(task: PartialTask): String {
        val now = System.currentTimeMillis()
        val taskId = (task["id"] as? String) ?: documentManager.generateId()
        
        val newTask = Task(
            id = taskId,
            title = task["title"] as? String ?: "",
            description = task["description"] as? String ?: "",
            status = (task["status"] as? TaskStatus) ?: TaskStatus.PENDING,
            priority = task["priority"] as? TaskPriority,
            due = (task["due"] as? Number)?.toLong(),
            entry = (task["entry"] as? Number)?.toLong() ?: now,
            updatedAt = now,
            tagIds = (task["tagIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            recur = task["recur"] as? String,
            parentId = task["parentId"] as? String,
            instanceOf = task["instanceOf"] as? String
        )
        
        com.prio.data.AutomergeConverter.saveTask(document, newTask)
        documentManager.save()
        notifySubscribers()
        return taskId
    }
    
    override fun updateTask(id: String, updates: PartialTask) {
        val existing = getTaskById(id) ?: throw IllegalArgumentException("Task $id not found")
        
        val updatedTask = existing.copy(
            title = updates["title"] as? String ?: existing.title,
            description = updates["description"] as? String ?: existing.description,
            status = (updates["status"] as? TaskStatus) ?: existing.status,
            priority = updates["priority"] as? TaskPriority ?: existing.priority,
            due = (updates["due"] as? Number)?.toLong() ?: existing.due,
            updatedAt = System.currentTimeMillis(),
            tagIds = (updates["tagIds"] as? List<*>)?.mapNotNull { it as? String } ?: existing.tagIds,
            recur = updates["recur"] as? String ?: existing.recur,
            parentId = updates["parentId"] as? String ?: existing.parentId,
            instanceOf = updates["instanceOf"] as? String ?: existing.instanceOf
        )
        
        com.prio.data.AutomergeConverter.saveTask(document, updatedTask)
        documentManager.save()
        notifySubscribers()
    }
    
    override fun deleteTask(id: String) {
        // Soft delete (status = "deleted")
        updateTask(id, mapOf("status" to TaskStatus.DELETED))
    }
    
    override fun toggleTask(id: String) {
        val task = getTaskById(id) ?: return
        val newStatus = if (task.status == TaskStatus.COMPLETED) TaskStatus.PENDING else TaskStatus.COMPLETED
        updateTask(id, mapOf("status" to newStatus))
    }
    
    // Recurrence (Phase 1)
    
    /**
     * Creates a recurring task (parent + first instance)
     * Parent has status=RECURRING, instance has status=PENDING
     */
    override fun createRecurringTask(task: PartialTask, recurPattern: String): String {
        val now = System.currentTimeMillis()
        val parentId = (task["id"] as? String) ?: documentManager.generateId()
        val startDue = (task["due"] as? Number)?.toLong() ?: now
        
        // Create parent task
        val parentTask = Task(
            id = parentId,
            title = task["title"] as? String ?: "",
            description = task["description"] as? String ?: "",
            status = TaskStatus.RECURRING,
            priority = task["priority"] as? TaskPriority,
            due = startDue,
            entry = (task["entry"] as? Number)?.toLong() ?: now,
            updatedAt = now,
            tagIds = (task["tagIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            recur = recurPattern,
            parentId = null,
            instanceOf = null
        )
        
        com.prio.data.AutomergeConverter.saveTask(document, parentTask)
        
        // Create first instance
        val instanceId = documentManager.generateId()
        val instanceTask = Task(
            id = instanceId,
            title = parentTask.title,
            description = parentTask.description,
            status = TaskStatus.PENDING,
            priority = parentTask.priority,
            due = startDue,
            entry = now,
            updatedAt = now,
            tagIds = parentTask.tagIds,
            recur = null,
            parentId = null,
            instanceOf = parentId
        )
        
        com.prio.data.AutomergeConverter.saveTask(document, instanceTask)
        documentManager.save()
        notifySubscribers()
        
        return parentId
    }
    
    /**
     * Finds the current instance for a recurring parent task
     */
    private fun findCurrentInstance(parentId: String): Task? {
        val doc = getDoc()
        return doc.tasks.values
            .filter { it.instanceOf == parentId }
            .minByOrNull { it.due ?: Long.MAX_VALUE }
    }
    
    /**
     * Gets the recurrence boundary (when to replace instance)
     * For daily: midnight after the due date
     * For weekly: same time, next week
     * For monthly: same day/time, next month
     */
    private fun getRecurrenceBoundary(pattern: String, currentDue: Long): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = currentDue
        }
        
        return when (pattern.lowercase()) {
            "daily" -> {
                // Midnight after the due date
                calendar.apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    add(Calendar.DAY_OF_MONTH, 1) // Next midnight
                }.timeInMillis
            }
            "weekly" -> {
                // Same time, next week
                calendar.add(Calendar.WEEK_OF_YEAR, 1)
                calendar.timeInMillis
            }
            "monthly" -> {
                // Same day/time, next month
                calendar.add(Calendar.MONTH, 1)
                calendar.timeInMillis
            }
            else -> {
                // Default: daily behavior
                calendar.apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                    add(Calendar.DAY_OF_MONTH, 1)
                }.timeInMillis
            }
        }
    }
    
    /**
     * Calculates the next occurrence date from a pattern
     */
    private fun calculateNextOccurrence(pattern: String, fromDate: Long): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = fromDate
        }
        
        return when (pattern.lowercase()) {
            "daily" -> {
                calendar.add(Calendar.DAY_OF_MONTH, 1)
                calendar.timeInMillis
            }
            "weekly" -> {
                calendar.add(Calendar.WEEK_OF_YEAR, 1)
                calendar.timeInMillis
            }
            "monthly" -> {
                calendar.add(Calendar.MONTH, 1)
                calendar.timeInMillis
            }
            else -> {
                // Default: daily
                calendar.add(Calendar.DAY_OF_MONTH, 1)
                calendar.timeInMillis
            }
        }
    }
    
    /**
     * Replaces the current instance if the recurrence boundary has passed
     * Returns true if replacement occurred
     */
    fun replaceInstanceIfNeeded(parentId: String): Boolean {
        val doc = getDoc()
        val parent = doc.tasks[parentId] ?: return false
        if (parent.status != TaskStatus.RECURRING || parent.recur == null) {
            return false
        }
        
        val currentInstance = findCurrentInstance(parentId) ?: return false
        val now = System.currentTimeMillis()
        val boundary = getRecurrenceBoundary(parent.recur, currentInstance.due ?: return false)
        
        if (now >= boundary) {
            // Delete old instance (hard delete)
            com.prio.data.AutomergeConverter.deleteTask(document, currentInstance.id)
            
            // Create new instance
            val nextDue = calculateNextOccurrence(parent.recur, boundary)
            val instanceId = documentManager.generateId()
            val newInstance = Task(
                id = instanceId,
                title = parent.title,
                description = parent.description,
                status = TaskStatus.PENDING,
                priority = parent.priority,
                due = nextDue,
                entry = now,
                updatedAt = now,
                tagIds = parent.tagIds,
                recur = null,
                parentId = null,
                instanceOf = parentId
            )
            
            com.prio.data.AutomergeConverter.saveTask(document, newInstance)
            documentManager.save()
            notifySubscribers()
            return true
        }
        
        return false
    }
    
    /**
     * Ensures a current instance exists for a recurring parent (lazy generation)
     */
    fun ensureCurrentInstance(parentId: String): Task? {
        val doc = getDoc()
        val parent = doc.tasks[parentId] ?: return null
        if (parent.status != TaskStatus.RECURRING || parent.recur == null) {
            return null
        }
        
        // Check if instance exists
        val currentInstance = findCurrentInstance(parentId)
        if (currentInstance != null) {
            // Check if replacement is needed
            replaceInstanceIfNeeded(parentId)
            return findCurrentInstance(parentId)
        }
        
        // No instance exists, create one
        val now = System.currentTimeMillis()
        val startDue = parent.due ?: now
        val instanceId = documentManager.generateId()
        val newInstance = Task(
            id = instanceId,
            title = parent.title,
            description = parent.description,
            status = TaskStatus.PENDING,
            priority = parent.priority,
            due = startDue,
            entry = now,
            updatedAt = now,
            tagIds = parent.tagIds,
            recur = null,
            parentId = null,
            instanceOf = parentId
        )
        
        com.prio.data.AutomergeConverter.saveTask(document, newInstance)
        documentManager.save()
        notifySubscribers()
        
        return newInstance
    }
    
    /**
     * Legacy method - kept for interface compatibility
     * Use replaceInstanceIfNeeded() and ensureCurrentInstance() instead
     */
    override fun generateRecurringInstances(parentTaskId: String, until: Long?) {
        // For Option A (Google Tasks-like), we only maintain one instance
        // This method is kept for compatibility but does minimal work
        ensureCurrentInstance(parentTaskId)
        replaceInstanceIfNeeded(parentTaskId)
    }
    
    /**
     * Completes a recurring instance and generates the next one
     */
    override fun completeRecurringInstance(instanceId: String) {
        val instance = getTaskById(instanceId) ?: return
        if (instance.instanceOf == null) {
            // Not a recurring instance, just toggle normally
            toggleTask(instanceId)
            return
        }
        
        // Mark instance as completed
        updateTask(instanceId, mapOf("status" to TaskStatus.COMPLETED))
        
        // Generate next instance immediately (don't wait for boundary)
        val parentId = instance.instanceOf
        val parent = getTaskById(parentId) ?: return
        if (parent.status == TaskStatus.RECURRING && parent.recur != null) {
            val now = System.currentTimeMillis()
            val nextDue = calculateNextOccurrence(parent.recur, instance.due ?: now)
            val newInstanceId = documentManager.generateId()
            val newInstance = Task(
                id = newInstanceId,
                title = parent.title,
                description = parent.description,
                status = TaskStatus.PENDING,
                priority = parent.priority,
                due = nextDue,
                entry = now,
                updatedAt = now,
                tagIds = parent.tagIds,
                recur = null,
                parentId = null,
                instanceOf = parentId
            )
            
            com.prio.data.AutomergeConverter.saveTask(document, newInstance)
            documentManager.save()
            notifySubscribers()
        }
    }
    
    /**
     * Deletes a recurring instance with option to delete all future occurrences
     */
    override fun deleteRecurringInstance(instanceId: String, deleteAll: Boolean) {
        val instance = getTaskById(instanceId) ?: return
        
        if (deleteAll) {
            // Delete parent (stops recurrence)
            val parentId = instance.instanceOf
            if (parentId != null) {
                com.prio.data.AutomergeConverter.deleteTask(document, parentId)
            }
            // Delete current instance
            com.prio.data.AutomergeConverter.deleteTask(document, instanceId)
        } else {
            // Just delete this instance, generate next immediately
            val parentId = instance.instanceOf ?: return
            val parent = getTaskById(parentId) ?: return
            
            // Delete current instance
            com.prio.data.AutomergeConverter.deleteTask(document, instanceId)
            
            // Generate next instance
            if (parent.status == TaskStatus.RECURRING && parent.recur != null) {
                val now = System.currentTimeMillis()
                val nextDue = calculateNextOccurrence(parent.recur, instance.due ?: now)
                val newInstanceId = documentManager.generateId()
                val newInstance = Task(
                    id = newInstanceId,
                    title = parent.title,
                    description = parent.description,
                    status = TaskStatus.PENDING,
                    priority = parent.priority,
                    due = nextDue,
                    entry = now,
                    updatedAt = now,
                    tagIds = parent.tagIds,
                    recur = null,
                    parentId = null,
                    instanceOf = parentId
                )
                
                com.prio.data.AutomergeConverter.saveTask(document, newInstance)
            }
        }
        
        documentManager.save()
        notifySubscribers()
    }
    
    // Tag operations
    
    override fun getTags(): List<Tag> {
        val doc = getDoc()
        return doc.tags.values.toList()
    }
    
    override fun getTagById(id: String): Tag? {
        val doc = getDoc()
        return doc.tags[id]
    }
    
    override fun getTagByName(name: String): Tag? {
        return getTags().find { it.name == name }
    }
    
    override fun addTag(name: String): String {
        val now = System.currentTimeMillis()
        val tagId = documentManager.generateId()
        
        val newTag = Tag(
            id = tagId,
            name = name,
            createdAt = now
        )
        
        com.prio.data.AutomergeConverter.saveTag(document, newTag)
        documentManager.save()
        notifySubscribers()
        return tagId
    }
    
    override fun getOrAddTagByName(name: String): String {
        val existing = getTagByName(name)
        return if (existing != null) {
            existing.id
        } else {
            addTag(name)
        }
    }
    
    // View operations
    
    override fun getViews(): List<View> {
        val doc = getDoc()
        return doc.views.values.toList()
    }
    
    override fun getViewById(id: String): View? {
        val doc = getDoc()
        return doc.views[id]
    }
    
    override fun addView(view: PartialView): String {
        val viewId = (view["id"] as? String) ?: documentManager.generateId()
        val existing = getViewById(viewId)
        
        val newView = if (existing != null) {
            existing.copy(
                name = (view["name"] as? String) ?: existing.name,
                sortBy = (view["sortBy"] as? com.prio.domain.models.SortBy) ?: existing.sortBy,
                predicate = (view["predicate"] as? com.prio.domain.models.PredicateNode) ?: existing.predicate,
                tagIds = (view["tagIds"] as? List<*>)?.mapNotNull { it as? String } ?: existing.tagIds,
                customSortOrder = (view["customSortOrder"] as? Map<*, *>)?.mapKeys { it.key.toString() }?.mapValues { (it.value as? Number)?.toInt() ?: 0 } ?: existing.customSortOrder,
                dueStart = (view["dueStart"] as? Number)?.toLong() ?: existing.dueStart,
                dueEnd = (view["dueEnd"] as? Number)?.toLong() ?: existing.dueEnd,
                priorities = (view["priorities"] as? String) ?: existing.priorities
            )
        } else {
            com.prio.domain.models.View(
                id = viewId,
                name = (view["name"] as? String) ?: "",
                sortBy = (view["sortBy"] as? com.prio.domain.models.SortBy) ?: com.prio.domain.models.SortBy.ENTRY,
                predicate = (view["predicate"] as? com.prio.domain.models.PredicateNode) ?: com.prio.domain.models.PredicateNode.BooleanValue(true),
                tagIds = (view["tagIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                customSortOrder = (view["customSortOrder"] as? Map<*, *>)?.mapKeys { it.key.toString() }?.mapValues { (it.value as? Number)?.toInt() ?: 0 },
                dueStart = (view["dueStart"] as? Number)?.toLong(),
                dueEnd = (view["dueEnd"] as? Number)?.toLong(),
                priorities = view["priorities"] as? String
            )
        }
        
        com.prio.data.AutomergeConverter.saveView(document, newView)
        documentManager.save()
        notifySubscribers()
        return viewId
    }
    
    override fun updateView(id: String, updates: PartialView) {
        val existing = getViewById(id) ?: throw IllegalArgumentException("View $id not found")
        
        val updatedView = existing.copy(
            name = (updates["name"] as? String) ?: existing.name,
            sortBy = (updates["sortBy"] as? com.prio.domain.models.SortBy) ?: existing.sortBy,
            predicate = (updates["predicate"] as? com.prio.domain.models.PredicateNode) ?: existing.predicate,
            tagIds = (updates["tagIds"] as? List<*>)?.mapNotNull { it as? String } ?: existing.tagIds,
            customSortOrder = (updates["customSortOrder"] as? Map<*, *>)?.mapKeys { it.key.toString() }?.mapValues { (it.value as? Number)?.toInt() ?: 0 } ?: existing.customSortOrder,
            dueStart = (updates["dueStart"] as? Number)?.toLong() ?: existing.dueStart,
            dueEnd = (updates["dueEnd"] as? Number)?.toLong() ?: existing.dueEnd,
            priorities = (updates["priorities"] as? String) ?: existing.priorities
        )
        
        com.prio.data.AutomergeConverter.saveView(document, updatedView)
        documentManager.save()
        notifySubscribers()
    }
    
    override fun reorderView(viewId: String, newIndex: Int) {
        com.prio.data.AutomergeConverter.reorderView(document, viewId, newIndex)
        documentManager.save()
        notifySubscribers()
    }
    
    override fun reorderViews(viewIds: List<String>) {
        com.prio.data.AutomergeConverter.reorderViews(document, viewIds)
        documentManager.save()
        notifySubscribers()
    }
    
    // Filtering & querying
    
    override fun getTasksForView(viewId: String): List<Task> {
        // Ensure all recurring tasks have current instances and replace if needed
        checkAndReplaceAllRecurringInstances()
        
        val view = getViewById(viewId) ?: return emptyList()
        val doc = getDoc()
        val allTasks = doc.tasks.values.toList()
        
        // Create evaluation context
        val context = EvaluationContext(tags = doc.tags)
        
        // Filter tasks using predicate
        var filteredTasks = allTasks.filter { task ->
            evaluatePredicate(view.predicate, task, context)
        }
        
        // Filter out parent tasks (status = RECURRING) - only show instances
        filteredTasks = filteredTasks.filter { it.status != TaskStatus.RECURRING }
        
        // Apply sorting
        filteredTasks = sortTasks(filteredTasks, view.sortBy, view.customSortOrder)
        
        return filteredTasks
    }
    
    /**
     * Checks all recurring parents and replaces instances if boundaries have passed
     * Called on app startup and when viewing tasks
     */
    private fun checkAndReplaceAllRecurringInstances() {
        val doc = getDoc()
        val recurringParents = doc.tasks.values
            .filter { it.status == TaskStatus.RECURRING && it.recur != null }
        
        recurringParents.forEach { parent ->
            // Ensure instance exists
            ensureCurrentInstance(parent.id)
            // Replace if boundary passed
            replaceInstanceIfNeeded(parent.id)
        }
    }
    
    private fun sortTasks(
        tasks: List<Task>,
        sortBy: SortBy,
        customSortOrder: Map<String, Int>?
    ): List<Task> {
        return when (sortBy) {
            SortBy.DUE_DATE -> {
                tasks.sortedWith { a, b ->
                    when {
                        a.due == null && b.due == null -> 0
                        a.due == null -> 1
                        b.due == null -> -1
                        else -> a.due.compareTo(b.due)
                    }
                }
            }
            SortBy.NAME -> tasks.sortedBy { it.title }
            SortBy.ENTRY -> tasks.sortedByDescending { it.entry } // Newest first
            SortBy.CUSTOM -> {
                if (customSortOrder != null) {
                    tasks.sortedWith { a, b ->
                        val orderA = customSortOrder[a.id] ?: Int.MAX_VALUE
                        val orderB = customSortOrder[b.id] ?: Int.MAX_VALUE
                        orderA.compareTo(orderB)
                    }
                } else {
                    tasks
                }
            }
        }
    }
    
    // Reactivity
    
    override fun subscribe(cb: () -> Unit): () -> Unit {
        subscribers.add(cb)
        return { subscribers.remove(cb) }
    }
    
    override fun refresh() {
        // Invalidate cache and notify subscribers
        cachedAppDoc = null
        cachedAppDocVersion = -1
        notifySubscribers()
    }
}
