package com.prio.data

import android.content.Context
import android.net.Uri
import android.os.Environment
import com.prio.domain.models.*
import org.automerge.Document
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

/**
 * Handles export and import of app data in both binary (Automerge) and JSON formats
 * 
 * Binary format: Fast, preserves full Automerge history, smaller file size
 * JSON format: Portable, human-readable, fixable, but loses history
 */
object DataExportImport {
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)
    
    /**
     * Export result
     */
    data class ExportResult(
        val file: File,
        val format: ExportFormat,
        val sizeBytes: Long
    )
    
    /**
     * Export format
     */
    enum class ExportFormat {
        BINARY, // Automerge binary format (.automerge)
        JSON    // JSON format (.json)
    }
    
    /**
     * Import result
     */
    data class ImportResult(
        val success: Boolean,
        val format: ExportFormat?,
        val error: String? = null,
        val tasksCount: Int = 0,
        val tagsCount: Int = 0,
        val viewsCount: Int = 0
    )
    
    /**
     * Export document in binary format (Automerge native)
     * Fast, preserves full history, smaller file size
     */
    fun exportBinary(
        context: Context,
        documentManager: DocumentManager
    ): ExportResult {
        val document = documentManager.getDocument()
        val bytes = document.save()
        
        val timestamp = dateFormat.format(Date())
        val exportFile = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
            "prio_backup_${timestamp}.automerge"
        )
        
        exportFile.writeBytes(bytes)
        
        return ExportResult(
            file = exportFile,
            format = ExportFormat.BINARY,
            sizeBytes = exportFile.length()
        )
    }
    
    /**
     * Export document in JSON format
     * Portable, human-readable, fixable, but loses Automerge history
     */
    fun exportJson(
        context: Context,
        documentManager: DocumentManager
    ): ExportResult {
        val document = documentManager.getDocument()
        val appDoc = AutomergeConverter.documentToAppDoc(document)
        
        val json = appDocToJson(appDoc)
        val jsonString = json.toString(2) // Pretty print with 2-space indent
        
        val timestamp = dateFormat.format(Date())
        val exportFile = File(
            context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
            "prio_backup_${timestamp}.json"
        )
        
        exportFile.writeText(jsonString)
        
        return ExportResult(
            file = exportFile,
            format = ExportFormat.JSON,
            sizeBytes = exportFile.length()
        )
    }
    
    /**
     * Import document from binary format
     * Validates the document structure before importing
     */
    fun importBinary(
        context: Context,
        documentManager: DocumentManager,
        file: File
    ): ImportResult {
        return try {
            val bytes = file.readBytes()
            val importedDoc = Document.load(bytes)
            
            // Validate it's a valid AppDoc structure
            val validationResult = validateDocument(importedDoc)
            if (!validationResult.success) {
                return ImportResult(
                    success = false,
                    format = ExportFormat.BINARY,
                    error = validationResult.error
                )
            }
            
            // Replace current document
            documentManager.replaceDocument(importedDoc)
            
            val appDoc = AutomergeConverter.documentToAppDoc(importedDoc)
            
            ImportResult(
                success = true,
                format = ExportFormat.BINARY,
                tasksCount = appDoc.tasks.size,
                tagsCount = appDoc.tags.size,
                viewsCount = appDoc.views.size
            )
        } catch (e: Exception) {
            ImportResult(
                success = false,
                format = ExportFormat.BINARY,
                error = "Failed to import binary file: ${e.message}"
            )
        }
    }
    
    /**
     * Import document from JSON format
     * Validates the JSON structure before importing
     */
    fun importJson(
        context: Context,
        documentManager: DocumentManager,
        file: File
    ): ImportResult {
        return try {
            val jsonString = file.readText()
            val json = JSONObject(jsonString)
            
            // Validate JSON structure
            val validationResult = validateJsonStructure(json)
            if (!validationResult.success) {
                return ImportResult(
                    success = false,
                    format = ExportFormat.JSON,
                    error = validationResult.error
                )
            }
            
            // Parse JSON to AppDoc
            val appDoc = jsonToAppDoc(json)
            
            // Create new Automerge document from AppDoc
            val newDoc = Document()
            AutomergeConverter.initializeDocument(newDoc)
            
            // Import all data
            newDoc.startTransaction().use { tx ->
                // Import tags
                AutomergeConverter.batchInsertTags(newDoc, tx, appDoc.tags.values.toList())
                
                // Import tasks
                AutomergeConverter.batchInsertTasks(newDoc, tx, appDoc.tasks.values.toList())
                
                // Import views
                AutomergeConverter.batchInsertViews(newDoc, tx, appDoc.views.values.toList())
                
                tx.commit()
            }
            
            // Replace current document
            documentManager.replaceDocument(newDoc)
            
            ImportResult(
                success = true,
                format = ExportFormat.JSON,
                tasksCount = appDoc.tasks.size,
                tagsCount = appDoc.tags.size,
                viewsCount = appDoc.views.size
            )
        } catch (e: Exception) {
            ImportResult(
                success = false,
                format = ExportFormat.JSON,
                error = "Failed to import JSON file: ${e.message}"
            )
        }
    }
    
    /**
     * Validate Automerge document structure
     */
    private fun validateDocument(doc: Document): ValidationResult {
        return try {
            val appDoc = AutomergeConverter.documentToAppDoc(doc)
            
            // Basic validation: check that we can read the structure
            if (appDoc.metadata.version < 1) {
                return ValidationResult(false, "Invalid document version")
            }
            
            ValidationResult(true, null)
        } catch (e: Exception) {
            ValidationResult(false, "Invalid document structure: ${e.message}")
        }
    }
    
    /**
     * Validate JSON structure
     */
    private fun validateJsonStructure(json: JSONObject): ValidationResult {
        return try {
            // Check required top-level keys
            if (!json.has("tasks") || !json.has("tags") || !json.has("views") || !json.has("metadata")) {
                return ValidationResult(false, "Missing required fields: tasks, tags, views, or metadata")
            }
            
            // Validate metadata
            val metadata = json.getJSONObject("metadata")
            if (!metadata.has("version") || metadata.getInt("version") < 1) {
                return ValidationResult(false, "Invalid metadata version")
            }
            
            // Validate tasks structure
            val tasks = json.getJSONObject("tasks")
            // Iterate through tasks to validate structure
            tasks.keys().forEach { taskId ->
                val task = tasks.getJSONObject(taskId)
                if (!task.has("id") || !task.has("title") || !task.has("status")) {
                    return ValidationResult(false, "Invalid task structure for task: $taskId")
                }
            }
            
            // Validate tags structure
            val tags = json.getJSONObject("tags")
            tags.keys().forEach { tagId ->
                val tag = tags.getJSONObject(tagId)
                if (!tag.has("id") || !tag.has("name")) {
                    return ValidationResult(false, "Invalid tag structure for tag: $tagId")
                }
            }
            
            // Validate views structure
            val views = json.getJSONObject("views")
            views.keys().forEach { viewId ->
                val view = views.getJSONObject(viewId)
                if (!view.has("id") || !view.has("name") || !view.has("predicate")) {
                    return ValidationResult(false, "Invalid view structure for view: $viewId")
                }
            }
            
            ValidationResult(true, null)
        } catch (e: Exception) {
            ValidationResult(false, "Invalid JSON structure: ${e.message}")
        }
    }
    
    /**
     * Convert AppDoc to JSON
     */
    private fun appDocToJson(appDoc: AppDoc): JSONObject {
        val json = JSONObject()
        
        // Convert tasks
        val tasksJson = JSONObject()
        appDoc.tasks.forEach { (id, task) ->
            tasksJson.put(id, taskToJson(task))
        }
        json.put("tasks", tasksJson)
        
        // Convert tags
        val tagsJson = JSONObject()
        appDoc.tags.forEach { (id, tag) ->
            tagsJson.put(id, tagToJson(tag))
        }
        json.put("tags", tagsJson)
        
        // Convert views
        val viewsJson = JSONObject()
        appDoc.views.forEach { (id, view) ->
            viewsJson.put(id, viewToJson(view))
        }
        json.put("views", viewsJson)
        
        // Convert metadata
        val metadataJson = JSONObject()
        metadataJson.put("version", appDoc.metadata.version)
        appDoc.metadata.lastSynced?.let {
            metadataJson.put("lastSynced", it)
        }
        json.put("metadata", metadataJson)
        
        return json
    }
    
    /**
     * Convert Task to JSON
     */
    private fun taskToJson(task: Task): JSONObject {
        val json = JSONObject()
        json.put("id", task.id)
        json.put("title", task.title)
        json.put("description", task.description)
        json.put("status", task.status.name)
        task.priority?.let { json.put("priority", it.name) }
        task.due?.let { json.put("due", it) }
        json.put("entry", task.entry)
        json.put("updatedAt", task.updatedAt)
        json.put("tagIds", JSONArray(task.tagIds))
        task.recur?.let { json.put("recur", it) }
        task.parentId?.let { json.put("parentId", it) }
        task.instanceOf?.let { json.put("instanceOf", it) }
        return json
    }
    
    /**
     * Convert Tag to JSON
     */
    private fun tagToJson(tag: Tag): JSONObject {
        val json = JSONObject()
        json.put("id", tag.id)
        json.put("name", tag.name)
        json.put("createdAt", tag.createdAt)
        return json
    }
    
    /**
     * Convert View to JSON
     */
    private fun viewToJson(view: View): JSONObject {
        val json = JSONObject()
        json.put("id", view.id)
        json.put("name", view.name)
        json.put("sortBy", view.sortBy.name)
        json.put("predicate", predicateNodeToJson(view.predicate))
        json.put("tagIds", JSONArray(view.tagIds))
        view.customSortOrder?.let {
            val sortOrderJson = JSONObject()
            it.forEach { (taskId, order) ->
                sortOrderJson.put(taskId, order)
            }
            json.put("customSortOrder", sortOrderJson)
        }
        view.dueStart?.let { json.put("dueStart", it) }
        view.dueEnd?.let { json.put("dueEnd", it) }
        view.priorities?.let { json.put("priorities", it) }
        return json
    }
    
    /**
     * Convert PredicateNode to JSON (recursive)
     */
    private fun predicateNodeToJson(predicate: PredicateNode): JSONObject {
        val json = JSONObject()
        
        when (predicate) {
            is PredicateNode.Tag -> {
                json.put("type", "tag")
                json.put("tagId", predicate.tagId)
            }
            is PredicateNode.OnlyTag -> {
                json.put("type", "onlyTag")
                json.put("tagId", predicate.tagId)
            }
            is PredicateNode.NoTag -> {
                json.put("type", "noTag")
            }
            is PredicateNode.BooleanValue -> {
                json.put("type", "boolean")
                json.put("value", predicate.value)
            }
            is PredicateNode.Status -> {
                json.put("type", "status")
                json.put("status", predicate.status.name)
            }
            is PredicateNode.Priority -> {
                json.put("type", "priority")
                json.put("priority", predicate.priority.name)
            }
            is PredicateNode.DueBefore -> {
                json.put("type", "dueBefore")
                json.put("timestamp", predicate.timestamp)
            }
            is PredicateNode.DueAfter -> {
                json.put("type", "dueAfter")
                json.put("timestamp", predicate.timestamp)
            }
            is PredicateNode.Recurring -> {
                json.put("type", "recurring")
                json.put("value", predicate.value)
            }
            is PredicateNode.Not -> {
                json.put("type", "not")
                json.put("predicate", predicateNodeToJson(predicate.predicate))
            }
            is PredicateNode.And -> {
                json.put("type", "and")
                val predicatesArray = JSONArray()
                predicate.predicates.forEach {
                    predicatesArray.put(predicateNodeToJson(it))
                }
                json.put("predicates", predicatesArray)
            }
            is PredicateNode.Or -> {
                json.put("type", "or")
                val predicatesArray = JSONArray()
                predicate.predicates.forEach {
                    predicatesArray.put(predicateNodeToJson(it))
                }
                json.put("predicates", predicatesArray)
            }
        }
        
        return json
    }
    
    /**
     * Convert JSON to AppDoc
     */
    private fun jsonToAppDoc(json: JSONObject): AppDoc {
        // Parse tasks
        val tasksJson = json.getJSONObject("tasks")
        val tasks = mutableMapOf<String, Task>()
        tasksJson.keys().forEach { taskId ->
            tasks[taskId] = jsonToTask(tasksJson.getJSONObject(taskId))
        }
        
        // Parse tags
        val tagsJson = json.getJSONObject("tags")
        val tags = mutableMapOf<String, Tag>()
        tagsJson.keys().forEach { tagId ->
            tags[tagId] = jsonToTag(tagsJson.getJSONObject(tagId))
        }
        
        // Parse views
        val viewsJson = json.getJSONObject("views")
        val views = mutableMapOf<String, View>()
        viewsJson.keys().forEach { viewId ->
            views[viewId] = jsonToView(viewsJson.getJSONObject(viewId))
        }
        
        // Parse metadata
        val metadataJson = json.getJSONObject("metadata")
        val metadata = AppDoc.Metadata(
            version = metadataJson.getInt("version"),
            lastSynced = if (metadataJson.has("lastSynced")) {
                metadataJson.getLong("lastSynced")
            } else {
                null
            }
        )
        
        return AppDoc(
            tasks = tasks,
            tags = tags,
            views = views,
            metadata = metadata
        )
    }
    
    /**
     * Convert JSON to Task
     */
    private fun jsonToTask(json: JSONObject): Task {
        val tagIdsArray = json.getJSONArray("tagIds")
        val tagIds = mutableListOf<String>()
        for (i in 0 until tagIdsArray.length()) {
            tagIds.add(tagIdsArray.getString(i))
        }
        
        return Task(
            id = json.getString("id"),
            title = json.getString("title"),
            description = json.optString("description", ""),
            status = TaskStatus.valueOf(json.getString("status")),
            priority = if (json.has("priority")) {
                TaskPriority.valueOf(json.getString("priority"))
            } else {
                null
            },
            due = if (json.has("due")) json.getLong("due") else null,
            entry = json.getLong("entry"),
            updatedAt = json.getLong("updatedAt"),
            tagIds = tagIds,
            recur = if (json.has("recur")) json.getString("recur") else null,
            parentId = if (json.has("parentId")) json.getString("parentId") else null,
            instanceOf = if (json.has("instanceOf")) json.getString("instanceOf") else null
        )
    }
    
    /**
     * Convert JSON to Tag
     */
    private fun jsonToTag(json: JSONObject): Tag {
        return Tag(
            id = json.getString("id"),
            name = json.getString("name"),
            createdAt = json.getLong("createdAt")
        )
    }
    
    /**
     * Convert JSON to View
     */
    private fun jsonToView(json: JSONObject): View {
        val tagIdsArray = json.getJSONArray("tagIds")
        val tagIds = mutableListOf<String>()
        for (i in 0 until tagIdsArray.length()) {
            tagIds.add(tagIdsArray.getString(i))
        }
        
        val customSortOrder = if (json.has("customSortOrder") && !json.isNull("customSortOrder")) {
            val sortOrderJson = json.getJSONObject("customSortOrder")
            val map = mutableMapOf<String, Int>()
            sortOrderJson.keys().forEach { taskId ->
                map[taskId] = sortOrderJson.getInt(taskId)
            }
            map
        } else {
            null
        }
        
        return View(
            id = json.getString("id"),
            name = json.getString("name"),
            sortBy = SortBy.valueOf(json.getString("sortBy")),
            predicate = jsonToPredicateNode(json.getJSONObject("predicate")),
            tagIds = tagIds,
            customSortOrder = customSortOrder,
            dueStart = if (json.has("dueStart")) json.getLong("dueStart") else null,
            dueEnd = if (json.has("dueEnd")) json.getLong("dueEnd") else null,
            priorities = if (json.has("priorities")) json.getString("priorities") else null
        )
    }
    
    /**
     * Convert JSON to PredicateNode (recursive)
     */
    private fun jsonToPredicateNode(json: JSONObject): PredicateNode {
        val type = json.getString("type")
        
        return when (type) {
            "tag" -> PredicateNode.Tag(json.getString("tagId"))
            "onlyTag" -> PredicateNode.OnlyTag(json.getString("tagId"))
            "noTag" -> PredicateNode.NoTag
            "boolean" -> PredicateNode.BooleanValue(json.getBoolean("value"))
            "status" -> PredicateNode.Status(TaskStatus.valueOf(json.getString("status")))
            "priority" -> PredicateNode.Priority(TaskPriority.valueOf(json.getString("priority")))
            "dueBefore" -> PredicateNode.DueBefore(json.getLong("timestamp"))
            "dueAfter" -> PredicateNode.DueAfter(json.getLong("timestamp"))
            "recurring" -> PredicateNode.Recurring(json.getBoolean("value"))
            "not" -> PredicateNode.Not(jsonToPredicateNode(json.getJSONObject("predicate")))
            "and" -> {
                val predicatesArray = json.getJSONArray("predicates")
                val predicates = mutableListOf<PredicateNode>()
                for (i in 0 until predicatesArray.length()) {
                    predicates.add(jsonToPredicateNode(predicatesArray.getJSONObject(i)))
                }
                PredicateNode.And(predicates)
            }
            "or" -> {
                val predicatesArray = json.getJSONArray("predicates")
                val predicates = mutableListOf<PredicateNode>()
                for (i in 0 until predicatesArray.length()) {
                    predicates.add(jsonToPredicateNode(predicatesArray.getJSONObject(i)))
                }
                PredicateNode.Or(predicates)
            }
            else -> throw IllegalArgumentException("Unknown predicate type: $type")
        }
    }
    
    /**
     * Validation result
     */
    private data class ValidationResult(
        val success: Boolean,
        val error: String?
    )
    
    // ==================== URI-based Export/Import (for file picker) ====================
    
    /**
     * Export document in binary format to a URI (for file picker)
     */
    fun exportBinaryToUri(
        context: Context,
        documentManager: DocumentManager,
        uri: Uri
    ): ExportResult {
        val document = documentManager.getDocument()
        val bytes = document.save()
        
        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
            outputStream.write(bytes)
        } ?: throw Exception("Failed to open output stream")
        
        return ExportResult(
            file = File(""), // Not used for URI exports
            format = ExportFormat.BINARY,
            sizeBytes = bytes.size.toLong()
        )
    }
    
    /**
     * Export document in JSON format to a URI (for file picker)
     */
    fun exportJsonToUri(
        context: Context,
        documentManager: DocumentManager,
        uri: Uri
    ): ExportResult {
        val document = documentManager.getDocument()
        val appDoc = AutomergeConverter.documentToAppDoc(document)
        
        val json = appDocToJson(appDoc)
        val jsonString = json.toString(2) // Pretty print with 2-space indent
        
        context.contentResolver.openOutputStream(uri)?.use { outputStream ->
            outputStream.write(jsonString.toByteArray())
        } ?: throw Exception("Failed to open output stream")
        
        return ExportResult(
            file = File(""), // Not used for URI exports
            format = ExportFormat.JSON,
            sizeBytes = jsonString.toByteArray().size.toLong()
        )
    }
    
    /**
     * Import document from binary format URI (for file picker)
     */
    fun importBinaryFromUri(
        context: Context,
        documentManager: DocumentManager,
        uri: Uri
    ): ImportResult {
        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                inputStream.readBytes()
            } ?: throw Exception("Failed to open input stream")
            
            val importedDoc = Document.load(bytes)
            
            // Validate it's a valid AppDoc structure
            val validationResult = validateDocument(importedDoc)
            if (!validationResult.success) {
                return ImportResult(
                    success = false,
                    format = ExportFormat.BINARY,
                    error = validationResult.error
                )
            }
            
            // Replace current document
            documentManager.replaceDocument(importedDoc)
            
            val appDoc = AutomergeConverter.documentToAppDoc(importedDoc)
            
            ImportResult(
                success = true,
                format = ExportFormat.BINARY,
                tasksCount = appDoc.tasks.size,
                tagsCount = appDoc.tags.size,
                viewsCount = appDoc.views.size
            )
        } catch (e: Exception) {
            ImportResult(
                success = false,
                format = ExportFormat.BINARY,
                error = "Failed to import binary file: ${e.message}"
            )
        }
    }
    
    /**
     * Import document from JSON format URI (for file picker)
     */
    fun importJsonFromUri(
        context: Context,
        documentManager: DocumentManager,
        uri: Uri
    ): ImportResult {
        return try {
            val jsonString = context.contentResolver.openInputStream(uri)?.use { inputStream ->
                inputStream.bufferedReader().use { it.readText() }
            } ?: throw Exception("Failed to open input stream")
            
            val json = JSONObject(jsonString)
            
            // Validate JSON structure
            val validationResult = validateJsonStructure(json)
            if (!validationResult.success) {
                return ImportResult(
                    success = false,
                    format = ExportFormat.JSON,
                    error = validationResult.error
                )
            }
            
            // Parse JSON to AppDoc
            val appDoc = jsonToAppDoc(json)
            
            // Create new Automerge document from AppDoc
            val newDoc = Document()
            AutomergeConverter.initializeDocument(newDoc)
            
            // Import all data
            newDoc.startTransaction().use { tx ->
                // Import tags
                AutomergeConverter.batchInsertTags(newDoc, tx, appDoc.tags.values.toList())
                
                // Import tasks
                AutomergeConverter.batchInsertTasks(newDoc, tx, appDoc.tasks.values.toList())
                
                // Import views
                AutomergeConverter.batchInsertViews(newDoc, tx, appDoc.views.values.toList())
                
                tx.commit()
            }
            
            // Replace current document
            documentManager.replaceDocument(newDoc)
            
            ImportResult(
                success = true,
                format = ExportFormat.JSON,
                tasksCount = appDoc.tasks.size,
                tagsCount = appDoc.tags.size,
                viewsCount = appDoc.views.size
            )
        } catch (e: Exception) {
            ImportResult(
                success = false,
                format = ExportFormat.JSON,
                error = "Failed to import JSON file: ${e.message}"
            )
        }
    }
}
