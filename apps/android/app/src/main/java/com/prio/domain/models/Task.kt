package com.prio.domain.models

/**
 * Task status enum
 */
enum class TaskStatus {
    PENDING,
    COMPLETED,
    DELETED,
    WAITING,
    RECURRING
}

/**
 * Task priority enum
 */
enum class TaskPriority {
    H, M, L
}

/**
 * Task data class
 */
data class Task(
    val id: String, // UUID
    val title: String,
    val description: String,
    val status: TaskStatus,
    val priority: TaskPriority?, // null means no priority
    val due: Long?, // Unix timestamp, null if no due date
    val entry: Long, // Unix timestamp (creation)
    val updatedAt: Long, // Unix timestamp (last modification)
    val tagIds: List<String>, // References to Tag.id
    
    // Recurrence (Phase 1)
    val recur: String? = null, // Recurrence pattern (e.g., "daily", "weekly", "monthly", "1st,15th")
    val parentId: String? = null, // For recurring parent tasks (null for instances)
    val instanceOf: String? = null // Reference to parent recurring task ID
)
