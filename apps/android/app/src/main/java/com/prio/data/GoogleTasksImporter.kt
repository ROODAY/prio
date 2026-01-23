package com.prio.data

import android.content.Context
import android.net.Uri
import com.prio.domain.models.*
import com.prio.domain.store.TaskStore
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

/**
 * Imports data from Google Tasks JSON export format
 * 
 * Maps Google Tasks lists to Views with tag filters, and tasks to Tasks
 */
object GoogleTasksImporter {
    private val iso8601Format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    
    /**
     * Import result
     */
    data class ImportResult(
        val success: Boolean,
        val viewsCreated: Int,
        val tasksCreated: Int,
        val tagsCreated: Int,
        val error: String? = null
    )
    
    /**
     * Data classes for parsing Google Tasks JSON
     */
    private data class GoogleTasksData(
        val lists: List<GoogleTasksList>
    )
    
    private data class GoogleTasksList(
        val id: String,
        val title: String,
        val updated: String,
        val tasks: List<GoogleTasksTask>
    )
    
    private data class GoogleTasksTask(
        val id: String,
        val title: String,
        val notes: String?,
        val status: String, // "needsAction" | "completed"
        val created: String,
        val updated: String,
        val completed: String?,
        val starred: Boolean?,
        val starTime: String?,
        val scheduledTime: List<ScheduledTime>?
    )
    
    private data class ScheduledTime(
        val current: Boolean,
        val start: String // ISO 8601 timestamp
    )
    
    /**
     * Import Google Tasks data from JSON file
     * 
     * @param context Android context
     * @param documentManager Document manager
     * @param taskStore Task store (for creating tags/views)
     * @param jsonUri URI of the JSON file
     * @param replaceExisting If true, wipes existing data before import
     * @return ImportResult with counts and success status
     */
    fun importGoogleTasks(
        context: Context,
        documentManager: DocumentManager,
        taskStore: TaskStore,
        jsonUri: Uri,
        replaceExisting: Boolean = false
    ): ImportResult {
        return try {
            // Read JSON from URI
            val jsonString = context.contentResolver.openInputStream(jsonUri)?.use { inputStream ->
                inputStream.bufferedReader().use { it.readText() }
            } ?: throw Exception("Failed to open input stream")
            
            val json = JSONObject(jsonString)
            
            // Validate it's Google Tasks format
            if (json.optString("kind") != "tasks#taskLists") {
                return ImportResult(
                    success = false,
                    viewsCreated = 0,
                    tasksCreated = 0,
                    tagsCreated = 0,
                    error = "Invalid Google Tasks export format"
                )
            }
            
            // Parse JSON structure
            val googleTasksData = parseGoogleTasksJson(json)
            
            // If replace, wipe existing data
            if (replaceExisting) {
                documentManager.wipeAllData()
                taskStore.refresh()
            }
            
            // Process all lists
            val allTasks = mutableListOf<Task>()
            val allViews = mutableListOf<View>()
            var tagsCreatedCount = 0
            
            // Get or create "starred" tag if any task is starred
            val hasStarredTasks = googleTasksData.lists.any { list ->
                list.tasks.any { it.starred == true }
            }
            val starredTagId = if (hasStarredTasks) {
                val existingStarred = taskStore.getTagByName("starred")
                if (existingStarred == null) {
                    tagsCreatedCount++
                }
                taskStore.getOrAddTagByName("starred")
            } else {
                null
            }
            
            // Process each list
            googleTasksData.lists.forEach { gtList ->
                // Get or create tag for this list (getOrAddTagByName creates and saves it)
                val existingListTag = taskStore.getTagByName(gtList.title)
                val listTagId = taskStore.getOrAddTagByName(gtList.title)
                if (existingListTag == null) {
                    tagsCreatedCount++
                }
                
                // Convert tasks in this list
                val listTasks = gtList.tasks.map { gtTask ->
                    convertTaskToTask(
                        gtTask = gtTask,
                        listTagId = listTagId,
                        starredTagId = starredTagId,
                        documentManager = documentManager
                    )
                }
                
                // Create view for this list
                val view = View(
                    id = documentManager.generateId(),
                    name = gtList.title,
                    sortBy = SortBy.ENTRY,
                    predicate = PredicateNode.Tag(listTagId),
                    tagIds = listOf(listTagId),
                    customSortOrder = null,
                    dueStart = null,
                    dueEnd = null,
                    priorities = null
                )
                
                allTasks.addAll(listTasks)
                allViews.add(view)
            }
            
            // Batch insert tasks and views (tags are already created by getOrAddTagByName)
            val document = documentManager.getDocument()
            document.startTransaction().use { tx ->
                // Insert all tasks
                if (allTasks.isNotEmpty()) {
                    AutomergeConverter.batchInsertTasks(document, tx, allTasks)
                }
                
                // Insert all views
                if (allViews.isNotEmpty()) {
                    AutomergeConverter.batchInsertViews(document, tx, allViews)
                }
                
                tx.commit()
            }
            
            documentManager.save()
            taskStore.refresh()
            
            ImportResult(
                success = true,
                viewsCreated = allViews.size,
                tasksCreated = allTasks.size,
                tagsCreated = tagsCreatedCount
            )
        } catch (e: Exception) {
            ImportResult(
                success = false,
                viewsCreated = 0,
                tasksCreated = 0,
                tagsCreated = 0,
                error = "Import failed: ${e.message}"
            )
        }
    }
    
    /**
     * Parse Google Tasks JSON structure
     */
    private fun parseGoogleTasksJson(json: JSONObject): GoogleTasksData {
        val itemsArray = json.getJSONArray("items")
        val lists = mutableListOf<GoogleTasksList>()
        
        for (i in 0 until itemsArray.length()) {
            val listJson = itemsArray.getJSONObject(i)
            val tasksArray = listJson.getJSONArray("items")
            val tasks = mutableListOf<GoogleTasksTask>()
            
            for (j in 0 until tasksArray.length()) {
                val taskJson = tasksArray.getJSONObject(j)
                tasks.add(parseTask(taskJson))
            }
            
            lists.add(
                GoogleTasksList(
                    id = listJson.getString("id"),
                    title = listJson.getString("title"),
                    updated = listJson.optString("updated", ""),
                    tasks = tasks
                )
            )
        }
        
        return GoogleTasksData(lists = lists)
    }
    
    /**
     * Parse a single task from JSON
     */
    private fun parseTask(taskJson: JSONObject): GoogleTasksTask {
        val scheduledTimeList = if (taskJson.has("scheduled_time")) {
            val scheduledArray = taskJson.getJSONArray("scheduled_time")
            val list = mutableListOf<ScheduledTime>()
            for (i in 0 until scheduledArray.length()) {
                val stJson = scheduledArray.getJSONObject(i)
                list.add(
                    ScheduledTime(
                        current = stJson.optBoolean("current", true),
                        start = stJson.getString("start")
                    )
                )
            }
            list
        } else {
            null
        }
        
        return GoogleTasksTask(
            id = taskJson.getString("id"),
            title = taskJson.optString("title", "Untitled Task"),
            notes = if (taskJson.has("notes")) taskJson.optString("notes") else null,
            status = taskJson.optString("status", "needsAction"),
            created = taskJson.getString("created"),
            updated = taskJson.getString("updated"),
            completed = if (taskJson.has("completed")) taskJson.optString("completed") else null,
            starred = if (taskJson.has("starred")) taskJson.optBoolean("starred", false) else null,
            starTime = if (taskJson.has("star_time")) taskJson.optString("star_time") else null,
            scheduledTime = scheduledTimeList
        )
    }
    
    /**
     * Convert Google Tasks task to our Task model
     */
    private fun convertTaskToTask(
        gtTask: GoogleTasksTask,
        listTagId: String,
        starredTagId: String?,
        documentManager: DocumentManager
    ): Task {
        // Convert status
        val status = when (gtTask.status) {
            "completed" -> TaskStatus.COMPLETED
            "needsAction" -> TaskStatus.PENDING
            else -> TaskStatus.PENDING
        }
        
        // Convert timestamps
        val entry = parseIso8601ToUnixTimestamp(gtTask.created) ?: System.currentTimeMillis()
        val updatedAt = parseIso8601ToUnixTimestamp(gtTask.updated) ?: entry
        
        // Convert due date from scheduled_time
        val due = gtTask.scheduledTime?.firstOrNull()?.start?.let {
            parseIso8601ToUnixTimestamp(it)
        }
        
        // Build tagIds list
        val tagIds = mutableListOf<String>()
        tagIds.add(listTagId) // Always add list tag
        if (gtTask.starred == true && starredTagId != null) {
            tagIds.add(starredTagId) // Add starred tag if starred
        }
        
        return Task(
            id = documentManager.generateId(),
            title = gtTask.title,
            description = gtTask.notes ?: "",
            status = status,
            priority = null, // No priority in Google Tasks
            due = due,
            entry = entry,
            updatedAt = updatedAt,
            tagIds = tagIds,
            recur = null, // No recurrence in export
            parentId = null,
            instanceOf = null
        )
    }
    
    /**
     * Parse ISO 8601 timestamp to Unix timestamp (milliseconds)
     * Handles formats like "2026-01-21T02:31:02.713226Z"
     */
    private fun parseIso8601ToUnixTimestamp(iso8601: String): Long? {
        return try {
            // Try parsing with milliseconds
            iso8601Format.parse(iso8601)?.time
        } catch (e: Exception) {
            try {
                // Try parsing without milliseconds
                val formatWithoutMs = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                formatWithoutMs.parse(iso8601)?.time
            } catch (e2: Exception) {
                null
            }
        }
    }
}
