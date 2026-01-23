package com.prio.domain.store

import com.prio.domain.models.PredicateNode
import com.prio.domain.models.Task
import com.prio.domain.models.Tag

/**
 * Evaluation context for predicates
 */
data class EvaluationContext(
    val tags: Map<String, Tag> // All tags for lookup
)

/**
 * Evaluates a predicate node against a task
 *
 * This function recursively evaluates the predicate tree stored in the Automerge document.
 * Predicates are stored as structured data (PredicateNode), not JSON strings.
 */
fun evaluatePredicate(
    predicate: PredicateNode,
    task: Task,
    context: EvaluationContext
): Boolean {
    return when (predicate) {
        is PredicateNode.Tag -> {
            task.tagIds.contains(predicate.tagId)
        }
        
        is PredicateNode.OnlyTag -> {
            task.tagIds.size == 1 && task.tagIds[0] == predicate.tagId
        }
        
        is PredicateNode.NoTag -> {
            task.tagIds.isEmpty()
        }
        
        is PredicateNode.BooleanValue -> {
            predicate.value
        }
        
        is PredicateNode.Status -> {
            task.status == predicate.status
        }
        
        is PredicateNode.Priority -> {
            task.priority == predicate.priority
        }
        
        is PredicateNode.DueBefore -> {
            task.due != null && task.due < predicate.timestamp
        }
        
        is PredicateNode.DueAfter -> {
            task.due != null && task.due > predicate.timestamp
        }
        
        is PredicateNode.Recurring -> {
            (task.recur != null) == predicate.value
        }
        
        is PredicateNode.Not -> {
            !evaluatePredicate(predicate.predicate, task, context)
        }
        
        is PredicateNode.And -> {
            predicate.predicates.all { p ->
                evaluatePredicate(p, task, context)
            }
        }
        
        is PredicateNode.Or -> {
            predicate.predicates.any { p ->
                evaluatePredicate(p, task, context)
            }
        }
    }
}
