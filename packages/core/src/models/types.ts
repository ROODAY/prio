// Plain TypeScript types (no TypeORM decorators)

export type TaskStatus =
  | "pending"
  | "completed"
  | "deleted"
  | "waiting"
  | "recurring";

export type TaskPriority = "H" | "M" | "L" | null;

export type Task = {
  id: string; // UUID
  title: string;
  description: string;
  status: TaskStatus;
  priority: TaskPriority;
  due: number | null; // Unix timestamp
  entry: number; // Unix timestamp (creation)
  updatedAt: number; // Unix timestamp (last modification)
  tagIds: string[]; // References to Tag.id

  // Recurrence (Phase 1)
  recur?: string; // Recurrence pattern (e.g., "daily", "weekly", "monthly", "1st,15th")
  parentId?: string; // For recurring parent tasks (null for instances)
  instanceOf?: string; // Reference to parent recurring task ID

  // Future Taskwarrior features (abstractions designed to support these):
  // depends?: string[];          // Task dependencies (array of task IDs)
  // wait?: number;               // Wait until date (Unix timestamp)
  // scheduled?: number;          // Scheduled date (Unix timestamp)
  // UDA?: Record<string, any>;   // User-defined attributes (extensible metadata)
};

export type Tag = {
  id: string;
  name: string;
  createdAt: number; // Unix timestamp
};

export type SortBy = "dueDate" | "name" | "entry" | "custom";

// Predicate structure (stored directly in Automerge, not as JSON string)
export type PredicateNode =
  | { type: "tag"; tagId: string }
  | { type: "onlyTag"; tagId: string }
  | { type: "noTag" }
  | { type: "boolean"; value: boolean }
  | { type: "status"; status: TaskStatus }
  | { type: "priority"; priority: "H" | "M" | "L" }
  | { type: "dueBefore"; timestamp: number }
  | { type: "dueAfter"; timestamp: number }
  | { type: "recurring"; value: boolean }
  | { type: "not"; predicate: PredicateNode }
  | { type: "and"; predicates: PredicateNode[] }
  | { type: "or"; predicates: PredicateNode[] };

export type View = {
  id: string;
  name: string;
  sortBy: SortBy;
  predicate: PredicateNode; // Structured predicate tree (not JSON string!)
  tagIds: string[]; // Default tags for this view
  customSortOrder: Record<string, number> | null; // Task ID -> sort order
  dueStart: number | null; // Unix timestamp
  dueEnd: number | null; // Unix timestamp
  priorities: string | null; // Comma-separated priority filter
};

// Automerge document structure - THIS IS WHAT WE STORE
export type AppDoc = {
  tasks: Record<string, Task>; // Task.id -> Task (all tasks in the app)
  tags: Record<string, Tag>; // Tag.id -> Tag (all tags in the app)
  views: Record<string, View>; // View.id -> View (all custom views)
  metadata: {
    version: number; // Schema version for migrations
    lastSynced?: number; // Last sync timestamp (Phase 4+)
  };
  // Future additions (can be added later via schema evolution):
  // settings?: Settings;            // User preferences (theme, defaults, etc.) - Phase 2+)
  // templates?: Record<string, TaskTemplate>;  // Reusable task templates (Phase 3+)
  // statistics?: Statistics;         // Task completion stats (Phase 5+)
};
