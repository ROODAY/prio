import { PredicateNode, Task, Tag } from "../models";

/**
 * Evaluation context for predicates
 */
export type EvaluationContext = {
  tags: Record<string, Tag>; // All tags for lookup
};

/**
 * Evaluates a predicate node against a task
 *
 * This function recursively evaluates the predicate tree stored in the Automerge document.
 * Predicates are stored as structured data (PredicateNode), not JSON strings.
 */
export function evaluatePredicate(
  predicate: PredicateNode,
  task: Task,
  context: EvaluationContext
): boolean {
  switch (predicate.type) {
    case "tag":
      return task.tagIds.includes(predicate.tagId);

    case "onlyTag":
      return task.tagIds.length === 1 && task.tagIds[0] === predicate.tagId;

    case "noTag":
      return task.tagIds.length === 0;

    case "boolean":
      return predicate.value;

    case "status":
      return task.status === predicate.status;

    case "priority":
      return task.priority === predicate.priority;

    case "dueBefore":
      return task.due !== null && task.due < predicate.timestamp;

    case "dueAfter":
      return task.due !== null && task.due > predicate.timestamp;

    case "recurring":
      return (task.recur !== undefined) === predicate.value;

    case "not":
      return !evaluatePredicate(predicate.predicate, task, context);

    case "and":
      return predicate.predicates.every((p) =>
        evaluatePredicate(p, task, context)
      );

    case "or":
      return predicate.predicates.some((p) =>
        evaluatePredicate(p, task, context)
      );

    default:
      // TypeScript exhaustiveness check
      const _exhaustive: never = predicate;
      return false;
  }
}
