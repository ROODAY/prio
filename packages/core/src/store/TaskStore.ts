import { Task, Tag, View } from "../models";

/**
 * Store Contract (UI Talks Only to This)
 *
 * This interface defines the single API that UI components use to interact with app state.
 * All mutations go through TaskStore - UI never directly mutates tasks.
 */
export interface TaskStore {
  // Task operations
  getTasks(): Task[];
  getTaskById(id: string): Task | null;
  addTask(task: Partial<Task>): string; // Returns task ID
  updateTask(id: string, updates: Partial<Task>): void;
  deleteTask(id: string): void; // Soft delete (status = "deleted")
  toggleTask(id: string): void;

  // Recurrence (Phase 1)
  createRecurringTask(task: Partial<Task>, recurPattern: string): string; // Returns parent task ID
  generateRecurringInstances(parentTaskId: string, until?: number): void; // Generate instances up to date
  completeRecurringInstance(instanceId: string): void; // Complete instance, generate next if needed

  // Future: Dependencies & Subtasks (abstractions ready)
  // addDependency(taskId: string, dependsOnId: string): void
  // removeDependency(taskId: string, dependsOnId: string): void
  // getBlockedTasks(taskId: string): Task[]  // Tasks that depend on this
  // getDependentTasks(taskId: string): Task[]  // Tasks this depends on
  // createSubtask(parentId: string, task: Partial<Task>): string

  // Tag operations
  getTags(): Tag[];
  getTagById(id: string): Tag | null;
  getTagByName(name: string): Tag | null;
  addTag(name: string): string; // Returns tag ID
  getOrAddTagByName(name: string): string; // Returns tag ID

  // View operations
  getViews(): View[];
  getViewById(id: string): View | null;
  addView(view: Partial<View>): string; // Returns view ID
  updateView(id: string, updates: Partial<View>): void;

  // Filtering & querying
  getTasksForView(viewId: string): Task[]; // Applies predicate + sorting
  // Internally: parses predicate, evaluates against all tasks, applies sorting

  // Reactivity
  subscribe(cb: () => void): () => void; // Unsubscribe function

  // Persistence (handled automatically by Repo via DocHandle)
  // No need to expose save/load - Repo handles it automatically
}
