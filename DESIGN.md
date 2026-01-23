# Project Goal: Local-First, E2EE, Multi-Device Todo App

## High-Level End Goal

Build a **local-first, offline-first todo app** with:

- **Google Tasks-like UI** (simple, clean, minimal friction)
- **Taskwarrior-like backend** (power user features: recurrence, dependencies, UDA, etc.)
- **User-owned data** with end-to-end encryption (E2EE)
- **Multi-device sync** using CRDT (Automerge)
- **Open-source core**
- **Optional cheap hosted sync service**
- **Zero-knowledge server** (cannot read user data)

The architecture must:

- Avoid syncing SQLite files directly
- Avoid server-side conflict resolution
- Be transport-agnostic (hosted server, self-hosted server, future transports)
- Scale to mobile, web, and desktop without rewrites

---

## Core Architectural Decisions (Do Not Deviate)

### 1. Data Model

- Use **CRDTs** (specifically **Automerge**) for all app state
- Treat SQLite / IndexedDB as **local persistence only** (cache of Automerge document)
- Sync **CRDT updates**, not database files
- Automerge document is the **single source of truth**

### 2. Sync Model

- Server is a **dumb relay / mailbox**
- Server:
  - Stores encrypted CRDT updates
  - Authenticates users/devices
  - Relays updates between devices
- Server does **not**:
  - Read data
  - Resolve conflicts
  - Understand schema

### 3. Encryption Model (E2EE)

- All encryption is **client-side**
- Server only sees **opaque encrypted blobs**
- Use:
  - Master Key (random, client-generated)
  - Password-derived KEK to encrypt Master Key
  - Document keys derived from Master Key
- Passwords are **never** used directly to encrypt data

### 4. Platform Strategy

- **Monorepo of native client apps** (Android, Web, Desktop)
- Each client app is platform-native (Kotlin/Compose for Android, React for Web, etc.)
- Shared business logic in `packages/core` (TypeScript reference implementation)
- UI must not directly mutate state
- All mutations go through a store API
- **Phase 1 target: Android only** (single device, no sync)

---

## Target Architecture (Post-Refactor)

### Monorepo Structure

The eventual monorepo structure will look like this:

```
prio-client/
├── apps/
│   ├── android/             # Native Android (Kotlin + Compose)
│   │   ├── app/
│   │   │   └── src/main/java/com/prio/
│   │   │       ├── ui/          # Compose UI
│   │   │       ├── data/         # Automerge integration
│   │   │       └── domain/       # Business logic (ported from core)
│   │   └── build.gradle
│   │
│   ├── web/                 # React web app (Phase 2+)
│   │   └── package.json     # Uses @automerge/automerge (WASM)
│   │
│   └── desktop/             # Electron/Tauri (Phase 5+)
│       └── package.json
│
├── packages/
│   └── core/                # Shared TypeScript business logic (reference)
│       ├── src/
│       │   ├── models/      # Task, Tag, View types (plain TS)
│       │   ├── store/       # TaskStore implementation
│       │   │   ├── TaskStore.ts
│       │   │   ├── TaskStoreImpl.ts
│       │   │   └── index.ts
│       │   ├── crdt/        # Automerge document management
│       │   │   ├── DocumentManager.ts
│       │   │   ├── schema.ts
│       │   │   └── index.ts
│       │   ├── storage/     # Storage adapters
│       │   │   ├── StorageAdapter.ts
│       │   │   ├── SQLiteAdapter.ts
│       │   │   ├── IndexedDBAdapter.ts
│       │   │   └── index.ts
│       │   ├── crypto/      # Encryption (Phase 2+)
│       │   │   ├── KeyManager.ts
│       │   │   ├── Encryption.ts
│       │   │   └── index.ts
│       │   ├── sync/        # Sync protocol (Phase 4+)
│       │   │   ├── SyncTransport.ts
│       │   │   ├── WebSocketTransport.ts
│       │   │   └── index.ts
│       │   └── index.ts     # Main export
│       ├── package.json
│       └── tsconfig.json
│
├── package.json             # Root workspace config
├── tsconfig.json            # Root TypeScript config
└── README.md
```

**Key Points:**

- `packages/core/` is **TypeScript reference implementation** - used as reference for porting to native code
- Each client app ports business logic to its native language (Kotlin for Android, TypeScript/JS for Web)
- Android uses `automerge-java` (native), Web uses `@automerge/automerge` (WASM)
- Storage is platform-specific (file-based for Android, IndexedDB for Web)
- All business logic lives in native code, UI is just presentation

**Phase 1 Approach:**

- Android app ports business logic from `packages/core` to Kotlin
- Core TypeScript code serves as reference implementation
- Each platform uses its native Automerge binding (automerge-java for Android, @automerge/automerge for Web)
- No shared runtime code - each app is fully native

**Benefits:**

- Core can be tested independently (unit tests, no React Native needed)
- Easy to add web/desktop later (just new app, same core)
- Clear separation of concerns
- Core can be published as npm package if desired

---

## Data Model (CRDT Document Structure)

**What We Store in Automerge:**

Everything is stored in a **single Automerge document** (AppDoc). This includes:

- ✅ **All Tasks** - Every task the user has created
- ✅ **All Tags** - All tags used for organizing tasks
- ✅ **All Views** - Custom views with predicates and sorting
- ✅ **Metadata** - Schema version, sync info (Phase 4+)

**Nothing is stored outside Automerge:**

- ❌ No separate SQLite tables for tasks/tags/views
- ❌ No external state management
- ❌ SQLite is only used as a StorageAdapter (persists the Automerge document blob)

The Automerge document is the **single source of truth**. SQLite is just a cache/persistence layer.

### Core Entities

```ts
// Plain TypeScript types (no TypeORM decorators)
type Task = {
  id: string; // UUID
  title: string;
  description: string;
  status: "pending" | "completed" | "deleted" | "waiting" | "recurring";
  priority: "H" | "M" | "L" | null;
  due: number | null; // Unix timestamp
  entry: number; // Unix timestamp (creation)
  updatedAt: number; // Unix timestamp (last modification)
  tagIds: string[]; // References to Tag.id

  // Recurrence (Phase 1)
  recur?: string; // Recurrence pattern (e.g., "daily", "weekly", "monthly", "1st,15th")
  parentId?: string; // For recurring parent tasks (null for instances)
  instanceOf?: string; // Reference to parent recurring task ID

  // Future Taskwarrior features (abstractions designed to support these):
  // depends?: string[]          // Task dependencies (array of task IDs)
  // wait?: number               // Wait until date (Unix timestamp)
  // scheduled?: number          // Scheduled date (Unix timestamp)
  // UDA?: Record<string, any>   // User-defined attributes (extensible metadata)
};

type Tag = {
  id: string;
  name: string;
  createdAt: number;
};

type View = {
  id: string;
  name: string;
  sortBy: "dueDate" | "name" | "entry" | "custom";
  predicate: PredicateNode; // Structured predicate tree (not JSON string!)
  tagIds: string[]; // Default tags for this view
  customSortOrder: Record<string, number> | null; // Task ID -> sort order
  dueStart: number | null;
  dueEnd: number | null;
  priorities: string | null; // Comma-separated priority filter
};

// Predicate structure (stored directly in Automerge, not as JSON string)
type PredicateNode =
  | { type: "tag"; tagId: string }
  | { type: "onlyTag"; tagId: string }
  | { type: "noTag" }
  | { type: "boolean"; value: boolean }
  | { type: "status"; status: Task["status"] }
  | { type: "priority"; priority: "H" | "M" | "L" }
  | { type: "dueBefore"; timestamp: number }
  | { type: "dueAfter"; timestamp: number }
  | { type: "recurring"; value: boolean }
  | { type: "not"; predicate: PredicateNode }
  | { type: "and"; predicates: PredicateNode[] }
  | { type: "or"; predicates: PredicateNode[] };

// Automerge document structure - THIS IS WHAT WE STORE
type AppDoc = {
  tasks: Record<string, Task>; // Task.id -> Task (all tasks in the app)
  tags: Record<string, Tag>; // Tag.id -> Tag (all tags in the app)
  views: Record<string, View>; // View.id -> View (all custom views)
  metadata: {
    version: number; // Schema version for migrations
    lastSynced?: number; // Last sync timestamp (Phase 4+)
  };
  // Future additions (can be added later via schema evolution):
  // settings?: Settings            // User preferences (theme, defaults, etc.) - Phase 2+)
  // templates?: Record<string, TaskTemplate>  // Reusable task templates (Phase 3+)
  // statistics?: Statistics        // Task completion stats (Phase 5+)
};

// Example of what the document looks like:
// {
//   tasks: {
//     "task-1": { id: "task-1", title: "Buy milk", status: "pending", ... },
//     "task-2": { id: "task-2", title: "Walk dog", status: "completed", ... },
//     ...
//   },
//   tags: {
//     "tag-1": { id: "tag-1", name: "Work", createdAt: 1234567890 },
//     "tag-2": { id: "tag-2", name: "Personal", createdAt: 1234567891 },
//     ...
//   },
//   views: {
//     "view-1": { id: "view-1", name: "My Day", predicate: {...}, ... },
//     ...
//   },
//   metadata: { version: 1 },
//   // Optional: settings, templates, statistics, etc.
// }
```

### Store Contract (UI Talks Only to This)

```ts
interface TaskStore {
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
```

**Design for Extensibility:**

- Task type uses optional fields for future features (dependencies, UDA, etc.)
- TaskStore interface can be extended with new methods without breaking existing code
- Recurrence implementation in Phase 1 will inform how to add dependencies/subtasks later
- All mutations go through TaskStore, so adding new features is just adding methods

**UI must never mutate tasks directly.** All mutations go through TaskStore.

### Predicate/View System - Improved Design

**Problem with Current Approach:**

- Storing predicates as JSON strings is:
  - ❌ Not type-safe (can have invalid JSON)
  - ❌ Not scalable (large predicate trees = large strings)
  - ❌ Hard to query/index
  - ❌ Requires parsing on every evaluation
  - ❌ Can't leverage Automerge's structured data features

**Better Solution: Store Predicates as Structured Data**

- ✅ Store predicate tree directly in Automerge document (as nested objects)
- ✅ Type-safe (TypeScript types ensure valid structure)
- ✅ Automerge handles nested objects efficiently
- ✅ No parsing needed (direct access to structure)
- ✅ Can be queried/indexed if needed
- ✅ Easier to extend (just add new predicate node types)

**New Predicate Model:**

```ts
// Predicate is a discriminated union type (stored directly in View)
type PredicateNode =
  | { type: "tag"; tagId: string }
  | { type: "onlyTag"; tagId: string }
  | { type: "noTag" }
  | { type: "boolean"; value: boolean }
  | { type: "status"; status: Task["status"] }
  | { type: "priority"; priority: "H" | "M" | "L" }
  | { type: "dueBefore"; timestamp: number }
  | { type: "dueAfter"; timestamp: number }
  | { type: "recurring"; value: boolean }
  | { type: "not"; predicate: PredicateNode }
  | { type: "and"; predicates: PredicateNode[] }
  | { type: "or"; predicates: PredicateNode[] };

// View stores predicate directly (not as JSON string)
type View = {
  // ...
  predicate: PredicateNode; // Structured tree, not string!
};
```

**Evaluation Function:**

```ts
function evaluatePredicate(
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
  }
}
```

**Benefits:**

- ✅ Type-safe: TypeScript ensures valid predicate structure
- ✅ No parsing overhead: Direct access to structured data
- ✅ Scalable: Automerge handles nested structures efficiently
- ✅ Extensible: Add new predicate types by extending the union
- ✅ Queryable: Can traverse predicate tree for analysis/debugging
- ✅ Immutable: Automerge ensures predicate changes are tracked

**Migration from Old System:**

- Old: `predicate: string` (JSON-serialized Predicate objects)
- New: `predicate: PredicateNode` (structured discriminated union)
- Migration strategy:
  1. Keep old predicate classes (`TagPredicate`, `AndPredicate`, etc.) for UI/builder
  2. Add conversion function: `predicateToNode(predicate: Predicate): PredicateNode`
  3. When saving View, convert predicate class to PredicateNode
  4. When loading View, use PredicateNode directly (no conversion needed)
  5. For old data: Parse JSON string, reconstruct predicate classes, convert to PredicateNode
- Benefits: UI can still use familiar predicate classes, but storage is structured

**Example Usage:**

```ts
// Creating a view with predicate
const view: View = {
  id: "view-1",
  name: "Work Tasks",
  predicate: {
    type: "and",
    predicates: [
      { type: "tag", tagId: "work-tag-id" },
      { type: "not", predicate: { type: "status", status: "completed" } },
    ],
  },
  // ...
};

// Evaluating
const filtered = tasks.filter((task) =>
  evaluatePredicate(view.predicate, task, context)
);
```

---

## Phase Plan

### Phase 1 — Local-Only, Single Device (No Auth, No Sync)

**Goal:** Stable local-first foundation with Google Tasks-like UI on Android

**Scope:**

- Single device (Android)
- No encryption
- No sync
- No authentication
- Migrate from TypeORM to Automerge
- Keep existing UI/UX (refine to be more Google Tasks-like)

**Migration Steps:**

1. **Setup Automerge Repo & Core Package Structure**
   - Install `@automerge/automerge-repo` and `@automerge/automerge` dependencies
   - Create `packages/core/` directory structure (or keep in root for now)
   - Define plain TypeScript types (Task, Tag, View, PredicateNode) without TypeORM decorators
   - Create initial Automerge document schema (AppDoc type)
   - Create custom SQLiteStorageAdapter for React Native (implements StorageAdapter interface)

2. **Initialize Automerge Repo**
   - Initialize Repo with SQLiteStorageAdapter (no NetworkAdapter in Phase 1)
   - Use fixed document URL: `"automerge://single-doc"` or similar
   - Get or create document: `repo.find()` or `repo.create()` for single AppDoc
   - Repo manages document persistence automatically

3. **Create TaskStore Implementation**
   - Implement `TaskStore` interface using Automerge Repo + DocHandle
   - Use `repo.create()` or `repo.find()` to get DocHandle for single document
   - Store maintains single DocHandle as source of truth
   - Implement reactive subscriptions using DocHandle's `"change"` event
   - Methods use `docHandle.change()` to mutate document (auto-saves via Repo)
   - DocHandle automatically persists changes via StorageAdapter

4. **Migrate UI Components**
   - Replace all `StorageLayer` usage with `TaskStore`
   - Update `TaskListScreen` to use `TaskStore.getTasksForView()`
   - Update `TaskEntryBar` to use `TaskStore.addTask()`
   - Update `TaskListItem` to use `TaskStore.updateTask()`
   - Remove direct SQLite/TypeORM access from UI

5. **Handle Views & Predicates**
   - Migrate View filtering to work with Automerge document
   - Keep Predicate system (works with plain Task objects)
   - Store Views in Automerge document
   - Custom sort order stored in View object

6. **Data Migration**
   - **Simple approach:** Nuke old data, start fresh
     - On first launch after update, detect old TypeORM database
     - Show user notification: "Migrating to new storage format..."
     - Delete old TypeORM database
     - Create fresh Automerge document
     - User starts with empty task list (acceptable for Phase 1)
   - **Alternative (if user wants to preserve data):**
     - Create one-time migration script (optional)
     - Read Tasks, Tags, Views from TypeORM
     - Convert to Automerge document format
     - Save to new storage
     - Delete old database
   - Remove TypeORM code after migration complete

7. **UI Polish (Google Tasks-like)**
   - Simplify task entry (quick add at bottom)
   - Clean list view (minimal UI, focus on tasks)
   - Smooth animations
   - Swipe gestures for complete/delete
   - Material Design 3 components

**Success Criteria:**

- ✅ App works fully offline
- ✅ All state lives in single Automerge document (AppDoc)
- ✅ UI is decoupled from storage (uses TaskStore only)
- ✅ No TypeORM dependencies in UI layer
- ✅ Google Tasks-like UI on Android
- ✅ All existing features work (views, predicates, sorting, tags)
- ✅ Recurrence patterns work (daily, weekly, monthly, custom)
- ✅ Recurring tasks generate instances automatically
- ✅ Data persists across app restarts (via Repo + StorageAdapter)
- ✅ Single document approach scales for typical use cases (< 10K tasks)

**Technical Notes:**

- Use **Automerge Repo + DocHandle** model (not raw Automerge documents)
- **Why Repo?** Repo handles all persistence and sync plumbing automatically
- **Repo** manages documents, StorageAdapter (persistence), NetworkAdapter (sync - Phase 4+)
- **DocHandle** provides "liveness": auto-saves changes, fires events, handles sync
- Single document approach: `repo.create()` or `repo.find()` for one DocHandle
- All mutations use `docHandle.change()` (immutable, auto-saved by Repo)
- DocHandle fires `"change"` events for reactive subscriptions (no manual save needed)
- **StorageAdapter**: Need to create custom SQLiteStorageAdapter for React Native
  - Must implement: `save(key, data)`, `load(key)`, `remove(key)`, `loadRange(cursor)`
  - Uses expo-sqlite for storage
  - Repo automatically calls StorageAdapter methods when document changes
- Recurrence: Store parent task with `recur` pattern, generate instances on-demand
- Recurring instances reference parent via `instanceOf` field
- When instance is completed, check if next instance should be generated

### Phase 2 — Add E2EE (Still Single Device)

**Goal:** Encrypt data at rest and prepare for multi-device

**Scope:**

- Still single device
- Add encryption layer
- Password-based key derivation
- No server yet

**Steps:**

1. **Key Management**
   - Generate random Master Key (32 bytes) on first launch
   - Store Master Key encrypted with password-derived KEK
   - Derive Document Key from Master Key using HKDF
   - Use secure storage (expo-secure-store) for encrypted Master Key

2. **Encryption Layer**
   - Encrypt Automerge document binary before saving to SQLite
   - Decrypt on load
   - Use XChaCha20-Poly1305 (via expo-crypto or libsodium)
   - Store encryption metadata (nonce, version) alongside encrypted blob

3. **Password Flow**
   - On first launch: prompt for password, generate Master Key
   - On subsequent launches: prompt for password, decrypt Master Key
   - Password never stored, only used to unlock KEK
   - Use Argon2id for password KDF (via expo-crypto)

4. **Migration**
   - Existing users: prompt for password on first launch after update
   - Generate Master Key, encrypt existing Automerge document
   - Future loads require password

**Success Criteria:**

- ✅ Local DB contains only encrypted blobs
- ✅ App functions identically from user perspective
- ✅ Password required to unlock app
- ✅ Master Key never stored in plaintext

---

### Phase 3 — Auth & Key Bootstrapping (No Sync Yet)

**Goal:** Prepare for multi-device login

**Scope:**

- Add account creation/login
- Server stores encrypted keys
- Still no sync (just key management)

**Steps:**

1. **Account Creation**
   - Email + password registration
   - Client generates Master Key
   - Password-derived KEK encrypts Master Key
   - Server stores:
     - Email
     - Password verifier (Argon2id hash)
     - Encrypted Master Key (encrypted with KEK)
   - Server cannot decrypt Master Key

2. **Login Flow**
   - User enters email + password
   - Server verifies password hash
   - Server returns encrypted Master Key
   - Client derives KEK from password, decrypts Master Key
   - Client derives Document Key, loads/decrypts local data

3. **Key Rotation** (future)
   - Allow password change
   - Re-encrypt Master Key with new KEK
   - Update server

**Success Criteria:**

- ✅ Server cannot decrypt any user data
- ✅ New device can unlock keys with password
- ✅ Account creation/login works
- ✅ Master Key synced to server (encrypted)

---

### Phase 4 — Multi-Device Sync (CRDT Updates)

**Goal:** True multi-device support with conflict-free sync

**Scope:**

- Multi-device sync
- WebSocket relay server
- Encrypted CRDT updates
- Offline-first sync

**Steps:**

1. **Sync Protocol**
   - Implement transport-agnostic sync interface
   - Client sends encrypted Automerge updates to server
   - Server stores updates in mailbox per device
   - Client polls/pushes for updates from other devices
   - Client merges remote updates into local Automerge document

2. **Update Format**
   - Each update is encrypted Automerge change
   - Include device ID, timestamp, sequence number
   - Server stores updates, relays to other devices
   - Client applies updates in order

3. **Conflict Resolution**
   - Automerge handles all conflicts automatically
   - No server-side conflict resolution needed
   - Last-write-wins for simple cases, CRDT merge for complex

4. **Sync Strategy**
   - Push updates immediately after local mutations
   - Poll for updates periodically (or WebSocket push)
   - Handle offline gracefully (queue updates, sync when online)

**Success Criteria:**

- ✅ Two devices converge state
- ✅ Offline edits merge correctly
- ✅ Server sees only encrypted data
- ✅ Sync works across Android, web, desktop (when implemented)

---

### Phase 5 — Hardening & UX

**Goal:** Production-ready foundation

**Scope:**

- Polish sync reliability
- Device management
- Backup/restore
- Performance optimization

**Steps:**

1. **Sync Improvements**
   - Background sync
   - Device identifiers and names
   - Device management UI (view/remove devices)
   - Sync status indicators
   - Conflict visualization (if needed)

2. **Backup & Restore**
   - Export encrypted Automerge document
   - Import/restore from backup
   - Manual backup triggers

3. **Performance**
   - Optimize Automerge document size (garbage collection)
   - Batch updates for better performance
   - Lazy loading for large task lists

4. **Testing**
   - Conflict stress testing
   - Multi-device sync testing
   - Offline/online transition testing
   - Large dataset performance testing

**Success Criteria:**

- ✅ Reliable sync across devices
- ✅ User can manage devices
- ✅ Backup/restore works
- ✅ App performs well with 1000+ tasks

---

## Server Responsibilities (Strictly Limited)

**Server may:**

- Authenticate users (email + password verification)
- Store encrypted blobs (Automerge updates)
- Relay messages between devices
- Enforce rate limits
- Provide device management endpoints

**Server may NOT:**

- Read or modify user data
- Resolve conflicts
- Perform data migrations
- Hold encryption keys (except encrypted Master Keys)
- Understand task schema or content

---

## Crypto Primitives (Fixed Choices)

- **Password KDF:** Argon2id (via expo-crypto or libsodium)
- **Symmetric encryption:** XChaCha20-Poly1305 (preferred) or AES-GCM
- **Key derivation:** HKDF (for deriving Document Key from Master Key)
- **Randomness:** Cryptographically secure RNG (expo-crypto)
- **Libraries:** expo-crypto (primary), libsodium (if needed for advanced features)

---

## Taskwarrior Features (Power User Features)

**Phase 1:**

- ✅ Tasks with title, description, due date, priority, tags
- ✅ Views with predicates and sorting
- ✅ Status (pending, completed, deleted, waiting, recurring)
- ✅ **Recurrence patterns** (`recur` field) - daily, weekly, monthly, custom patterns
- ✅ Recurring task instances (auto-generated from parent)

**Future Phases (Abstractions designed to support these):**

- Task dependencies (`depends` field) - Task A blocks Task B
- Subtasks (`parentId` field) - Hierarchical task organization
- Wait dates (`wait` field) - Hide task until date
- Scheduled dates (`scheduled` field) - When task should start
- User-defined attributes (UDA) - Extensible metadata per task

**Design Principle:**

- Keep Google Tasks-like simplicity in UI, but expose Taskwarrior power features for users who want them
- Recurrence in Phase 1 establishes patterns for adding dependencies/subtasks later
- Task type and TaskStore interface designed to be extended without breaking changes

---

## UI/UX Goals (Google Tasks-like)

**Visual Design:**

- Clean, minimal interface
- Material Design 3 components
- Smooth animations and transitions
- Focus on content (tasks), not chrome

**Interaction Patterns:**

- Quick add at bottom (like Google Tasks)
- Swipe to complete/delete
- Tap to view/edit details
- Drag to reorder (custom sort)
- Simple, low-friction task creation

**Views:**

- Default views: "My Tasks", "Completed", "Today"
- Custom views with filters (tags, dates, priorities)
- View-specific sorting

**Phase 1 Focus:**

- Android app with Google Tasks-like UI
- All core task management features
- Smooth, responsive interactions

---

## Non-Goals (Explicitly Out of Scope for Now)

- Task sharing between users (single-user app)
- Server-side search (client-side only)
- Analytics on task content
- Password recovery without keys (user must have password or backup)
- Google Docs–style Operational Transform (using CRDT instead)
- Real-time collaborative editing (single-user, multi-device sync)
- Task templates or task libraries
- Third-party integrations (Calendar, etc.)

---

## Guiding Principles

1. **Local-first always** - App works offline, sync is enhancement
2. **Offline is the default state** - Design for offline, add sync later
3. **Sync is a transport problem, not a data problem** - CRDT handles conflicts
4. **Encryption is not optional** - All user data encrypted at rest
5. **Server is replaceable** - Can swap sync backends without code changes
6. **UI must remain dumb** - All logic in core, UI just renders and calls store
7. **Progressive enhancement** - Start simple, add power features incrementally
8. **User owns their data** - Export/import, self-hosting support

---

## Migration Strategy (Current → Phase 1)

**Current Architecture:**

- TypeORM entities (Task, Tag, View) with decorators
- SQLiteStorageLayer wrapping TypeORM repositories
- UI components directly calling StorageLayer
- SQLite database with TypeORM schema

**Target Architecture (Phase 1):**

- Plain TypeScript types (Task, Tag, View)
- Automerge document as source of truth
- TaskStore interface (reactive, subscribable)
- SQLite stores single Automerge document blob
- UI components call TaskStore only

**Migration Approach:**

1. Add Automerge + TaskStore alongside existing code
2. Migrate one screen at a time (TaskListScreen first)
3. Run data migration script once
4. Remove TypeORM dependencies after migration complete
5. Keep StorageLayer interface temporarily for compatibility

---

## Definition of Success

**User can:**

- Use app fully offline
- Create, edit, complete, delete tasks
- Organize tasks with tags and views
- Trust that server cannot read their data (Phase 2+)
- Log into multiple devices and sync (Phase 4+)
- Export/backup their data

**Developer can:**

- Add platforms (web, desktop) without rewriting core
- Open source everything without security concerns
- Offer hosted sync service without data liability
- Extend with Taskwarrior features incrementally
- Replace sync backend without UI changes

---

## Phase 1 Detailed Checklist

### Setup & Infrastructure

- [ ] Install `@automerge/automerge-repo` and `@automerge/automerge` dependencies
- [ ] Create custom SQLiteStorageAdapter for React Native (implements StorageAdapter interface)
- [ ] Create core package structure (or keep in root for now)
- [ ] Define plain TypeScript types (Task, Tag, View, PredicateNode)
- [ ] Create Automerge document schema type (AppDoc) with tasks, tags, views, metadata

### TaskStore Implementation

- [ ] Initialize Automerge Repo with SQLiteStorageAdapter
- [ ] Create/find single document using `repo.create()` or `repo.find()`
- [ ] Get DocHandle for the document
- [ ] Implement TaskStore interface using DocHandle
- [ ] Implement reactive subscription system (listen to DocHandle `"change"` events)
- [ ] Add all TaskStore methods (getTasks, addTask, updateTask, etc.)
  - All mutations use `docHandle.change()` (auto-saved by Repo)
- [ ] Implement recurrence methods (createRecurringTask, generateRecurringInstances, completeRecurringInstance)
- [ ] Design abstractions to support future dependencies/subtasks
- [ ] Implement `getTasksForView()` with predicate evaluation
- [ ] Update predicates to work with tagIds (not tag objects)
- [ ] Ensure predicates can access Tags from Automerge document during evaluation

### Storage Adapter

- [ ] Create SQLiteStorageAdapter (implements StorageAdapter interface from @automerge/automerge-repo)
  - Or find existing React Native SQLite adapter
  - Must implement: `save(key, data)`, `load(key)`, `remove(key)`, `loadRange(cursor)`
  - Uses expo-sqlite for SQLite access
  - Store document data as blobs in SQLite
- [ ] Initialize Repo with SQLiteStorageAdapter (no NetworkAdapter in Phase 1)
- [ ] Test Repo persistence (Repo should auto-save via StorageAdapter when DocHandle changes)
- [ ] Test document loading on app startup (Repo.find() should load from StorageAdapter)
- [ ] Create migration from TypeORM to Automerge (if preserving data)

### UI Migration

- [ ] Update TaskListScreen to use TaskStore
- [ ] Update TaskEntryBar to use TaskStore
- [ ] Update TaskListItem to use TaskStore
- [ ] Update ViewTaskScreen to use TaskStore
- [ ] Update NewTaskScreen to use TaskStore (add recurrence UI)
- [ ] Remove all StorageLayer usage from UI
- [ ] Add UI for creating recurring tasks
- [ ] Add UI for viewing/managing recurring task instances

### Views & Predicates

- [x] ✅ **Refactor predicate storage**: Change from JSON string to structured PredicateNode type
- [x] ✅ Create PredicateNode type (discriminated union) - Already implemented in Kotlin
- [x] ✅ Create evaluatePredicate() function (recursive evaluation) - Already implemented
- [x] ✅ Migrate View filtering to Automerge - Views read/write implemented
- [x] ✅ Update predicates to work with `tagIds` instead of `tags` array - Already using tagIds
- [x] ✅ Predicate read/write in AutomergeConverter - Implemented
- [x] ✅ View CRUD operations - Implemented
- [x] ✅ View selector UI - Implemented
- [ ] 🚧 **Predicate Builder UI** (Phase 1: Simple filter builder)
  - [ ] Create FilterType sealed class for UI representation
  - [ ] Create FilterChip component (shows active filters)
  - [ ] Create AddFilterDialog (filter type selector)
  - [ ] Enhance EditViewDialog with filters section
  - [ ] Implement filter-to-predicate conversion (FilterType → PredicateNode)
  - [ ] Implement predicate-to-filters conversion (PredicateNode → List<FilterType>)
  - [ ] Handle mutual exclusivity (NoTags vs HasTag)
  - [ ] Support filter types: HasTag, NoTags, Status, Priority
- [ ] 🚧 Test predicate evaluation with complex filters (And, Or, Not combinations)
- [ ] 🚧 Test custom sort orders
- [ ] 🚧 Test view predicates with date ranges, priorities, tags, status
- [ ] 🚧 Verify predicate system is extensible (can add new predicate types later)
- [ ] 🚧 **Predicate Builder UI** (Phase 2: OR groups - future)
- [ ] 🚧 **Predicate Builder UI** (Phase 3: Full nesting/visual tree - future)

### Data Migration

- [ ] Detect old TypeORM database on first launch
- [ ] Delete old database (nuke approach) OR create optional migration script
- [ ] Create fresh Automerge document
- [ ] Remove TypeORM dependencies after migration

### UI Polish (Google Tasks-like)

- [ ] Simplify task entry UI
- [ ] Add swipe gestures for complete/delete
- [ ] Improve animations
- [ ] Material Design 3 components
- [ ] Clean up visual design

### Testing & Validation

- [ ] Test all existing features work
- [ ] Test offline functionality
- [ ] Test recurrence patterns (daily, weekly, monthly)
- [ ] Test recurring task instance generation
- [ ] Test predicate/view system with complex filters
- [ ] Test with medium datasets (500-1000 tasks)
- [ ] Performance testing:
  - [ ] Load time with 1000 tasks (< 2 seconds)
  - [ ] Edit latency (< 100ms)
  - [ ] Memory usage (< 100MB for 10K tasks)
  - [ ] Predicate evaluation performance
- [ ] Remove TypeORM dependencies

---

## Predicate Builder UI Design

### Design Principles
1. **Incremental Complexity**: Start simple (AND filters), add complexity (OR groups, nesting) later
2. **Visual Clarity**: Show active filters as removable chips
3. **Extensibility**: Easy to add new predicate types (due dates, recurring, UDAs, etc.)
4. **Progressive Disclosure**: Hide complexity until needed

### Phase 1: Simple Filter Builder (Current Implementation)

**UI Structure:**
```
Edit View Dialog
├── View Name (text field)
├── Filters Section
│   ├── Current Filters (as removable chips)
│   │   ├── "Tag: Work" [×]
│   │   ├── "No Tags" [×] (special styling)
│   │   └── "Status: Pending" [×]
│   └── [+ Add Filter] button
│       └── Opens Filter Type Selector
│           ├── "Has Tag" → Tag selector
│           ├── "No Tags" → Adds immediately
│           ├── "Status is" → Status selector
│           └── "Priority is" → Priority selector
└── Sort By (dropdown)
```

**Implementation:**
- All filters are ANDed together: `PredicateNode.And([filter1, filter2, ...])`
- FilterType sealed class for UI representation
- Conversion functions: `FilterType → PredicateNode` and `PredicateNode → List<FilterType>`
- Mutual exclusivity: "No Tags" removes all "Has Tag" filters (and vice versa)

**Supported Filter Types (Phase 1):**
- `HasTag(tagId)` → `PredicateNode.Tag(tagId)`
- `NoTags` → `PredicateNode.NoTag`
- `Status(status)` → `PredicateNode.Status(status)`
- `Priority(priority)` → `PredicateNode.Priority(priority)`

**Example Views:**
- "All Tasks": No filters → `PredicateNode.BooleanValue(true)`
- "Work": Filter "Tag: Work" → `PredicateNode.And([Tag("work")])`
- "Inbox": Filter "No Tags" → `PredicateNode.And([NoTag])`
- "Work Pending": Filters "Tag: Work" + "Status: Pending" → `PredicateNode.And([Tag("work"), Status(PENDING)])`

### Phase 2: OR Groups (Future)
- Add "OR Group" button to create alternative filter sets
- Visual grouping: Filter Group 1 (AND) OR Filter Group 2 (AND)
- Generates: `PredicateNode.Or([And([...]), And([...])])`

### Phase 3: Full Nesting (Future)
- Visual tree editor with drag-and-drop
- Support arbitrary parentheses: `(A AND B) OR (C AND D)`
- For power users only

### Extensibility Pattern
New predicate types can be added by:
1. Adding to `FilterType` sealed class
2. Adding conversion in `FilterType.toPredicateNode()`
3. Adding UI option in `AddFilterDialog`
4. No changes needed to predicate evaluation (already supports all types)

---

## Notes & Considerations

### Automerge Scaling Strategy

**The Challenge:**

- Automerge stores **full edit history** (all changes ever made)
- Performance degrades with many operations (100K+ edits can be slow)
- Each task edit = 1 operation, but over years a user could have:
  - 10,000+ tasks
  - 50,000+ edits (create, update, complete, etc.)
  - Large document size and slow load times

**Best Practice: Start Simple, Optimize When Needed**

According to Automerge best practices:

- ✅ **Single document is recommended** for most use cases
- ✅ Automerge 3.0+ has dramatically improved memory efficiency (e.g., "Moby Dick" now ~1.3 MB vs ~700 MB before)
- ✅ Hundreds of documents are fine, but over-granular splitting adds overhead
- ✅ Use compressed snapshots for initial loads (much faster than replaying history)
- ⚠️ Consider splitting only when history exceeds ~100K operations or document > tens of MB

**Scaling Approaches (in order of preference):**

1. **Single Document + Optimizations (Phase 1-4) - RECOMMENDED**
   - ✅ Simple to implement and maintain
   - ✅ Works well for < 100K operations (typical user: 10K-50K operations)
   - ✅ Automerge 3.0+ (Rust/WASM) is much faster than older versions
   - ✅ Use compressed snapshots for initial loads
   - ✅ Batch operations when possible (group multiple updates)
   - ✅ Lazy evaluation: Only evaluate predicates/views when needed
   - **This should handle 99% of users** (even power users with 10K+ tasks)

2. **History Compaction (Future - Phase 5+)**
   - Periodically create "snapshot" documents:
     - Save current state as compressed snapshot
     - Start new document with snapshot as base
     - Archive old document (read-only, for history)
   - Use Automerge's "shallow clone" to create new doc without full history
   - **Benefits:**
     - Keeps single document simplicity
     - Reduces history size over time
     - Can still access old history if needed
   - **When to use:** When document history > 100K operations

3. **Document Splitting (Last Resort - Phase 5+)**
   - Only if single document + compaction isn't enough
   - Split strategies:
     - By time periods (e.g., one document per year)
     - By task status (active vs archived)
     - By project/tag (one document per major tag/project)
   - **Benefits:**
     - Smaller documents = faster loads
     - Can archive old documents (read-only)
   - **Challenges:**
     - Cross-document queries (need to query multiple docs)
     - More complex sync (sync multiple documents)
     - View predicates may need to query multiple documents
     - Schema versioning across multiple docs
   - **When to use:** Only if user has 50K+ tasks or 200K+ operations

4. **Optimization Strategies (All Phases)**
   - **Batch operations**: Group multiple task updates into single Automerge change
   - **Compressed snapshots**: Use Automerge's save format for initial loads
   - **Lazy loading**: Don't load full document on startup if possible
   - **Indexing**: Maintain separate indexes for common queries (by tag, by date, etc.)
   - **Pagination**: For UI, only render visible tasks, load more on scroll
   - **Predicate optimization**: Cache predicate evaluation results when possible

**Phase 1 Decision:**

- Start with **single document** approach
- Use Automerge 3.0+ (latest version with Rust/WASM + memory improvements)
- Use compressed snapshots for persistence
- Design TaskStore interface to be **document-agnostic** (can swap strategies later)
- Monitor performance with realistic datasets (1000+ tasks)
- **Don't over-engineer**: Single document will likely handle all users

**Performance Targets:**

- Load time: < 2 seconds for 10,000 tasks (using compressed snapshot)
- Edit latency: < 100ms for single task update
- Memory usage: < 50MB for 10,000 tasks (Automerge 3.0+)
- If targets not met, implement history compaction first, then splitting if needed

**Taskwarrior Comparison:**

- Taskwarrior uses plain JSON files (no CRDT history)
- Much simpler, but no conflict resolution
- Our approach: CRDT gives us sync + conflict resolution
- With Automerge 3.0+, the history overhead is minimal
- Trade-off is worth it for multi-device sync (Phase 4+)

**Key Insight:**

- Most users will have < 5,000 tasks and < 20,000 operations
- Single document + optimizations will handle this easily
- Document splitting adds significant complexity
- Only split if empirical testing shows it's necessary (unlikely for todo app)

**TypeORM Removal:**

- Delete old TypeORM database on first launch (nuke approach)
- Remove TypeORM dependency after migration complete
- No need to preserve old data (user is only user, acceptable for Phase 1)

**Recurrence Implementation:**

- Use Taskwarrior-style recurrence patterns (e.g., "daily", "weekly", "1st,15th")
- Store parent task with `recur` field, status = "recurring"
- Generate instances on-demand (when viewing tasks, when instance completed)
- Instances have `instanceOf` field pointing to parent
- When instance completed, check if next instance should be generated
- Consider using a recurrence library (e.g., `rrule` or similar) for parsing patterns

**Predicate System:**

- **Improved design**: Predicates stored as structured PredicateNode (not JSON strings)
- PredicateNode is a discriminated union type, stored directly in Automerge document
- TaskStore's `getTasksForView()` evaluates predicate tree recursively
- Predicate evaluation is pure (no side effects), works with plain Task objects
- System is extensible - add new predicate types by extending the union
- Type-safe: TypeScript ensures valid predicate structure
- No parsing overhead: Direct access to structured data

**Automerge Repo + DocHandle Model:**

We're using the **Repo + DocHandle** pattern from `@automerge/automerge-repo` rather than raw Automerge documents. This provides:

**Benefits:**

- ✅ **Automatic persistence**: Repo saves changes via StorageAdapter (no manual save calls)
- ✅ **Reactive updates**: DocHandle fires `"change"` events when document updates
- ✅ **Future sync ready**: Adding NetworkAdapter in Phase 4 enables sync automatically
- ✅ **Simpler code**: No need to manually manage document loading/saving
- ✅ **Better architecture**: Separation of concerns (Repo = infrastructure, DocHandle = document access)

**How it works:**

```ts
// 1. Initialize Repo with StorageAdapter
import { Repo } from "@automerge/automerge-repo";
import { SQLiteStorageAdapter } from "./storage/SQLiteStorageAdapter";

const repo = new Repo({
  storage: new SQLiteStorageAdapter(), // Handles persistence
  // network: [] // No network adapter in Phase 1
});

// 2. Get or create document
const DOCUMENT_URL = "automerge://single-doc"; // Fixed URL for single document
let docHandle = await repo.find(DOCUMENT_URL);
if (!docHandle) {
  docHandle = repo.create<AppDoc>({
    tasks: {},
    tags: {},
    views: {},
    metadata: { version: 1 },
  });
}

// 3. Subscribe to changes
docHandle.on("change", ({ doc }) => {
  // React to document changes (update UI, etc.)
  updateUI(doc);
});

// 4. Make changes (auto-saved by Repo)
docHandle.change((doc) => {
  doc.tasks[taskId] = newTask; // Mutation is automatically saved!
});
```

**Single Document Strategy:**

- Use fixed document URL: `"automerge://single-doc"` or similar
- `repo.find()` loads from StorageAdapter on startup
- `repo.create()` creates new document if not found
- **All app data lives in one document** (tasks, tags, views) - this is the AppDoc type
- Document structure: `{ tasks: {...}, tags: {...}, views: {...}, metadata: {...} }`

**StorageAdapter Requirements:**

- Must implement `StorageAdapter` interface from `@automerge/automerge-repo`
- Methods: `save(key, data)`, `load(key)`, `remove(key)`, `loadRange(cursor)`
- Uses expo-sqlite to store document data as blobs
- Repo automatically calls these methods when document changes

**Scaling Considerations:**

- **Best practice**: Start with single Automerge document (works for most users)
- Use Automerge 3.0+ for best performance (Rust/WASM + memory improvements)
- Use compressed snapshots for initial loads (much faster)
- Design TaskStore to be document-agnostic (can swap strategies later)
- Monitor performance, but single doc should handle 99% of users
- If needed: History compaction first, document splitting only as last resort
- Batch operations when possible (group multiple task updates)
- Use Automerge's binary format for storage (not JSON)

**UI Framework:**

- Keep React Native + Expo
- Use @rneui/themed for components (already in use)
- Consider React Native Reanimated for smooth animations (already installed)

**Android Focus:**

- Phase 1 targets Android only
- iOS support comes later (same codebase, just test on iOS)
- Web/desktop come in later phases

---

---

## Summary of Key Decisions

**Architecture:**

- ✅ Single Automerge document (AppDoc) containing tasks, tags, views, metadata
- ✅ Automerge Repo + DocHandle model (not raw Automerge documents)
- ✅ Custom SQLiteStorageAdapter for React Native persistence
- ✅ TaskStore interface as single API for UI (reactive, subscribable)
- ✅ Structured PredicateNode (not JSON strings) for view predicates

**Data Model:**

- ✅ Plain TypeScript types (no TypeORM decorators)
- ✅ Tasks, Tags, Views stored as Records (keyed by ID)
- ✅ Recurrence in Phase 1 (recur, parentId, instanceOf fields)
- ✅ Minimal schema for Phase 1 (can evolve later)

**Scaling:**

- ✅ Single document approach (works for < 100K operations)
- ✅ Use Automerge 3.0+ for performance
- ✅ Compressed snapshots for initial loads
- ✅ History compaction if needed (Phase 5+)

**Migration:**

- ✅ Nuke old TypeORM data (start fresh)
- ✅ Incremental UI migration (one screen at a time)
- ✅ Remove TypeORM after migration complete

---

## Implementation Notes

### Android App Architecture

**Current Implementation (Phase 1):**
- Native Android app using Kotlin + Jetpack Compose
- Uses `automerge-java` (official Java/Kotlin wrapper) instead of React Native
- File-based persistence: `context.filesDir/prio_doc.automerge`
- Monorepo structure: `apps/android/` for Android, `packages/core/` for TypeScript reference

**File Organization:**
```
apps/android/app/src/main/java/com/prio/
├── ui/                    # Compose UI screens and components
│   ├── TaskListScreen.kt  # Main task list screen
│   ├── FilterBuilder.kt  # Predicate builder UI
│   └── DeveloperOptionsScreen.kt # Dev tools (test data, export/import)
├── data/                  # Automerge integration layer
│   ├── DocumentManager.kt # File-based document persistence
│   ├── AutomergeConverter.kt # Read/write Automerge documents
│   ├── TestDataGenerator.kt # Bulk test data generation
│   ├── DataExportImport.kt # Export/import (binary & JSON)
│   ├── GoogleTasksImporter.kt # Google Tasks JSON import
│   └── PreferencesManager.kt # SharedPreferences helper
└── domain/                # Business logic (ported from packages/core)
    ├── models/           # Data models (Task, Tag, View, PredicateNode)
    └── store/            # TaskStore implementation
```

**Performance Optimizations:**
- Batch insert operations optimized from O(n²) to O(n):
  - Calculate list length once, then batch append sequentially
  - Critical for import performance (1000 tasks: ~500K ops → ~1K ops)
- Document conversion caching in TaskStoreImpl
- Pre-computed tag lookups using `remember(tags)` for O(1) access
- Memoized filtered tasks to avoid repeated filtering
- LazyColumn for UI virtualization

**Import/Export:**
- Binary format (`.automerge`) - Fast, preserves full history
- JSON format (`.json`) - Portable, human-readable, fixable
- Google Tasks import: Maps lists to Views with tag filters, handles starred tasks
- File picker integration using Android Storage Access Framework (SAF)

**Developer Tools:**
- Test data generator with configurable parameters
- Data wipe functionality
- Export/Import with format selection
- All accessible via Developer Options screen

### Google Tasks Import Details

**Field Mapping:**
- List `title` → Tag name + View name
- Task `title` → Task title
- Task `notes` → Task description
- Task `status` → Task status (`needsAction` → `PENDING`, `completed` → `COMPLETED`)
- Task `created` → Task entry (ISO 8601 → Unix timestamp)
- Task `updated` → Task updatedAt (ISO 8601 → Unix timestamp)
- Task `scheduled_time[0].start` → Task due (ISO 8601 → Unix timestamp)
- Task `starred` → "starred" tag

**Processing:**
- Each Google Tasks list becomes a View with tag filter
- All tasks in a list get the list name as a tag
- Starred tasks get additional "starred" tag
- Import mode: Add to existing data or Replace all data

**Note:** Google Tasks export does not include recurrence information - all imported tasks have `recur = null`.

## Quick Reference

**Phase 1 Scope:**

- Single device (Android native)
- Single Automerge document (AppDoc)
- No encryption, no sync, no auth
- Recurrence patterns included
- Google Tasks-like UI
- Import/Export functionality

**Key Technologies (Android):**

- `org.automerge:automerge:0.0.8` - Automerge Java library
- Kotlin 1.9.25 + Jetpack Compose
- Compose BOM 2024.12.01
- File-based persistence (can upgrade to Room/SQLite later)

**Data Model:**

- `AppDoc`: `{ tasks: Record<string, Task>, tags: Record<string, Tag>, views: Record<string, View>, metadata: {...} }`
- Tasks, Tags, Views stored as Records keyed by ID
- Predicates stored as structured PredicateNode (not JSON strings)

**Architecture:**

- Native Android app (not React Native)
- DocumentManager handles file persistence
- AutomergeConverter handles read/write operations
- TaskStore interface as single API for UI
- Reactive subscriptions via TaskStore.subscribe()

---

This is the **authoritative project plan**. All decisions should align with these principles and phases.
