package com.prio.domain.models

/**
 * Sort order enum
 */
enum class SortBy {
    DUE_DATE,
    NAME,
    ENTRY,
    CUSTOM
}

/**
 * View data class
 */
data class View(
    val id: String,
    val name: String,
    val sortBy: SortBy,
    val predicate: PredicateNode, // Structured predicate tree
    val tagIds: List<String>, // Default tags for this view
    val customSortOrder: Map<String, Int>? = null, // Task ID -> sort order
    val dueStart: Long? = null, // Unix timestamp
    val dueEnd: Long? = null, // Unix timestamp
    val priorities: String? = null // Comma-separated priority filter
)
