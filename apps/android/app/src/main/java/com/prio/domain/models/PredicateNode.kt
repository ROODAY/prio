package com.prio.domain.models

/**
 * Predicate structure (stored directly in Automerge, not as JSON string)
 * Using sealed class for type-safe pattern matching
 */
sealed class PredicateNode {
    data class Tag(val tagId: String) : PredicateNode()
    data class OnlyTag(val tagId: String) : PredicateNode()
    object NoTag : PredicateNode()
    data class BooleanValue(val value: Boolean) : PredicateNode()
    data class Status(val status: TaskStatus) : PredicateNode()
    data class Priority(val priority: TaskPriority) : PredicateNode()
    data class DueBefore(val timestamp: Long) : PredicateNode()
    data class DueAfter(val timestamp: Long) : PredicateNode()
    data class Recurring(val value: Boolean) : PredicateNode()
    data class Not(val predicate: PredicateNode) : PredicateNode()
    data class And(val predicates: List<PredicateNode>) : PredicateNode()
    data class Or(val predicates: List<PredicateNode>) : PredicateNode()
}
