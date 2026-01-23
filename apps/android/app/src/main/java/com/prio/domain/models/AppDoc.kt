package com.prio.domain.models

/**
 * Automerge document structure - THIS IS WHAT WE STORE
 */
data class AppDoc(
    val tasks: Map<String, Task>, // Task.id -> Task (all tasks in the app)
    val tags: Map<String, Tag>, // Tag.id -> Tag (all tags in the app)
    val views: Map<String, View>, // View.id -> View (all custom views)
    val metadata: Metadata
) {
    data class Metadata(
        val version: Int, // Schema version for migrations
        val lastSynced: Long? = null // Last sync timestamp (Phase 4+)
    )
}
