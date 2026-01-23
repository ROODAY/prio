import { DocHandle } from "@automerge/automerge-repo/slim";
import { DocumentManager } from "../crdt";
import { Task, Tag, View, AppDoc, SortBy, PredicateNode } from "../models";
import { TaskStore } from "./TaskStore";
import { evaluatePredicate, EvaluationContext } from "./predicateEvaluator";

/**
 * Generate a UUID (platform-agnostic)
 * Uses crypto.randomUUID() if available, otherwise falls back to a simple implementation
 */
function generateUUID(): string {
  // Use standard Web Crypto API if available (Node.js 19+, browsers, Deno)
  if (typeof crypto !== "undefined" && crypto.randomUUID) {
    return crypto.randomUUID();
  }
  
  // Fallback for environments without crypto.randomUUID()
  // Simple UUID v4 implementation
  return "xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx".replace(/[xy]/g, (c) => {
    const r = (Math.random() * 16) | 0;
    const v = c === "x" ? r : (r & 0x3) | 0x8;
    return v.toString(16);
  });
}

/**
 * TaskStoreImpl implements TaskStore using Automerge Repo + DocHandle
 *
 * All mutations use docHandle.change() which automatically persists via Repo.
 * Subscriptions listen to DocHandle "change" events for reactivity.
 */
export class TaskStoreImpl implements TaskStore {
  private docManager: DocumentManager;
  private docHandle: DocHandle<AppDoc> | null = null;
  private subscribers: Set<() => void> = new Set();
  private initPromise: Promise<void>;

  constructor(docManager: DocumentManager) {
    this.docManager = docManager;
    this.initPromise = this.initialize();
  }

  private async initialize(): Promise<void> {
    this.docHandle = await this.docManager.getDocHandle();

    // Subscribe to document changes for reactivity
    this.docHandle.on("change", () => {
      this.notifySubscribers();
    });
  }

  private async ensureInitialized(): Promise<void> {
    if (!this.docHandle) {
      await this.initPromise;
    }
  }

  /**
   * Public method to wait for TaskStore to be fully initialized
   */
  async waitForReady(): Promise<void> {
    await this.ensureInitialized();
  }

  private notifySubscribers(): void {
    this.subscribers.forEach((cb) => cb());
  }

  private getDoc(): AppDoc {
    if (!this.docHandle) {
      throw new Error("TaskStore not initialized");
    }
    return this.docHandle.docSync();
  }

  // Task operations

  getTasks(): Task[] {
    const doc = this.getDoc();
    return Object.values(doc.tasks);
  }

  getTaskById(id: string): Task | null {
    const doc = this.getDoc();
    return doc.tasks[id] || null;
  }

  addTask(task: Partial<Task>): string {
    const doc = this.getDoc();
    const now = Date.now();
    const taskId = task.id || generateUUID();

    const newTask: Task = {
      id: taskId,
      title: task.title || "",
      description: task.description || "",
      status: task.status || "pending",
      priority: task.priority ?? null,
      due: task.due ?? null,
      entry: task.entry || now,
      updatedAt: now,
      tagIds: task.tagIds || [],
      ...(task.recur && { recur: task.recur }),
      ...(task.parentId && { parentId: task.parentId }),
      ...(task.instanceOf && { instanceOf: task.instanceOf }),
    };

    this.docHandle!.change((doc: AppDoc) => {
      doc.tasks[taskId] = newTask;
    });

    return taskId;
  }

  updateTask(id: string, updates: Partial<Task>): void {
    const doc = this.getDoc();
    if (!doc.tasks[id]) {
      throw new Error(`Task ${id} not found`);
    }

    this.docHandle!.change((doc: AppDoc) => {
      const task = doc.tasks[id];
      if (task) {
        Object.assign(task, updates, { updatedAt: Date.now() });
      }
    });
  }

  deleteTask(id: string): void {
    // Soft delete (status = "deleted")
    this.updateTask(id, { status: "deleted" });
  }

  toggleTask(id: string): void {
    const task = this.getTaskById(id);
    if (!task) return;

    const newStatus = task.status === "completed" ? "pending" : "completed";
    this.updateTask(id, { status: newStatus });
  }

  // Recurrence (Phase 1)

  createRecurringTask(task: Partial<Task>, recurPattern: string): string {
    const now = Date.now();
    const parentId = task.id || generateUUID();

    // Create parent task with recur pattern
    const parentTask: Task = {
      id: parentId,
      title: task.title || "",
      description: task.description || "",
      status: "recurring",
      priority: task.priority ?? null,
      due: task.due ?? null,
      entry: task.entry || now,
      updatedAt: now,
      tagIds: task.tagIds || [],
      recur: recurPattern,
    };

    this.docHandle!.change((doc: AppDoc) => {
      doc.tasks[parentId] = parentTask;
    });

    // Generate initial instances
    this.generateRecurringInstances(parentId);

    return parentId;
  }

  generateRecurringInstances(parentTaskId: string, until?: number): void {
    const doc = this.getDoc();
    const parent = doc.tasks[parentTaskId];
    if (!parent || !parent.recur) {
      return;
    }

    const now = Date.now();
    const endDate = until || now + 90 * 24 * 60 * 60 * 1000; // Default: 90 days ahead

    // Find existing instances
    const existingInstances = Object.values(doc.tasks).filter(
      (t) => t.instanceOf === parentTaskId
    );

    // Generate instances based on recurrence pattern
    const instances = this.parseRecurrencePattern(
      parent.recur,
      parent.due || now,
      endDate,
      existingInstances,
      parentTaskId
    );

    this.docHandle!.change((doc: AppDoc) => {
      instances.forEach((instance) => {
        doc.tasks[instance.id] = instance;
      });
    });
  }

  completeRecurringInstance(instanceId: string): void {
    const instance = this.getTaskById(instanceId);
    if (!instance || !instance.instanceOf) {
      return;
    }

    // Mark instance as completed
    this.updateTask(instanceId, { status: "completed" });

    // Generate next instance if needed
    const parentId = instance.instanceOf;
    this.generateRecurringInstances(parentId);
  }

  // Simple recurrence parser (Phase 1 - can be enhanced later)
  private parseRecurrencePattern(
    pattern: string,
    startDate: number,
    endDate: number,
    existingInstances: Task[],
    parentId: string
  ): Task[] {
    const instances: Task[] = [];
    const now = Date.now();

    // Simple patterns: "daily", "weekly", "monthly"
    // For Phase 1, we'll implement basic patterns
    // More complex patterns can be added later

    let currentDate = startDate;
    const existingDates = new Set(
      existingInstances.map((t) => t.due || 0).filter((d) => d > 0)
    );

    if (pattern === "daily") {
      while (currentDate <= endDate) {
        if (currentDate >= now && !existingDates.has(currentDate)) {
          instances.push(this.createRecurringInstance(parentId, currentDate));
        }
        currentDate += 24 * 60 * 60 * 1000; // Add 1 day
      }
    } else if (pattern === "weekly") {
      while (currentDate <= endDate) {
        if (currentDate >= now && !existingDates.has(currentDate)) {
          instances.push(this.createRecurringInstance(parentId, currentDate));
        }
        currentDate += 7 * 24 * 60 * 60 * 1000; // Add 1 week
      }
    } else if (pattern === "monthly") {
      while (currentDate <= endDate) {
        if (currentDate >= now && !existingDates.has(currentDate)) {
          instances.push(this.createRecurringInstance(parentId, currentDate));
        }
        // Add 1 month (approximate - 30 days)
        currentDate += 30 * 24 * 60 * 60 * 1000;
      }
    }

    return instances;
  }

  private createRecurringInstance(parentId: string, dueDate: number): Task {
    const parent = this.getTaskById(parentId);
    if (!parent) {
      throw new Error(`Parent task ${parentId} not found`);
    }

    const instanceId = generateUUID();
    const now = Date.now();

    return {
      id: instanceId,
      title: parent.title,
      description: parent.description,
      status: "pending",
      priority: parent.priority,
      due: dueDate,
      entry: now,
      updatedAt: now,
      tagIds: [...parent.tagIds],
      instanceOf: parentId,
    };
  }

  // Tag operations

  getTags(): Tag[] {
    const doc = this.getDoc();
    return Object.values(doc.tags);
  }

  getTagById(id: string): Tag | null {
    const doc = this.getDoc();
    return doc.tags[id] || null;
  }

  getTagByName(name: string): Tag | null {
    const tags = this.getTags();
    return tags.find((t) => t.name === name) || null;
  }

  addTag(name: string): string {
    const doc = this.getDoc();
    const tagId = generateUUID();
    const now = Date.now();

    const newTag: Tag = {
      id: tagId,
      name,
      createdAt: now,
    };

    this.docHandle!.change((doc: AppDoc) => {
      doc.tags[tagId] = newTag;
    });

    return tagId;
  }

  getOrAddTagByName(name: string): string {
    const existing = this.getTagByName(name);
    if (existing) {
      return existing.id;
    }
    return this.addTag(name);
  }

  // View operations

  getViews(): View[] {
    const doc = this.getDoc();
    return Object.values(doc.views);
  }

  getViewById(id: string): View | null {
    const doc = this.getDoc();
    return doc.views[id] || null;
  }

  addView(view: Partial<View>): string {
    const doc = this.getDoc();
    const viewId = view.id || generateUUID();

    // Default predicate if not provided
    const defaultPredicate: PredicateNode = view.predicate || {
      type: "boolean",
      value: true,
    };

    const newView: View = {
      id: viewId,
      name: view.name || "",
      sortBy: view.sortBy || "entry",
      predicate: defaultPredicate,
      tagIds: view.tagIds || [],
      customSortOrder: view.customSortOrder || null,
      dueStart: view.dueStart ?? null,
      dueEnd: view.dueEnd ?? null,
      priorities: view.priorities || null,
    };

    this.docHandle!.change((doc: AppDoc) => {
      doc.views[viewId] = newView;
    });

    return viewId;
  }

  updateView(id: string, updates: Partial<View>): void {
    const doc = this.getDoc();
    if (!doc.views[id]) {
      throw new Error(`View ${id} not found`);
    }

    this.docHandle!.change((doc: AppDoc) => {
      const view = doc.views[id];
      if (view) {
        Object.assign(view, updates);
      }
    });
  }

  // Filtering & querying

  getTasksForView(viewId: string): Task[] {
    const view = this.getViewById(viewId);
    if (!view) {
      return [];
    }

    const doc = this.getDoc();
    const allTasks = Object.values(doc.tasks);

    // Create evaluation context
    const context: EvaluationContext = {
      tags: doc.tags,
    };

    // Filter tasks using predicate
    let filteredTasks = allTasks.filter((task) =>
      evaluatePredicate(view.predicate, task, context)
    );

    // Apply sorting
    filteredTasks = this.sortTasks(
      filteredTasks,
      view.sortBy,
      view.customSortOrder
    );

    return filteredTasks;
  }

  private sortTasks(
    tasks: Task[],
    sortBy: SortBy,
    customSortOrder: Record<string, number> | null
  ): Task[] {
    const sorted = [...tasks];

    switch (sortBy) {
      case "dueDate":
        return sorted.sort((a, b) => {
          if (!a.due && !b.due) return 0;
          if (!a.due) return 1;
          if (!b.due) return -1;
          return a.due - b.due;
        });

      case "name":
        return sorted.sort((a, b) => a.title.localeCompare(b.title));

      case "entry":
        return sorted.sort((a, b) => b.entry - a.entry); // Newest first

      case "custom":
        if (customSortOrder) {
          return sorted.sort((a, b) => {
            const orderA = customSortOrder[a.id] ?? Infinity;
            const orderB = customSortOrder[b.id] ?? Infinity;
            return orderA - orderB;
          });
        }
        return sorted;

      default:
        return sorted;
    }
  }

  // Reactivity

  subscribe(cb: () => void): () => void {
    this.subscribers.add(cb);
    return () => {
      this.subscribers.delete(cb);
    };
  }
}
