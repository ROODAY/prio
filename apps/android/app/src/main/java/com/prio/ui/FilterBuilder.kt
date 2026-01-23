package com.prio.ui

import com.prio.domain.models.PredicateNode
import com.prio.domain.models.TaskPriority
import com.prio.domain.models.TaskStatus

/**
 * FilterType - UI representation of filters for the predicate builder
 * This is a simplified representation that maps to PredicateNode types
 */
sealed class FilterType {
    data class HasTag(val tagId: String, val tagName: String) : FilterType()
    object NoTags : FilterType()
    data class Status(val status: TaskStatus) : FilterType()
    data class Priority(val priority: TaskPriority) : FilterType()
    
    /**
     * Convert FilterType to PredicateNode
     */
    fun toPredicateNode(): PredicateNode {
        return when (this) {
            is HasTag -> PredicateNode.Tag(tagId)
            is NoTags -> PredicateNode.NoTag
            is Status -> PredicateNode.Status(status)
            is Priority -> PredicateNode.Priority(priority)
        }
    }
    
    /**
     * Get display name for this filter
     */
    fun getDisplayName(): String {
        return when (this) {
            is HasTag -> "Tag: $tagName"
            is NoTags -> "No Tags"
            is Status -> "Status: ${status.name}"
            is Priority -> "Priority: ${priority.name}"
        }
    }
}

/**
 * Convert PredicateNode to FilterType (for editing existing views)
 * Handles simple AND predicates with basic filter types
 */
fun PredicateNode.toFilterTypes(tags: Map<String, com.prio.domain.models.Tag>): List<FilterType> {
    return when (this) {
        is PredicateNode.And -> {
            predicates.flatMap { it.toFilterTypes(tags) }
        }
        is PredicateNode.Tag -> {
            val tag = tags[tagId]
            if (tag != null) {
                listOf(FilterType.HasTag(tagId, tag.name))
            } else {
                emptyList()
            }
        }
        is PredicateNode.NoTag -> {
            listOf(FilterType.NoTags)
        }
        is PredicateNode.Status -> {
            listOf(FilterType.Status(status))
        }
        is PredicateNode.Priority -> {
            listOf(FilterType.Priority(priority))
        }
        is PredicateNode.BooleanValue -> {
            // BooleanValue(true) means "all tasks" - no filters
            emptyList()
        }
        else -> {
            // Complex predicates (Or, Not, etc.) not supported in Phase 1
            // Return empty list - user will need to rebuild filters
            emptyList()
        }
    }
}

/**
 * Convert list of FilterTypes to PredicateNode
 * All filters are ANDed together
 */
fun List<FilterType>.toPredicateNode(): PredicateNode {
    return when {
        isEmpty() -> PredicateNode.BooleanValue(true) // No filters = show all
        size == 1 -> first().toPredicateNode()
        else -> PredicateNode.And(map { it.toPredicateNode() })
    }
}

/**
 * Handle mutual exclusivity between NoTags and HasTag filters
 * If NoTags is added, remove all HasTag filters (and vice versa)
 */
fun addFilterWithMutualExclusivity(
    newFilter: FilterType,
    existingFilters: List<FilterType>
): List<FilterType> {
    return when (newFilter) {
        is FilterType.NoTags -> {
            // Remove all HasTag filters, add NoTags
            existingFilters.filter { it !is FilterType.HasTag } + newFilter
        }
        is FilterType.HasTag -> {
            // Remove NoTags if present, add new tag
            existingFilters.filter { it !is FilterType.NoTags } + newFilter
        }
        else -> {
            // Other filters can coexist
            existingFilters + newFilter
        }
    }
}
