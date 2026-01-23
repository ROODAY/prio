package com.prio.data

import com.prio.domain.models.*
import org.automerge.Document
import org.automerge.ObjectId
import org.automerge.ObjectType
import org.automerge.Transaction
import org.automerge.AmValue
import java.util.*

/**
 * Converts between Automerge Document and AppDoc
 * 
 * Phase 1 MVP - Basic CRUD operations.
 * Reading implementation using AmValue API.
 */
object AutomergeConverter {
    private const val TASKS_KEY = "tasks"
    private const val TASK_IDS_KEY = "taskIds"
    private const val TAGS_KEY = "tags"
    private const val TAG_IDS_KEY = "tagIds"
    private const val VIEWS_KEY = "views"
    private const val VIEW_IDS_KEY = "viewIds"
    private const val METADATA_KEY = "metadata"
    private const val METADATA_VERSION_KEY = "version"
    
    /**
     * Helper function to extract ObjectId from AmValue
     * AmValue is an abstract base class with nested classes for different value types.
     * Use instanceof (is) checks to determine the type, then access the value.
     * 
     * For objects (Map, List, Text), use getId() method.
     */
    private fun getObjectIdFromValue(value: AmValue): ObjectId? {
        return when (value) {
            is AmValue.Map -> value.getId()
            is AmValue.List -> value.getId()
            is AmValue.Text -> value.getId()
            else -> null
        }
    }
    
    /**
     * Helper function to extract String from AmValue
     * AmValue.Str has getValue() method that returns String.
     */
    private fun getStringFromValue(value: AmValue): String? {
        return when (value) {
            is AmValue.Str -> value.getValue()
            else -> null
        }
    }
    
    /**
     * Helper function to extract Long from AmValue
     * AmValue.Int represents a 64-bit integer and has getValue() method that returns Long.
     * AmValue.Timestamp has getValue() that returns Date, which we convert to Long (milliseconds).
     */
    private fun getLongFromValue(value: AmValue): Long? {
        return when (value) {
            is AmValue.Int -> value.getValue()
            is AmValue.Timestamp -> value.getValue().time // Convert Date to Long (milliseconds since epoch)
            else -> null
        }
    }
    
    /**
     * Helper function to extract Boolean from AmValue
     * AmValue.Bool has getValue() method that returns boolean.
     */
    private fun getBooleanFromValue(value: AmValue): Boolean? {
        return when (value) {
            is AmValue.Bool -> value.getValue()
            else -> null
        }
    }
    
    /**
     * Convert Automerge Document to AppDoc
     */
    fun documentToAppDoc(doc: Document): AppDoc {
        val root = ObjectId.ROOT
        
        // Read tasks map
        val tasks = readTasksMap(doc, root)
        
        // Read tags map
        val tags = readTagsMap(doc, root)
        
        // Read views map
        val views = readViewsMap(doc, root)
        
        // Read metadata
        val metadata = readMetadata(doc, root)
        
        return AppDoc(
            tasks = tasks,
            tags = tags,
            views = views,
            metadata = metadata
        )
    }
    
    /**
     * Read tasks map from document
     */
    private fun readTasksMap(doc: Document, root: ObjectId): Map<String, Task> {
        val tasksValue = doc.get(root, TASKS_KEY)
        if (!tasksValue.isPresent) {
            return emptyMap()
        }
        
        val tasksObjId = getObjectIdFromValue(tasksValue.get())
        if (tasksObjId == null) {
            return emptyMap()
        }
        
        // Get taskIds list
        val taskIdsValue = doc.get(tasksObjId, TASK_IDS_KEY)
        val taskIds = if (taskIdsValue.isPresent) {
            val taskIdsListId = getObjectIdFromValue(taskIdsValue.get())
            if (taskIdsListId != null) {
                readStringList(doc, taskIdsListId)
            } else {
                emptyList()
            }
        } else {
            emptyList()
        }
        
        // Read each task
        val tasks = mutableMapOf<String, Task>()
        for (taskId in taskIds) {
            val taskValue = doc.get(tasksObjId, taskId)
            if (taskValue.isPresent) {
                val taskObjId = getObjectIdFromValue(taskValue.get())
                if (taskObjId != null) {
                    val task = readTask(doc, taskObjId, taskId)
                    if (task != null) {
                        tasks[taskId] = task
                    }
                }
            }
        }
        
        return tasks
    }
    
    /**
     * Read tags map from document
     */
    private fun readTagsMap(doc: Document, root: ObjectId): Map<String, Tag> {
        val tagsValue = doc.get(root, TAGS_KEY)
        if (!tagsValue.isPresent) {
            return emptyMap()
        }
        
        val tagsObjId = getObjectIdFromValue(tagsValue.get())
        if (tagsObjId == null) {
            return emptyMap()
        }
        
        val tags = mutableMapOf<String, Tag>()
        
        // Iterate through all keys in the tags map
        // Note: Automerge doesn't have a direct "get all keys" API,
        // so we'll need to track tag IDs separately or use a different approach
        // For now, we'll use a tagIds list similar to tasks
        // Actually, let's check if there's a tagIds list, or we can iterate
        // For Phase 1, let's use a simple approach: store tag IDs in metadata or iterate
        
        // Use tagIds list similar to taskIds
        val tagIdsValue = doc.get(tagsObjId, TAG_IDS_KEY)
        if (tagIdsValue.isPresent) {
            val tagIdsListId = getObjectIdFromValue(tagIdsValue.get())
            if (tagIdsListId != null) {
                val tagIds = readStringList(doc, tagIdsListId)
                tagIds.forEach { tagId ->
                    val tagObjValue = doc.get(tagsObjId, tagId)
                    if (tagObjValue.isPresent) {
                        val tagObjId = getObjectIdFromValue(tagObjValue.get())
                        if (tagObjId != null) {
                            val tag = readTag(doc, tagObjId, tagId)
                            if (tag != null) {
                                tags[tagId] = tag
                            }
                        }
                    }
                }
            }
        }
        
        return tags
    }
    
    /**
     * Read a single tag from document
     */
    private fun readTag(doc: Document, tagObjId: ObjectId, tagId: String): Tag? {
        return try {
            // Read id (use tagId as fallback)
            val idValue = doc.get(tagObjId, "id")
            val id = if (idValue.isPresent) {
                getStringFromValue(idValue.get()) ?: tagId
            } else {
                tagId
            }
            
            // Read name (required field)
            val nameValue = doc.get(tagObjId, "name")
            val name = if (nameValue.isPresent) {
                getStringFromValue(nameValue.get()) ?: ""
            } else {
                ""
            }
            
            // Read createdAt timestamp
            val createdAtValue = doc.get(tagObjId, "createdAt")
            val createdAt = if (createdAtValue.isPresent) {
                getLongFromValue(createdAtValue.get()) ?: System.currentTimeMillis()
            } else {
                System.currentTimeMillis()
            }
            
            Tag(
                id = id,
                name = name,
                createdAt = createdAt
            )
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Read views map from document
     */
    private fun readViewsMap(doc: Document, root: ObjectId): Map<String, View> {
        val viewsValue = doc.get(root, VIEWS_KEY)
        if (!viewsValue.isPresent) {
            return emptyMap()
        }
        
        val viewsObjId = getObjectIdFromValue(viewsValue.get())
        if (viewsObjId == null) {
            return emptyMap()
        }
        
        val views = mutableMapOf<String, View>()
        
        // Use viewIds list similar to taskIds and tagIds
        val viewIdsValue = doc.get(viewsObjId, VIEW_IDS_KEY)
        if (viewIdsValue.isPresent) {
            val viewIdsListId = getObjectIdFromValue(viewIdsValue.get())
            if (viewIdsListId != null) {
                val viewIds = readStringList(doc, viewIdsListId)
                viewIds.forEach { viewId ->
                    val viewObjValue = doc.get(viewsObjId, viewId)
                    if (viewObjValue.isPresent) {
                        val viewObjId = getObjectIdFromValue(viewObjValue.get())
                        if (viewObjId != null) {
                            val view = readView(doc, viewObjId, viewId)
                            if (view != null) {
                                views[viewId] = view
                            }
                        }
                    }
                }
            }
        }
        
        return views
    }
    
    /**
     * Read a single view from document
     */
    private fun readView(doc: Document, viewObjId: ObjectId, viewId: String): View? {
        return try {
            // Read id (use viewId as fallback)
            val idValue = doc.get(viewObjId, "id")
            val id = if (idValue.isPresent) {
                getStringFromValue(idValue.get()) ?: viewId
            } else {
                viewId
            }
            
            // Read name (required field)
            val nameValue = doc.get(viewObjId, "name")
            val name = if (nameValue.isPresent) {
                getStringFromValue(nameValue.get()) ?: ""
            } else {
                ""
            }
            
            // Read sortBy
            val sortByValue = doc.get(viewObjId, "sortBy")
            val sortByStr = if (sortByValue.isPresent) {
                getStringFromValue(sortByValue.get()) ?: "ENTRY"
            } else {
                "ENTRY"
            }
            val sortBy = try {
                com.prio.domain.models.SortBy.valueOf(sortByStr)
            } catch (e: IllegalArgumentException) {
                com.prio.domain.models.SortBy.ENTRY
            }
            
            // Read predicate (complex nested structure)
            val predicateValue = doc.get(viewObjId, "predicate")
            val predicate = if (predicateValue.isPresent) {
                val predicateObjId = getObjectIdFromValue(predicateValue.get())
                if (predicateObjId != null) {
                    readPredicateNode(doc, predicateObjId) ?: com.prio.domain.models.PredicateNode.BooleanValue(true)
                } else {
                    com.prio.domain.models.PredicateNode.BooleanValue(true)
                }
            } else {
                com.prio.domain.models.PredicateNode.BooleanValue(true)
            }
            
            // Read tagIds list
            val tagIdsValue = doc.get(viewObjId, "tagIds")
            val tagIds = if (tagIdsValue.isPresent) {
                val listId = getObjectIdFromValue(tagIdsValue.get())
                if (listId != null) {
                    readStringList(doc, listId)
                } else {
                    emptyList()
                }
            } else {
                emptyList()
            }
            
            // Read customSortOrder (optional map)
            val customSortOrderValue = doc.get(viewObjId, "customSortOrder")
            val customSortOrder = if (customSortOrderValue.isPresent) {
                val mapId = getObjectIdFromValue(customSortOrderValue.get())
                if (mapId != null) {
                    readStringIntMap(doc, mapId)
                } else {
                    null
                }
            } else {
                null
            }
            
            // Read dueStart (optional)
            val dueStartValue = doc.get(viewObjId, "dueStart")
            val dueStart = if (dueStartValue.isPresent) {
                getLongFromValue(dueStartValue.get())
            } else {
                null
            }
            
            // Read dueEnd (optional)
            val dueEndValue = doc.get(viewObjId, "dueEnd")
            val dueEnd = if (dueEndValue.isPresent) {
                getLongFromValue(dueEndValue.get())
            } else {
                null
            }
            
            // Read priorities (optional string)
            val prioritiesValue = doc.get(viewObjId, "priorities")
            val priorities = if (prioritiesValue.isPresent) {
                getStringFromValue(prioritiesValue.get())
            } else {
                null
            }
            
            View(
                id = id,
                name = name,
                sortBy = sortBy,
                predicate = predicate,
                tagIds = tagIds,
                customSortOrder = customSortOrder,
                dueStart = dueStart,
                dueEnd = dueEnd,
                priorities = priorities
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Read a single task from document
     */
    private fun readTask(doc: Document, taskObjId: ObjectId, taskId: String): Task? {
        return try {
            // Read id (use taskId as fallback)
            val idValue = doc.get(taskObjId, "id")
            val id = if (idValue.isPresent) {
                getStringFromValue(idValue.get()) ?: taskId
            } else {
                taskId
            }
            
            // Read title (required field)
            val titleValue = doc.get(taskObjId, "title")
            val title = if (titleValue.isPresent) {
                getStringFromValue(titleValue.get()) ?: ""
            } else {
                ""
            }
            
            // Read description (optional)
            val descriptionValue = doc.get(taskObjId, "description")
            val description = if (descriptionValue.isPresent) {
                getStringFromValue(descriptionValue.get()) ?: ""
            } else {
                ""
            }
            
            // Read status
            val statusValue = doc.get(taskObjId, "status")
            val statusStr = if (statusValue.isPresent) {
                getStringFromValue(statusValue.get()) ?: "PENDING"
            } else {
                "PENDING"
            }
            val status = try {
                TaskStatus.valueOf(statusStr)
            } catch (e: IllegalArgumentException) {
                TaskStatus.PENDING
            }
            
            // Read priority (optional)
            val priorityValue = doc.get(taskObjId, "priority")
            val priorityStr = if (priorityValue.isPresent) {
                getStringFromValue(priorityValue.get())
            } else {
                null
            }
            val priority = priorityStr?.let { 
                try {
                    TaskPriority.valueOf(it)
                } catch (e: IllegalArgumentException) {
                    null
                }
            }
            
            // Read due date (optional)
            val dueValue = doc.get(taskObjId, "due")
            val due = if (dueValue.isPresent) {
                getLongFromValue(dueValue.get())
            } else {
                null
            }
            
            // Read entry timestamp
            val entryValue = doc.get(taskObjId, "entry")
            val entry = if (entryValue.isPresent) {
                getLongFromValue(entryValue.get()) ?: System.currentTimeMillis()
            } else {
                System.currentTimeMillis()
            }
            
            // Read updatedAt timestamp
            val updatedAtValue = doc.get(taskObjId, "updatedAt")
            val updatedAt = if (updatedAtValue.isPresent) {
                getLongFromValue(updatedAtValue.get()) ?: System.currentTimeMillis()
            } else {
                System.currentTimeMillis()
            }
            
            // Read recurrence fields (optional)
            val recurValue = doc.get(taskObjId, "recur")
            val recur = if (recurValue.isPresent) {
                getStringFromValue(recurValue.get())
            } else {
                null
            }
            
            val parentIdValue = doc.get(taskObjId, "parentId")
            val parentId = if (parentIdValue.isPresent) {
                getStringFromValue(parentIdValue.get())
            } else {
                null
            }
            
            val instanceOfValue = doc.get(taskObjId, "instanceOf")
            val instanceOf = if (instanceOfValue.isPresent) {
                getStringFromValue(instanceOfValue.get())
            } else {
                null
            }
            
            // Read tagIds list
            val tagIdsValue = doc.get(taskObjId, "tagIds")
            val tagIds = if (tagIdsValue.isPresent) {
                val listId = getObjectIdFromValue(tagIdsValue.get())
                if (listId != null) {
                    readStringList(doc, listId)
                } else {
                    emptyList()
                }
            } else {
                emptyList()
            }
            
            Task(
                id = id,
                title = title,
                description = description,
                status = status,
                priority = priority,
                due = due,
                entry = entry,
                updatedAt = updatedAt,
                tagIds = tagIds,
                recur = recur,
                parentId = parentId,
                instanceOf = instanceOf
            )
        } catch (e: Exception) {
            // Log error and return null
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Read string list from document
     */
    private fun readStringList(doc: Document, listId: ObjectId): List<String> {
        val items = mutableListOf<String>()
        var index = 0L
        while (true) {
            val value = doc.get(listId, index)
            if (!value.isPresent) break
            val str = getStringFromValue(value.get())
            if (str != null) {
                items.add(str)
            }
            index++
        }
        return items
    }
    
    /**
     * Read string-to-int map from document
     * Note: Simplified implementation - assumes keys are stored separately
     * For Phase 1, we'll use a simple approach with a keys list
     */
    @Suppress("UNUSED_PARAMETER")
    private fun readStringIntMap(_doc: Document, _mapId: ObjectId): Map<String, Int>? {
        // For now, return null - customSortOrder is optional and can be enhanced later
        // A full implementation would require storing keys in a separate list
        // or using Automerge's map iteration capabilities if available
        // Parameters are reserved for future implementation
        return null
    }
    
    /**
     * Read PredicateNode from document (recursive)
     */
    private fun readPredicateNode(doc: Document, predicateObjId: ObjectId): com.prio.domain.models.PredicateNode? {
        return try {
            // Read type (required field)
            val typeValue = doc.get(predicateObjId, "type")
            val type = if (typeValue.isPresent) {
                getStringFromValue(typeValue.get()) ?: return null
            } else {
                return null
            }
            
            when (type) {
                "tag" -> {
                    val tagIdValue = doc.get(predicateObjId, "tagId")
                    val tagId = if (tagIdValue.isPresent) {
                        getStringFromValue(tagIdValue.get())
                    } else {
                        null
                    }
                    if (tagId != null) {
                        com.prio.domain.models.PredicateNode.Tag(tagId)
                    } else {
                        null
                    }
                }
                
                "onlyTag" -> {
                    val tagIdValue = doc.get(predicateObjId, "tagId")
                    val tagId = if (tagIdValue.isPresent) {
                        getStringFromValue(tagIdValue.get())
                    } else {
                        null
                    }
                    if (tagId != null) {
                        com.prio.domain.models.PredicateNode.OnlyTag(tagId)
                    } else {
                        null
                    }
                }
                
                "noTag" -> {
                    com.prio.domain.models.PredicateNode.NoTag
                }
                
                "boolean" -> {
                    val valueValue = doc.get(predicateObjId, "value")
                    val value = if (valueValue.isPresent) {
                        getBooleanFromValue(valueValue.get()) ?: false
                    } else {
                        false
                    }
                    com.prio.domain.models.PredicateNode.BooleanValue(value)
                }
                
                "status" -> {
                    val statusValue = doc.get(predicateObjId, "status")
                    val statusStr = if (statusValue.isPresent) {
                        getStringFromValue(statusValue.get()) ?: "PENDING"
                    } else {
                        "PENDING"
                    }
                    val status = try {
                        com.prio.domain.models.TaskStatus.valueOf(statusStr)
                    } catch (e: IllegalArgumentException) {
                        com.prio.domain.models.TaskStatus.PENDING
                    }
                    com.prio.domain.models.PredicateNode.Status(status)
                }
                
                "priority" -> {
                    val priorityValue = doc.get(predicateObjId, "priority")
                    val priorityStr = if (priorityValue.isPresent) {
                        getStringFromValue(priorityValue.get()) ?: "M"
                    } else {
                        "M"
                    }
                    val priority = try {
                        com.prio.domain.models.TaskPriority.valueOf(priorityStr)
                    } catch (e: IllegalArgumentException) {
                        com.prio.domain.models.TaskPriority.M
                    }
                    com.prio.domain.models.PredicateNode.Priority(priority)
                }
                
                "dueBefore" -> {
                    val timestampValue = doc.get(predicateObjId, "timestamp")
                    val timestamp = if (timestampValue.isPresent) {
                        getLongFromValue(timestampValue.get())
                    } else {
                        null
                    }
                    if (timestamp != null) {
                        com.prio.domain.models.PredicateNode.DueBefore(timestamp)
                    } else {
                        null
                    }
                }
                
                "dueAfter" -> {
                    val timestampValue = doc.get(predicateObjId, "timestamp")
                    val timestamp = if (timestampValue.isPresent) {
                        getLongFromValue(timestampValue.get())
                    } else {
                        null
                    }
                    if (timestamp != null) {
                        com.prio.domain.models.PredicateNode.DueAfter(timestamp)
                    } else {
                        null
                    }
                }
                
                "recurring" -> {
                    val valueValue = doc.get(predicateObjId, "value")
                    val value = if (valueValue.isPresent) {
                        getBooleanFromValue(valueValue.get()) ?: false
                    } else {
                        false
                    }
                    com.prio.domain.models.PredicateNode.Recurring(value)
                }
                
                "not" -> {
                    val predicateValue = doc.get(predicateObjId, "predicate")
                    val nestedPredicateObjId = if (predicateValue.isPresent) {
                        getObjectIdFromValue(predicateValue.get())
                    } else {
                        null
                    }
                    if (nestedPredicateObjId != null) {
                        val nestedPredicate = readPredicateNode(doc, nestedPredicateObjId)
                        if (nestedPredicate != null) {
                            com.prio.domain.models.PredicateNode.Not(nestedPredicate)
                        } else {
                            null
                        }
                    } else {
                        null
                    }
                }
                
                "and" -> {
                    val predicatesValue = doc.get(predicateObjId, "predicates")
                    val predicatesListId = if (predicatesValue.isPresent) {
                        getObjectIdFromValue(predicatesValue.get())
                    } else {
                        null
                    }
                    if (predicatesListId != null) {
                        val predicates = readPredicateNodeList(doc, predicatesListId)
                        com.prio.domain.models.PredicateNode.And(predicates)
                    } else {
                        null
                    }
                }
                
                "or" -> {
                    val predicatesValue = doc.get(predicateObjId, "predicates")
                    val predicatesListId = if (predicatesValue.isPresent) {
                        getObjectIdFromValue(predicatesValue.get())
                    } else {
                        null
                    }
                    if (predicatesListId != null) {
                        val predicates = readPredicateNodeList(doc, predicatesListId)
                        com.prio.domain.models.PredicateNode.Or(predicates)
                    } else {
                        null
                    }
                }
                
                else -> null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Read list of PredicateNodes from document
     */
    private fun readPredicateNodeList(doc: Document, listId: ObjectId): List<com.prio.domain.models.PredicateNode> {
        val predicates = mutableListOf<com.prio.domain.models.PredicateNode>()
        var index = 0L
        while (true) {
            val value = doc.get(listId, index)
            if (!value.isPresent) break
            val predicateObjId = getObjectIdFromValue(value.get())
            if (predicateObjId != null) {
                val predicate = readPredicateNode(doc, predicateObjId)
                if (predicate != null) {
                    predicates.add(predicate)
                }
            }
            index++
        }
        return predicates
    }
    
    /**
     * Write tagIds list to task object
     * Replaces the entire list (deletes old, creates new, inserts all tagIds)
     */
    private fun writeTagIdsList(tx: Transaction, taskObjId: ObjectId, tagIds: List<String>) {
        // Delete existing tagIds list (if it exists)
        tx.delete(taskObjId, "tagIds")
        
        // Create new list and insert all tagIds
        if (tagIds.isNotEmpty()) {
            val tagIdsListId = tx.set(taskObjId, "tagIds", ObjectType.LIST)
            tagIds.forEachIndexed { index, tagId ->
                tx.insert(tagIdsListId, index.toLong(), tagId)
            }
        }
        // If tagIds is empty, we just delete the list (no need to create empty list)
    }
    
    /**
     * Read metadata from document
     */
    private fun readMetadata(doc: Document, root: ObjectId): AppDoc.Metadata {
        val metadataValue = doc.get(root, METADATA_KEY)
        if (!metadataValue.isPresent) {
            return AppDoc.Metadata(version = 1)
        }
        
        val metadataObjId = getObjectIdFromValue(metadataValue.get())
        if (metadataObjId == null) {
            return AppDoc.Metadata(version = 1)
        }
        
        val versionValue = doc.get(metadataObjId, METADATA_VERSION_KEY)
        val version = if (versionValue.isPresent) {
            getLongFromValue(versionValue.get())?.toInt() ?: 1
        } else {
            1
        }
        
        return AppDoc.Metadata(version = version)
    }
    
    /**
     * Initialize document with empty AppDoc structure
     */
    fun initializeDocument(doc: Document) {
        doc.startTransaction().use { tx ->
            val root = ObjectId.ROOT
            
            // Create tasks map
            val tasksObj = tx.set(root, TASKS_KEY, ObjectType.MAP)
            // Create taskIds list inside tasks map
            tx.set(tasksObj, TASK_IDS_KEY, ObjectType.LIST)
            
            // Create tags map
            tx.set(root, TAGS_KEY, ObjectType.MAP)
            
            // Create views map
            tx.set(root, VIEWS_KEY, ObjectType.MAP)
            
            // Create metadata map
            val metadataObj = tx.set(root, METADATA_KEY, ObjectType.MAP)
            tx.set(metadataObj, METADATA_VERSION_KEY, 1)
            
            tx.commit()
        }
    }
    
    /**
     * Get or create tasks object in document
     */
    fun getOrCreateTasksObject(doc: Document, tx: Transaction): ObjectId {
        val root = ObjectId.ROOT
        val tasksValue = doc.get(root, TASKS_KEY)
        
        return if (tasksValue.isPresent) {
            val objId = getObjectIdFromValue(tasksValue.get())
            if (objId != null) {
                objId
            } else {
                tx.set(root, TASKS_KEY, ObjectType.MAP)
            }
        } else {
            tx.set(root, TASKS_KEY, ObjectType.MAP)
        }
    }
    
    /**
     * Get or create taskIds list
     */
    private fun getOrCreateTaskIdsList(doc: Document, tx: Transaction, tasksObj: ObjectId): ObjectId {
        val taskIdsValue = doc.get(tasksObj, TASK_IDS_KEY)
        return if (taskIdsValue.isPresent) {
            val objId = getObjectIdFromValue(taskIdsValue.get())
            if (objId != null) {
                objId
            } else {
                tx.set(tasksObj, TASK_IDS_KEY, ObjectType.LIST)
            }
        } else {
            tx.set(tasksObj, TASK_IDS_KEY, ObjectType.LIST)
        }
    }
    
    /**
     * Add task ID to taskIds list if not already present
     * Simplified for Phase 1 - always appends
     */
    private fun addTaskIdToList(doc: Document, tx: Transaction, taskIdsList: ObjectId, taskId: String) {
        // For Phase 1 MVP, we'll always append to the end
        // A more sophisticated check can be added later
        // Count existing items to find next index
        var index = 0L
        while (true) {
            val existingValue = doc.get(taskIdsList, index)
            if (!existingValue.isPresent) break
            index++
        }
        
        // Insert at the end of list (use insert, not set, for adding to lists)
        tx.insert(taskIdsList, index, taskId)
    }
    
    /**
     * Optimized version: Get the current length of a list once, then append sequentially
     * This is O(1) per item when used in batch operations
     */
    private fun getListLength(doc: Document, listId: ObjectId): Long {
        var index = 0L
        while (true) {
            val existingValue = doc.get(listId, index)
            if (!existingValue.isPresent) break
            index++
        }
        return index
    }
    
    /**
     * Optimized batch append: Append multiple IDs to a list efficiently
     * Calculates list length once, then appends all items sequentially
     */
    private fun batchAppendToList(tx: Transaction, listId: ObjectId, ids: List<String>, startIndex: Long) {
        var currentIndex = startIndex
        ids.forEach { id ->
            tx.insert(listId, currentIndex, id)
            currentIndex++
        }
    }
    
    /**
     * Save task to document
     */
    fun saveTask(doc: Document, task: Task) {
        doc.startTransaction().use { tx ->
            val tasksObj = getOrCreateTasksObject(doc, tx)
            
            // Get or create taskIds list
            val taskIdsList = getOrCreateTaskIdsList(doc, tx, tasksObj)
            
            // Get or create task object
            val existingTaskValue = doc.get(tasksObj, task.id)
            val taskObjId = if (existingTaskValue.isPresent) {
                val objId = getObjectIdFromValue(existingTaskValue.get())
                if (objId != null) {
                    objId
                } else {
                    tx.set(tasksObj, task.id, ObjectType.MAP)
                }
            } else {
                // New task - add to taskIds list
                addTaskIdToList(doc, tx, taskIdsList, task.id)
                tx.set(tasksObj, task.id, ObjectType.MAP)
            }
            
            // Set all task fields
            updateTaskObject(tx, taskObjId, task)
            
            tx.commit()
        }
    }
    
    /**
     * Delete a task from the document (hard delete - removes from map)
     * Used for replacing recurring task instances
     */
    fun deleteTask(doc: Document, taskId: String) {
        doc.startTransaction().use { tx ->
            val tasksObj = getOrCreateTasksObject(doc, tx)
            
            // Check if task exists
            val taskValue = doc.get(tasksObj, taskId)
            if (taskValue.isPresent) {
                // Delete the task from the tasks map
                tx.delete(tasksObj, taskId)
                
                // Note: We don't remove from taskIds list for now
                // The list is mainly for iteration, and missing entries won't cause issues
                // If needed, we can add list cleanup later
            }
            
            tx.commit()
        }
    }
    
    private fun updateTaskObject(tx: Transaction, taskObjId: ObjectId, task: Task) {
        // Set scalar values using the correct API
        tx.set(taskObjId, "id", task.id)
        tx.set(taskObjId, "title", task.title)
        tx.set(taskObjId, "description", task.description)
        tx.set(taskObjId, "status", task.status.name)
        if (task.priority != null) {
            tx.set(taskObjId, "priority", task.priority.name)
        }
        if (task.due != null) {
            // Convert Long timestamp to Date for Automerge
            tx.set(taskObjId, "due", java.util.Date(task.due))
        }
        // Convert Long timestamps to Date for Automerge
        tx.set(taskObjId, "entry", java.util.Date(task.entry))
        tx.set(taskObjId, "updatedAt", java.util.Date(task.updatedAt))
        
        // Write tagIds list
        writeTagIdsList(tx, taskObjId, task.tagIds)
        
        if (task.recur != null) {
            tx.set(taskObjId, "recur", task.recur)
        }
        if (task.parentId != null) {
            tx.set(taskObjId, "parentId", task.parentId)
        }
        if (task.instanceOf != null) {
            tx.set(taskObjId, "instanceOf", task.instanceOf)
        }
    }
    
    /**
     * Save tag to document
     */
    fun saveTag(doc: Document, tag: Tag) {
        doc.startTransaction().use { tx ->
            val tagsObj = getOrCreateTagsObject(doc, tx)
            
            // Get or create tagIds list
            val tagIdsList = getOrCreateTagIdsList(doc, tx, tagsObj)
            
            // Get or create tag object
            val existingTagValue = doc.get(tagsObj, tag.id)
            val tagObjId = if (existingTagValue.isPresent) {
                val objId = getObjectIdFromValue(existingTagValue.get())
                if (objId != null) {
                    objId
                } else {
                    tx.set(tagsObj, tag.id, ObjectType.MAP)
                }
            } else {
                // New tag - add to tagIds list
                addTagIdToList(doc, tx, tagIdsList, tag.id)
                tx.set(tagsObj, tag.id, ObjectType.MAP)
            }
            
            // Set all tag fields
            updateTagObject(tx, tagObjId, tag)
            
            tx.commit()
        }
    }
    
    private fun updateTagObject(tx: Transaction, tagObjId: ObjectId, tag: Tag) {
        // Set scalar values
        tx.set(tagObjId, "id", tag.id)
        tx.set(tagObjId, "name", tag.name)
        // Convert Long timestamp to Date for Automerge
        tx.set(tagObjId, "createdAt", java.util.Date(tag.createdAt))
    }
    
    /**
     * Get or create tags object in document
     */
    fun getOrCreateTagsObject(doc: Document, tx: Transaction): ObjectId {
        val root = ObjectId.ROOT
        val tagsValue = doc.get(root, TAGS_KEY)
        
        return if (tagsValue.isPresent) {
            val objId = getObjectIdFromValue(tagsValue.get())
            if (objId != null) {
                objId
            } else {
                tx.set(root, TAGS_KEY, ObjectType.MAP)
            }
        } else {
            tx.set(root, TAGS_KEY, ObjectType.MAP)
        }
    }
    
    /**
     * Get or create tagIds list
     */
    private fun getOrCreateTagIdsList(doc: Document, tx: Transaction, tagsObj: ObjectId): ObjectId {
        val tagIdsValue = doc.get(tagsObj, TAG_IDS_KEY)
        return if (tagIdsValue.isPresent) {
            val objId = getObjectIdFromValue(tagIdsValue.get())
            if (objId != null) {
                objId
            } else {
                tx.set(tagsObj, TAG_IDS_KEY, ObjectType.LIST)
            }
        } else {
            tx.set(tagsObj, TAG_IDS_KEY, ObjectType.LIST)
        }
    }
    
    /**
     * Add tag ID to tagIds list if not already present
     */
    private fun addTagIdToList(doc: Document, tx: Transaction, tagIdsList: ObjectId, tagId: String) {
        // Check if tagId already exists in list
        var index = 0L
        var found = false
        while (true) {
            val value = doc.get(tagIdsList, index)
            if (!value.isPresent) break
            val existingId = getStringFromValue(value.get())
            if (existingId == tagId) {
                found = true
                break
            }
            index++
        }
        
        if (!found) {
            // Insert at the end of list
            tx.insert(tagIdsList, index, tagId)
        }
    }
    
    /**
     * Get or create views object in document
     */
    fun getOrCreateViewsObject(doc: Document, tx: Transaction): ObjectId {
        val root = ObjectId.ROOT
        val viewsValue = doc.get(root, VIEWS_KEY)
        
        return if (viewsValue.isPresent) {
            val objId = getObjectIdFromValue(viewsValue.get())
            if (objId != null) {
                objId
            } else {
                tx.set(root, VIEWS_KEY, ObjectType.MAP)
            }
        } else {
            tx.set(root, VIEWS_KEY, ObjectType.MAP)
        }
    }
    
    /**
     * Get or create viewIds list
     */
    private fun getOrCreateViewIdsList(doc: Document, tx: Transaction, viewsObj: ObjectId): ObjectId {
        val viewIdsValue = doc.get(viewsObj, VIEW_IDS_KEY)
        return if (viewIdsValue.isPresent) {
            val objId = getObjectIdFromValue(viewIdsValue.get())
            if (objId != null) {
                objId
            } else {
                tx.set(viewsObj, VIEW_IDS_KEY, ObjectType.LIST)
            }
        } else {
            tx.set(viewsObj, VIEW_IDS_KEY, ObjectType.LIST)
        }
    }
    
    /**
     * Add view ID to viewIds list if not already present
     */
    private fun addViewIdToList(doc: Document, tx: Transaction, viewIdsList: ObjectId, viewId: String) {
        // Check if viewId already exists in list
        var index = 0L
        var found = false
        while (true) {
            val value = doc.get(viewIdsList, index)
            if (!value.isPresent) break
            val existingId = getStringFromValue(value.get())
            if (existingId == viewId) {
                found = true
                break
            }
            index++
        }
        
        if (!found) {
            // Insert at the end of list
            tx.insert(viewIdsList, index, viewId)
        }
    }
    
    /**
     * Save view to document
     */
    fun saveView(doc: Document, view: View) {
        doc.startTransaction().use { tx ->
            val viewsObj = getOrCreateViewsObject(doc, tx)
            
            // Get or create viewIds list
            val viewIdsList = getOrCreateViewIdsList(doc, tx, viewsObj)
            
            // Get or create view object
            val existingViewValue = doc.get(viewsObj, view.id)
            val viewObjId = if (existingViewValue.isPresent) {
                val objId = getObjectIdFromValue(existingViewValue.get())
                if (objId != null) {
                    objId
                } else {
                    tx.set(viewsObj, view.id, ObjectType.MAP)
                }
            } else {
                // New view - add to viewIds list
                addViewIdToList(doc, tx, viewIdsList, view.id)
                tx.set(viewsObj, view.id, ObjectType.MAP)
            }
            
            // Set all view fields
            updateViewObject(tx, viewObjId, view)
            
            tx.commit()
        }
    }
    
    /**
     * Reorder view in viewIds list
     */
    fun reorderView(doc: Document, viewId: String, newIndex: Int) {
        doc.startTransaction().use { tx ->
            val viewsObj = getOrCreateViewsObject(doc, tx)
            val viewIdsList = getOrCreateViewIdsList(doc, tx, viewsObj)
            
            // Find current index and count total items
            var currentIndex = -1L
            var listSize = 0L
            var index = 0L
            while (true) {
                val value = doc.get(viewIdsList, index)
                if (!value.isPresent) break
                val existingId = getStringFromValue(value.get())
                if (existingId == viewId) {
                    currentIndex = index
                }
                index++
                listSize++
            }
            
            if (currentIndex == -1L) return // View not found
            
            // Remove from current position
            tx.delete(viewIdsList, currentIndex)
            
            // Calculate new index (accounting for removal)
            val adjustedNewIndex = if (newIndex > currentIndex) {
                newIndex - 1 // Account for removal
            } else {
                newIndex
            }
            
            // Clamp to valid range (after removal, list has listSize - 1 items, so max index is listSize - 2)
            val maxIndex = ((listSize - 2).coerceAtLeast(0)).toInt()
            val clampedIndex = adjustedNewIndex.coerceIn(0, maxIndex)
            tx.insert(viewIdsList, clampedIndex.toLong(), viewId)
            
            tx.commit()
        }
    }
    
    /**
     * Reorder all views to match the provided order (bulk reorder)
     * This is more efficient than calling reorderView multiple times
     */
    fun reorderViews(doc: Document, viewIds: List<String>) {
        doc.startTransaction().use { tx ->
            val viewsObj = getOrCreateViewsObject(doc, tx)
            val viewIdsList = getOrCreateViewIdsList(doc, tx, viewsObj)
            
            // Clear the existing list
            var index = 0L
            while (true) {
                val value = doc.get(viewIdsList, index)
                if (!value.isPresent) break
                tx.delete(viewIdsList, index)
                index++
            }
            
            // Insert all views in the new order
            viewIds.forEachIndexed { newIndex, viewId ->
                tx.insert(viewIdsList, newIndex.toLong(), viewId)
            }
            
            tx.commit()
        }
    }
    
    private fun updateViewObject(tx: Transaction, viewObjId: ObjectId, view: View) {
        // Set scalar values
        tx.set(viewObjId, "id", view.id)
        tx.set(viewObjId, "name", view.name)
        tx.set(viewObjId, "sortBy", view.sortBy.name)
        
        // Write predicate (complex nested structure)
        writePredicateNode(tx, viewObjId, "predicate", view.predicate)
        
        // Write tagIds list
        writeTagIdsList(tx, viewObjId, view.tagIds)
        
        // Write customSortOrder (optional map)
        if (view.customSortOrder != null && view.customSortOrder.isNotEmpty()) {
            writeStringIntMap(tx, viewObjId, "customSortOrder", view.customSortOrder)
        } else {
            tx.delete(viewObjId, "customSortOrder")
        }
        
        // Write optional fields
        if (view.dueStart != null) {
            tx.set(viewObjId, "dueStart", java.util.Date(view.dueStart))
        } else {
            tx.delete(viewObjId, "dueStart")
        }
        
        if (view.dueEnd != null) {
            tx.set(viewObjId, "dueEnd", java.util.Date(view.dueEnd))
        } else {
            tx.delete(viewObjId, "dueEnd")
        }
        
        if (view.priorities != null) {
            tx.set(viewObjId, "priorities", view.priorities)
        } else {
            tx.delete(viewObjId, "priorities")
        }
    }
    
    /**
     * Write PredicateNode to document (recursive)
     */
    private fun writePredicateNode(tx: Transaction, parentObjId: ObjectId, fieldName: String, predicate: com.prio.domain.models.PredicateNode) {
        val predicateObjId = tx.set(parentObjId, fieldName, ObjectType.MAP)
        
        when (predicate) {
            is com.prio.domain.models.PredicateNode.Tag -> {
                tx.set(predicateObjId, "type", "tag")
                tx.set(predicateObjId, "tagId", predicate.tagId)
            }
            
            is com.prio.domain.models.PredicateNode.OnlyTag -> {
                tx.set(predicateObjId, "type", "onlyTag")
                tx.set(predicateObjId, "tagId", predicate.tagId)
            }
            
            is com.prio.domain.models.PredicateNode.NoTag -> {
                tx.set(predicateObjId, "type", "noTag")
            }
            
            is com.prio.domain.models.PredicateNode.BooleanValue -> {
                tx.set(predicateObjId, "type", "boolean")
                tx.set(predicateObjId, "value", predicate.value)
            }
            
            is com.prio.domain.models.PredicateNode.Status -> {
                tx.set(predicateObjId, "type", "status")
                tx.set(predicateObjId, "status", predicate.status.name)
            }
            
            is com.prio.domain.models.PredicateNode.Priority -> {
                tx.set(predicateObjId, "type", "priority")
                tx.set(predicateObjId, "priority", predicate.priority.name)
            }
            
            is com.prio.domain.models.PredicateNode.DueBefore -> {
                tx.set(predicateObjId, "type", "dueBefore")
                // Convert Long timestamp to Date for Automerge
                tx.set(predicateObjId, "timestamp", java.util.Date(predicate.timestamp))
            }
            
            is com.prio.domain.models.PredicateNode.DueAfter -> {
                tx.set(predicateObjId, "type", "dueAfter")
                // Convert Long timestamp to Date for Automerge
                tx.set(predicateObjId, "timestamp", java.util.Date(predicate.timestamp))
            }
            
            is com.prio.domain.models.PredicateNode.Recurring -> {
                tx.set(predicateObjId, "type", "recurring")
                tx.set(predicateObjId, "value", predicate.value)
            }
            
            is com.prio.domain.models.PredicateNode.Not -> {
                tx.set(predicateObjId, "type", "not")
                writePredicateNode(tx, predicateObjId, "predicate", predicate.predicate)
            }
            
            is com.prio.domain.models.PredicateNode.And -> {
                tx.set(predicateObjId, "type", "and")
                writePredicateNodeList(tx, predicateObjId, "predicates", predicate.predicates)
            }
            
            is com.prio.domain.models.PredicateNode.Or -> {
                tx.set(predicateObjId, "type", "or")
                writePredicateNodeList(tx, predicateObjId, "predicates", predicate.predicates)
            }
        }
    }
    
    /**
     * Write list of PredicateNodes to document
     */
    private fun writePredicateNodeList(tx: Transaction, parentObjId: ObjectId, fieldName: String, predicates: List<com.prio.domain.models.PredicateNode>) {
        // Delete existing list if it exists
        tx.delete(parentObjId, fieldName)
        
        // Create new list and insert all predicates
        if (predicates.isNotEmpty()) {
            val predicatesListId = tx.set(parentObjId, fieldName, ObjectType.LIST)
            predicates.forEachIndexed { index, predicate ->
                // Insert new map object at index (insert returns ObjectId)
                val predicateObjId = tx.insert(predicatesListId, index.toLong(), ObjectType.MAP)
                // Write the predicate fields directly to the object
                writePredicateNodeFields(tx, predicateObjId, predicate)
            }
        }
    }
    
    /**
     * Write PredicateNode fields directly to an object (internal helper)
     */
    private fun writePredicateNodeFields(tx: Transaction, predicateObjId: ObjectId, predicate: com.prio.domain.models.PredicateNode) {
        when (predicate) {
            is com.prio.domain.models.PredicateNode.Tag -> {
                tx.set(predicateObjId, "type", "tag")
                tx.set(predicateObjId, "tagId", predicate.tagId)
            }
            
            is com.prio.domain.models.PredicateNode.OnlyTag -> {
                tx.set(predicateObjId, "type", "onlyTag")
                tx.set(predicateObjId, "tagId", predicate.tagId)
            }
            
            is com.prio.domain.models.PredicateNode.NoTag -> {
                tx.set(predicateObjId, "type", "noTag")
            }
            
            is com.prio.domain.models.PredicateNode.BooleanValue -> {
                tx.set(predicateObjId, "type", "boolean")
                tx.set(predicateObjId, "value", predicate.value)
            }
            
            is com.prio.domain.models.PredicateNode.Status -> {
                tx.set(predicateObjId, "type", "status")
                tx.set(predicateObjId, "status", predicate.status.name)
            }
            
            is com.prio.domain.models.PredicateNode.Priority -> {
                tx.set(predicateObjId, "type", "priority")
                tx.set(predicateObjId, "priority", predicate.priority.name)
            }
            
            is com.prio.domain.models.PredicateNode.DueBefore -> {
                tx.set(predicateObjId, "type", "dueBefore")
                // Convert Long timestamp to Date for Automerge
                tx.set(predicateObjId, "timestamp", java.util.Date(predicate.timestamp))
            }
            
            is com.prio.domain.models.PredicateNode.DueAfter -> {
                tx.set(predicateObjId, "type", "dueAfter")
                // Convert Long timestamp to Date for Automerge
                tx.set(predicateObjId, "timestamp", java.util.Date(predicate.timestamp))
            }
            
            is com.prio.domain.models.PredicateNode.Recurring -> {
                tx.set(predicateObjId, "type", "recurring")
                tx.set(predicateObjId, "value", predicate.value)
            }
            
            is com.prio.domain.models.PredicateNode.Not -> {
                tx.set(predicateObjId, "type", "not")
                writePredicateNode(tx, predicateObjId, "predicate", predicate.predicate)
            }
            
            is com.prio.domain.models.PredicateNode.And -> {
                tx.set(predicateObjId, "type", "and")
                writePredicateNodeList(tx, predicateObjId, "predicates", predicate.predicates)
            }
            
            is com.prio.domain.models.PredicateNode.Or -> {
                tx.set(predicateObjId, "type", "or")
                writePredicateNodeList(tx, predicateObjId, "predicates", predicate.predicates)
            }
        }
    }
    
    /**
     * Write string-to-int map to document
     * Note: Simplified implementation - stores as map with string keys
     */
    private fun writeStringIntMap(tx: Transaction, parentObjId: ObjectId, fieldName: String, map: Map<String, Int>) {
        val mapId = tx.set(parentObjId, fieldName, ObjectType.MAP)
        map.forEach { (key, value) ->
            // Automerge accepts Int directly, not Long
            tx.set(mapId, key, value)
        }
    }
    
    // ==================== Batch Insert Methods ====================
    // These methods are optimized for bulk operations and accept a Transaction
    // to allow multiple operations in a single transaction.
    
    /**
     * Batch insert multiple tasks in a single transaction
     * More efficient than calling saveTask() multiple times
     * Optimized: Calculates list length once, then appends all new tasks sequentially (O(n) instead of O(n²))
     */
    fun batchInsertTasks(doc: Document, tx: Transaction, tasks: List<Task>) {
        val tasksObj = getOrCreateTasksObject(doc, tx)
        val taskIdsList = getOrCreateTaskIdsList(doc, tx, tasksObj)
        
        // Get current list length once (O(n) operation, but only done once)
        val currentListLength = getListLength(doc, taskIdsList)
        val newTaskIds = mutableListOf<String>()
        var nextIndex = currentListLength
        
        tasks.forEach { task ->
            // Get or create task object
            val existingTaskValue = doc.get(tasksObj, task.id)
            val taskObjId = if (existingTaskValue.isPresent) {
                val objId = getObjectIdFromValue(existingTaskValue.get())
                if (objId != null) {
                    objId
                } else {
                    // Existing entry but not an object - recreate it
                    tx.set(tasksObj, task.id, ObjectType.MAP)
                }
            } else {
                // New task - collect ID for batch append
                newTaskIds.add(task.id)
                // Create the task object (returns ObjectId)
                tx.set(tasksObj, task.id, ObjectType.MAP)
            }
            
            // Set all task fields
            updateTaskObject(tx, taskObjId, task)
        }
        
        // Batch append all new task IDs at once (O(n) instead of O(n²))
        if (newTaskIds.isNotEmpty()) {
            batchAppendToList(tx, taskIdsList, newTaskIds, nextIndex)
        }
    }
    
    /**
     * Batch insert multiple tags in a single transaction
     * Optimized: Checks for existing tags once, then batch appends new ones (O(n) instead of O(n²))
     */
    fun batchInsertTags(doc: Document, tx: Transaction, tags: List<Tag>) {
        val tagsObj = getOrCreateTagsObject(doc, tx)
        val tagIdsList = getOrCreateTagIdsList(doc, tx, tagsObj)
        
        // Get existing tag IDs once to check for duplicates
        val existingTagIds = mutableSetOf<String>()
        var index = 0L
        while (true) {
            val value = doc.get(tagIdsList, index)
            if (!value.isPresent) break
            val existingId = getStringFromValue(value.get())
            if (existingId != null) {
                existingTagIds.add(existingId)
            }
            index++
        }
        
        val currentListLength = index
        val newTagIds = mutableListOf<String>()
        var nextIndex = currentListLength
        
        tags.forEach { tag ->
            // Get or create tag object
            val existingTagValue = doc.get(tagsObj, tag.id)
            val tagObjId = if (existingTagValue.isPresent) {
                val objId = getObjectIdFromValue(existingTagValue.get())
                if (objId != null) {
                    objId
                } else {
                    tx.set(tagsObj, tag.id, ObjectType.MAP)
                }
            } else {
                // New tag - collect ID for batch append if not already in list
                if (!existingTagIds.contains(tag.id)) {
                    newTagIds.add(tag.id)
                    existingTagIds.add(tag.id) // Prevent duplicates in this batch
                }
                tx.set(tagsObj, tag.id, ObjectType.MAP)
            }
            
            // Set all tag fields
            updateTagObject(tx, tagObjId, tag)
        }
        
        // Batch append all new tag IDs at once (O(n) instead of O(n²))
        if (newTagIds.isNotEmpty()) {
            batchAppendToList(tx, tagIdsList, newTagIds, nextIndex)
        }
    }
    
    /**
     * Batch insert multiple views in a single transaction
     * Optimized: Checks for existing views once, then batch appends new ones (O(n) instead of O(n²))
     */
    fun batchInsertViews(doc: Document, tx: Transaction, views: List<View>) {
        val viewsObj = getOrCreateViewsObject(doc, tx)
        val viewIdsList = getOrCreateViewIdsList(doc, tx, viewsObj)
        
        // Get existing view IDs once to check for duplicates
        val existingViewIds = mutableSetOf<String>()
        var index = 0L
        while (true) {
            val value = doc.get(viewIdsList, index)
            if (!value.isPresent) break
            val existingId = getStringFromValue(value.get())
            if (existingId != null) {
                existingViewIds.add(existingId)
            }
            index++
        }
        
        val currentListLength = index
        val newViewIds = mutableListOf<String>()
        var nextIndex = currentListLength
        
        views.forEach { view ->
            // Get or create view object
            val existingViewValue = doc.get(viewsObj, view.id)
            val viewObjId = if (existingViewValue.isPresent) {
                val objId = getObjectIdFromValue(existingViewValue.get())
                if (objId != null) {
                    objId
                } else {
                    tx.set(viewsObj, view.id, ObjectType.MAP)
                }
            } else {
                // New view - collect ID for batch append if not already in list
                if (!existingViewIds.contains(view.id)) {
                    newViewIds.add(view.id)
                    existingViewIds.add(view.id) // Prevent duplicates in this batch
                }
                tx.set(viewsObj, view.id, ObjectType.MAP)
            }
            
            // Set all view fields
            updateViewObject(tx, viewObjId, view)
        }
        
        // Batch append all new view IDs at once (O(n) instead of O(n²))
        if (newViewIds.isNotEmpty()) {
            batchAppendToList(tx, viewIdsList, newViewIds, nextIndex)
        }
    }
}
