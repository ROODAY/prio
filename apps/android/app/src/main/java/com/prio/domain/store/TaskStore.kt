package com.prio.domain.store

import com.prio.domain.models.Task
import com.prio.domain.models.Tag
import com.prio.domain.models.View

/**
 * Store Contract (UI Talks Only to This)
 *
 * This interface defines the single API that UI components use to interact with app state.
 * All mutations go through TaskStore - UI never directly mutates tasks.
 */
interface TaskStore {
    // Task operations
    fun getTasks(): List<Task>
    fun getTaskById(id: String): Task?
    fun addTask(task: PartialTask): String // Returns task ID
    fun updateTask(id: String, updates: PartialTask): Unit
    fun deleteTask(id: String): Unit // Soft delete (status = "deleted")
    fun toggleTask(id: String): Unit

    // Recurrence (Phase 1)
    fun createRecurringTask(task: PartialTask, recurPattern: String): String // Returns parent task ID
    fun generateRecurringInstances(parentTaskId: String, until: Long? = null): Unit // Generate instances up to date
    fun completeRecurringInstance(instanceId: String): Unit // Complete instance, generate next if needed
    fun deleteRecurringInstance(instanceId: String, deleteAll: Boolean): Unit // Delete instance with option to delete all future

    // Tag operations
    fun getTags(): List<Tag>
    fun getTagById(id: String): Tag?
    fun getTagByName(name: String): Tag?
    fun addTag(name: String): String // Returns tag ID
    fun getOrAddTagByName(name: String): String // Returns tag ID

    // View operations
    fun getViews(): List<View>
    fun getViewById(id: String): View?
    fun addView(view: PartialView): String // Returns view ID
    fun updateView(id: String, updates: PartialView): Unit
    fun reorderView(viewId: String, newIndex: Int): Unit // Reorder view in list
    fun reorderViews(viewIds: List<String>): Unit // Reorder all views to match the provided order

    // Filtering & querying
    fun getTasksForView(viewId: String): List<Task> // Applies predicate + sorting
    // Internally: parses predicate, evaluates against all tasks, applies sorting

    // Reactivity
    fun subscribe(cb: () -> Unit): () -> Unit // Unsubscribe function
    fun refresh(): Unit // Force refresh/notify subscribers (useful after external changes like wipe/import)
}

/**
 * Partial task for updates (all fields optional)
 */
typealias PartialTask = Map<String, Any?>

/**
 * Partial view for updates (all fields optional)
 */
typealias PartialView = Map<String, Any?>
