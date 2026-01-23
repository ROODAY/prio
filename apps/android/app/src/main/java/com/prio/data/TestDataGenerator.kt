package com.prio.data

import com.prio.domain.models.*
import org.automerge.Document
import java.util.Calendar
import java.util.Random
import kotlin.random.Random as KotlinRandom

/**
 * Generates test data for stress testing and development
 * Uses batch transactions for efficient bulk operations
 */
object TestDataGenerator {
    private val random = Random()
    private val kotlinRandom = KotlinRandom.Default
    
    /**
     * Configuration for data generation
     */
    data class Config(
        val numTasks: Int = 100,
        val numTags: Int = 10,
        val numViews: Int = 5,
        val tagDistribution: Float = 0.7f, // 70% of tasks have tags
        val completedRatio: Float = 0.2f, // 20% of tasks are completed
        val withDueDates: Float = 0.5f, // 50% of tasks have due dates
        val withPriorities: Float = 0.4f, // 40% of tasks have priorities
        val recurringRatio: Float = 0.1f // 10% of tasks are recurring
    )
    
    /**
     * Result of data generation
     */
    data class GenerationResult(
        val tasksCreated: Int,
        val tagsCreated: Int,
        val viewsCreated: Int,
        val timeMs: Long
    )
    
    /**
     * Generate test data and add to document using batch transactions
     * This REPLACES all existing data (dev-only feature)
     * 
     * @param documentManager The DocumentManager to use
     * @param config Configuration for generation
     * @return GenerationResult with counts of created entities
     */
    fun generateTestData(
        documentManager: DocumentManager,
        config: Config = Config()
    ): GenerationResult {
        val startTime = System.currentTimeMillis()
        
        // Wipe existing data first (dev-only: replace mode)
        documentManager.wipeAllData()
        val document = documentManager.getDocument()
        
        // Generate tags first (needed for task relationships)
        val tags = generateTags(config.numTags, documentManager)
        
        // Generate tasks
        val tasks = generateTasks(config, tags, documentManager)
        
        // Generate views
        val views = generateViews(config, tags, documentManager)
        
        // Batch insert everything in a single transaction
        document.startTransaction().use { tx ->
            // Insert all tags
            AutomergeConverter.batchInsertTags(document, tx, tags)
            
            // Insert all tasks
            AutomergeConverter.batchInsertTasks(document, tx, tasks)
            
            // Insert all views
            AutomergeConverter.batchInsertViews(document, tx, views)
            
            tx.commit()
        }
        
        documentManager.save()
        
        return GenerationResult(
            tasksCreated = tasks.size,
            tagsCreated = tags.size,
            viewsCreated = views.size,
            timeMs = System.currentTimeMillis() - startTime
        )
    }
    
    /**
     * Generate realistic tags
     */
    private fun generateTags(count: Int, documentManager: DocumentManager): List<Tag> {
        val tagNames = listOf(
            "Work", "Personal", "Urgent", "Home", "Shopping",
            "Health", "Finance", "Travel", "Family", "Projects",
            "Meetings", "Deadlines", "Ideas", "Backlog", "Review"
        )
        
        val tags = mutableListOf<Tag>()
        val now = System.currentTimeMillis()
        
        for (i in 0 until count) {
            val name = if (i < tagNames.size) {
                tagNames[i]
            } else {
                "Tag-${i + 1}"
            }
            
            tags.add(
                Tag(
                    id = documentManager.generateId(),
                    name = name,
                    createdAt = now - kotlinRandom.nextLong(0, 30 * 24 * 60 * 60 * 1000L) // Random time in last 30 days
                )
            )
        }
        
        return tags
    }
    
    /**
     * Generate realistic tasks
     */
    private fun generateTasks(
        config: Config,
        tags: List<Tag>,
        documentManager: DocumentManager
    ): List<Task> {
        val taskTemplates = listOf(
            "Review {category}",
            "Complete {action}",
            "Follow up on {item}",
            "Schedule {event}",
            "Update {resource}",
            "Prepare {item}",
            "Research {topic}",
            "Call {person}",
            "Email {person} about {topic}",
            "Organize {item}"
        )
        
        val actions = listOf("report", "documentation", "presentation", "analysis", "review", "plan")
        val categories = listOf("project", "budget", "timeline", "requirements", "design", "testing")
        val items = listOf("meeting notes", "proposal", "contract", "invoice", "report", "presentation")
        val events = listOf("meeting", "appointment", "call", "review", "demo", "workshop")
        val resources = listOf("database", "documentation", "codebase", "website", "dashboard")
        val topics = listOf("performance", "security", "scalability", "usability", "features")
        val people = listOf("client", "team", "manager", "stakeholder", "vendor", "partner")
        
        val tasks = mutableListOf<Task>()
        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance()
        
        for (i in 0 until config.numTasks) {
            // Generate title
            val template = taskTemplates[kotlinRandom.nextInt(taskTemplates.size)]
            val title = template
                .replace("{category}", categories.random())
                .replace("{action}", actions.random())
                .replace("{item}", items.random())
                .replace("{event}", events.random())
                .replace("{resource}", resources.random())
                .replace("{topic}", topics.random())
                .replace("{person}", people.random())
            
            // Generate description (some tasks have descriptions, some don't)
            val description = if (kotlinRandom.nextFloat() < 0.6f) {
                generateDescription()
            } else {
                ""
            }
            
            // Determine status
            val status = when {
                kotlinRandom.nextFloat() < config.completedRatio -> TaskStatus.COMPLETED
                kotlinRandom.nextFloat() < 0.05f -> TaskStatus.DELETED
                else -> TaskStatus.PENDING
            }
            
            // Generate priority (some tasks have priorities)
            val priority = if (kotlinRandom.nextFloat() < config.withPriorities) {
                TaskPriority.values().random()
            } else {
                null
            }
            
            // Generate due date (some tasks have due dates)
            val due = if (kotlinRandom.nextFloat() < config.withDueDates) {
                // Random date within ±30 days from now
                val daysOffset = kotlinRandom.nextInt(-30, 31)
                calendar.timeInMillis = now
                calendar.add(Calendar.DAY_OF_YEAR, daysOffset)
                calendar.set(Calendar.HOUR_OF_DAY, kotlinRandom.nextInt(9, 18))
                calendar.set(Calendar.MINUTE, kotlinRandom.nextInt(0, 60))
                calendar.timeInMillis
            } else {
                null
            }
            
            // Generate entry time (random time in last 60 days)
            val entry = now - kotlinRandom.nextLong(0, 60 * 24 * 60 * 60 * 1000L)
            
            // Generate tagIds (some tasks have tags)
            val tagIds = if (tags.isNotEmpty() && kotlinRandom.nextFloat() < config.tagDistribution) {
                val numTags = kotlinRandom.nextInt(1, minOf(4, tags.size + 1))
                tags.shuffled().take(numTags).map { it.id }
            } else {
                emptyList()
            }
            
            // Generate recurrence (some tasks are recurring)
            val recur = if (kotlinRandom.nextFloat() < config.recurringRatio) {
                listOf("daily", "weekly", "monthly").random()
            } else {
                null
            }
            
            tasks.add(
                Task(
                    id = documentManager.generateId(),
                    title = title,
                    description = description,
                    status = status,
                    priority = priority,
                    due = due,
                    entry = entry,
                    updatedAt = entry + kotlinRandom.nextLong(0, 7 * 24 * 60 * 60 * 1000L), // Updated within a week of entry
                    tagIds = tagIds,
                    recur = recur,
                    parentId = null,
                    instanceOf = null
                )
            )
        }
        
        return tasks
    }
    
    /**
     * Generate realistic task description
     */
    private fun generateDescription(): String {
        val descriptions = listOf(
            "Need to review and provide feedback",
            "Follow up on previous discussion",
            "Ensure all requirements are met",
            "Coordinate with team members",
            "Check for any blockers or issues",
            "Update stakeholders on progress",
            "Verify implementation details",
            "Prepare necessary documentation",
            "Schedule follow-up meeting if needed",
            "Review and approve before proceeding"
        )
        
        return descriptions.random()
    }
    
    /**
     * Generate realistic views with predicates
     */
    private fun generateViews(
        config: Config,
        tags: List<Tag>,
        documentManager: DocumentManager
    ): List<View> {
        val views = mutableListOf<View>()
        val now = System.currentTimeMillis()
        
        // Create some standard views
        val standardViews = listOf(
            "All Tasks" to PredicateNode.BooleanValue(true),
            "Pending" to PredicateNode.Status(TaskStatus.PENDING),
            "Completed" to PredicateNode.Status(TaskStatus.COMPLETED),
            "No Tags" to PredicateNode.NoTag
        )
        
        standardViews.forEachIndexed { index, (name, predicate) ->
            views.add(
                View(
                    id = documentManager.generateId(),
                    name = name,
                    sortBy = SortBy.ENTRY,
                    predicate = predicate,
                    tagIds = emptyList(),
                    customSortOrder = null,
                    dueStart = null,
                    dueEnd = null,
                    priorities = null
                )
            )
        }
        
        // Create tag-based views
        if (tags.isNotEmpty()) {
            val tagViewsCount = minOf(config.numViews - standardViews.size, tags.size)
            tags.take(tagViewsCount).forEach { tag ->
                views.add(
                    View(
                        id = documentManager.generateId(),
                        name = tag.name,
                        sortBy = SortBy.DUE_DATE,
                        predicate = PredicateNode.Tag(tag.id),
                        tagIds = listOf(tag.id),
                        customSortOrder = null,
                        dueStart = null,
                        dueEnd = null,
                        priorities = null
                    )
                )
            }
        }
        
        // Create complex views with AND predicates
        if (tags.size >= 2 && views.size < config.numViews) {
            val remaining = config.numViews - views.size
            for (i in 0 until remaining) {
                val tag1 = tags.random()
                val tag2 = tags.filter { it.id != tag1.id }.randomOrNull()
                
                val predicate = if (tag2 != null && kotlinRandom.nextFloat() < 0.5f) {
                    // AND predicate with two tags
                    PredicateNode.And(
                        listOf(
                            PredicateNode.Tag(tag1.id),
                            PredicateNode.Tag(tag2.id)
                        )
                    )
                } else {
                    // Single tag with status filter
                    PredicateNode.And(
                        listOf(
                            PredicateNode.Tag(tag1.id),
                            PredicateNode.Status(TaskStatus.PENDING)
                        )
                    )
                }
                
                views.add(
                    View(
                        id = documentManager.generateId(),
                        name = "${tag1.name} ${if (tag2 != null) "& ${tag2.name}" else "Pending"}",
                        sortBy = SortBy.values().random(),
                        predicate = predicate,
                        tagIds = listOf(tag1.id),
                        customSortOrder = null,
                        dueStart = null,
                        dueEnd = null,
                        priorities = null
                    )
                )
            }
        }
        
        return views
    }
}
