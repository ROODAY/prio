# Prio Project Status

**Last Updated:** 2026-01-22  
**Phase:** Phase 1 - Android Native App (Core Features Complete, Import/Export, Performance Optimizations)

## Current State

### ✅ Completed

1. **Monorepo Structure**
   - Converted from React Native to monorepo structure
   - `apps/android/` - Native Android app (Kotlin + Compose)
   - `packages/core/` - Shared TypeScript business logic (reference)
   - Documentation updated (README.md, cursor-plan.md)

2. **Android Build Configuration**
   - Latest versions configured:
     - Automerge Java 0.0.8
     - Kotlin 1.9.25 + Compose Compiler 1.5.15
     - Compose BOM 2024.12.01
     - Latest AndroidX libraries
   - Build configuration complete ✅

3. **Business Logic Ported to Kotlin**
   - Models: `Task`, `Tag`, `View`, `PredicateNode`, `AppDoc` (in `apps/android/app/src/main/java/com/prio/domain/models/`)
   - Predicate evaluator: `PredicateEvaluator.kt` (sealed class pattern matching)
   - TaskStore interface: `TaskStore.kt` ✅
   - TaskStoreImpl: `TaskStoreImpl.kt` ✅ (CRUD operations implemented, uses AutomergeConverter)

4. **Automerge Integration - Writing and Reading Complete** ✅
   - `DocumentManager.kt` ✅ - File-based persistence (saves/loads Automerge document binary)
   - `AutomergeConverter.kt` ✅ - Writing and reading fully implemented
     - ✅ Document initialization works (creates empty structure)
     - ✅ `saveTask()` implemented - writes task fields to Automerge document
     - ✅ `updateTaskObject()` implemented - sets scalar values (String, Date) using `Transaction.set()`
     - ✅ `documentToAppDoc()` implemented - reads tasks from Automerge document using proper `instanceof` checks
     - ✅ `readTask()` helper function implemented - extracts Task objects from Automerge document
     - ✅ Helper functions using proper `is` checks: `AmValue.Str`, `AmValue.Int`, `AmValue.Map`, `AmValue.List`
     - ✅ Fixed list insertion: Changed from `tx.set()` to `tx.insert()` for adding to lists
     - ✅ Fixed timestamp handling: Convert Long to Date when writing, Date to Long when reading
     - ✅ `deleteTask()` implemented - hard-deletes tasks from Automerge document
     - ✅ `reorderView()` fixed - corrected index calculation and clamping logic
     - ✅ `reorderViews()` implemented - bulk reorder by clearing and re-inserting view IDs atomically

5. **Basic UI Implementation** ✅
   - `TaskListScreen.kt` ✅ - Compose screen with task list and add task functionality
   - `MainActivity.kt` ✅ - Wired up to show TaskListScreen
   - Task display, add task, toggle complete functionality implemented
   - ✅ Fixed safe area padding (systemBarsPadding) - input field no longer covered by navigation buttons
   - ✅ Fixed deprecation warnings (statusBarColor)
   - ✅ App successfully running on device (Pixel 7)
   - ✅ Basic CRUD operations tested and working
   - ✅ Task editing UI implemented (TaskEditDialog - tap task to edit)
   - ✅ Task deletion UI implemented (delete button on each task item)
   - ✅ Improved task item styling (completed tasks dimmed, better visual design)

6. **Tags CRUD Implementation** ✅
   - ✅ `readTagsMap()` implemented - reads tags from Automerge document
   - ✅ `readTag()` implemented - reads individual tag objects
   - ✅ `saveTag()` implemented - writes tags to Automerge document
   - ✅ `updateTagObject()` implemented - sets tag fields (id, name, createdAt)
   - ✅ `getOrCreateTagsObject()` implemented - manages tags map in document
   - ✅ `getOrCreateTagIdsList()` implemented - manages tagIds list
   - ✅ `addTagIdToList()` implemented - adds tag IDs to list
   - ✅ `addTag()` in TaskStoreImpl implemented - creates and saves tags
   - ✅ TagIds list handling complete (read/write for tasks)

7. **Tag UI Implementation** ✅
   - ✅ Tag chips displayed on task items (small, Material Design 3 style)
   - ✅ Tag selector in task edit dialog (FilterChips for selection)
   - ✅ Tag creation UI (create tags on-the-fly in edit dialog)
   - ✅ Tags properly loaded and displayed from Automerge document
   - ✅ Tag assignment/unassignment working

8. **Google Tasks-like UI Styling** ✅
   - ✅ Material Design 3 components throughout
   - ✅ Clean, minimal design matching Google Tasks aesthetic
   - ✅ Proper elevation and shadows (header, bottom input)
   - ✅ Rounded corners (24dp dialogs, 12dp inputs)
   - ✅ Improved typography and spacing
   - ✅ Task items with dividers (no heavy cards)
   - ✅ Strikethrough text for completed tasks
   - ✅ Subtle delete button styling
   - ✅ Simplified task entry at bottom
   - ✅ Proper color scheme usage (Material 3)
   - ✅ Stable APIs only (removed experimental FlowRow, using Row)

9. **Views & Predicates Backend** ✅
   - ✅ `readViewsMap()` implemented - reads views from Automerge document
   - ✅ `readView()` implemented - reads individual view objects with all fields
   - ✅ `readPredicateNode()` implemented - recursively reads PredicateNode structures
   - ✅ `readPredicateNodeList()` implemented - reads lists of predicates
   - ✅ `saveView()` implemented - saves views to Automerge document
   - ✅ `updateViewObject()` implemented - updates view fields
   - ✅ `writePredicateNode()` implemented - recursively writes PredicateNode structures
   - ✅ `writePredicateNodeList()` implemented - writes lists of predicates (fixed to use `tx.insert()`)
   - ✅ View CRUD operations in TaskStoreImpl (`addView()`, `updateView()`, `getViews()`, `reorderView()`)
   - ✅ `getTasksForView()` implemented with predicate evaluation
   - ✅ View selector UI implemented (create, edit, switch views)
   - ✅ **Predicate Builder UI** (Phase 1: Simple filter builder - COMPLETE)
     - ✅ FilterType sealed class for UI representation
     - ✅ FilterChip component (shows active filters as removable chips)
     - ✅ AddFilterDialog (filter type selector: HasTag, NoTags, Status, Priority)
     - ✅ Enhanced EditViewDialog with filters section
     - ✅ Filter-to-predicate conversion (FilterType → PredicateNode)
     - ✅ Predicate-to-filters conversion (PredicateNode → List<FilterType>)
     - ✅ Mutual exclusivity handling (NoTags vs HasTag filters)
     - ✅ Scrolling support for dialogs (LazyColumn with heightIn)
     - ✅ View reordering functionality (bulk reorder via `reorderViews()`)

10. **Recurrence Patterns Implementation** ✅
    - ✅ Recurrence data model: `Task.recur`, `Task.parentId`, `Task.instanceOf` fields
    - ✅ Recurrence logic in TaskStoreImpl:
      - ✅ `createRecurringTask()` - Creates parent recurring task
      - ✅ `findCurrentInstance()` - Finds the current active instance
      - ✅ `getRecurrenceBoundary()` - Gets start/end of current recurrence period
      - ✅ `calculateNextOccurrence()` - Calculates next occurrence date
      - ✅ `replaceInstanceIfNeeded()` - Replaces instance at midnight boundary
      - ✅ `ensureCurrentInstance()` - Ensures current instance exists
      - ✅ `checkAndReplaceAllRecurringInstances()` - Checks all recurring tasks
      - ✅ `completeRecurringInstance()` - Handles completion (replaces at midnight)
      - ✅ `deleteRecurringInstance()` - Handles deletion (single instance or all future)
    - ✅ Parent tasks filtered from task lists (only instances shown)
    - ✅ Recurrence UI:
      - ✅ Recurrence pattern selector in CreateTaskDialog
      - ✅ DeleteRecurringTaskDialog for recurring instances (delete this vs. delete all)
      - ✅ Task completion uses `completeRecurringInstance` for recurring tasks

11. **Google Tasks UI Redesign** ✅
    - ✅ Header redesign: "Prio" centered, settings button on right
    - ✅ Horizontal scrollable tab bar for views (replaces dropdown)
    - ✅ "New List" button at end of tab bar
    - ✅ Long-press on view tabs opens menu (Edit, Reorder Lists)
    - ✅ Floating Action Button (FAB) for adding tasks (replaces bottom text input)
    - ✅ Task list padding adjusted for FAB
    - ✅ ReorderViewsDialog with drag-to-reorder functionality
    - ⚠️ Drag-to-reorder partially working (can drag but limited to one position at a time - needs refinement)

12. **Developer Tools & Data Management** ✅
    - ✅ `TestDataGenerator.kt` - Generate bulk test data with configurable parameters
      - ✅ Batch transaction support for efficient bulk operations
      - ✅ Realistic data generation (titles, descriptions, dates, priorities, tags, views)
      - ✅ Configurable ratios (tag distribution, completed ratio, due dates, priorities, recurring)
      - ✅ Replaces existing data (dev-only feature)
    - ✅ `DataExportImport.kt` - Export/Import system with both binary and JSON support
      - ✅ Binary export/import (`.automerge`) - Fast, preserves full history, smaller file size
      - ✅ JSON export/import (`.json`) - Portable, human-readable, fixable
      - ✅ Format selection dialogs (user chooses format before file picker)
      - ✅ File picker integration using Android Storage Access Framework (SAF)
      - ✅ URI-based export/import functions for file picker workflow
      - ✅ Validation for both formats before import
    - ✅ `DocumentManager.wipeAllData()` - Clear all data and create fresh document
    - ✅ `DeveloperOptionsScreen.kt` - Developer menu with all tools
      - ✅ Test data generation dialog with configurable parameters
      - ✅ Wipe data confirmation dialog
      - ✅ Export/Import with format selection and file pickers
      - ✅ Android back button handling (BackHandler)
      - ✅ Visual back button in header
    - ✅ Batch insert methods in `AutomergeConverter`:
      - ✅ `batchInsertTasks()` - Efficient bulk task insertion
      - ✅ `batchInsertTags()` - Efficient bulk tag insertion
      - ✅ `batchInsertViews()` - Efficient bulk view insertion

13. **Performance Optimizations** ✅
    - ✅ Pre-computed tag lookups - `tagsMap` using `remember(tags)` for O(1) lookups
    - ✅ Memoized filtered tasks - Moved filtering outside `LazyColumn.items()` using `remember`
    - ✅ Optimized TaskItem tag resolution - Changed from `tags.filter()` to `task.tagIds.mapNotNull { tagsMap[it] }`
    - ✅ Document conversion caching in `TaskStoreImpl` - Caches `AppDoc` conversion to avoid repeated expensive operations
    - ✅ Cache invalidation on mutations and external changes (wipe/import)
    - ✅ Using `LazyColumn` for virtualization (only renders visible items)
    - ✅ **Critical Performance Fix**: Optimized batch insert operations from O(n²) to O(n)
      - Fixed `addTaskIdToList`, `addTagIdToList`, `addViewIdToList` to calculate list length once
      - Batch append all new IDs sequentially instead of scanning list for each item
      - Dramatically improves import performance (1000 tasks: ~500K ops → ~1K ops)

14. **Google Tasks Import** ✅
    - ✅ `GoogleTasksImporter.kt` - Complete import implementation
    - ✅ Maps Google Tasks lists to Views with tag filters
    - ✅ Maps tasks with proper field conversion (ISO 8601 timestamps, status, etc.)
    - ✅ Handles starred tasks (creates "starred" tag)
    - ✅ Import mode selection (Add vs Replace)
    - ✅ Progress indicator during import (spinner with blocking prevention)
    - ✅ Background processing (coroutine with Dispatchers.IO)
    - ✅ File picker integration using Android Storage Access Framework

15. **UI Improvements** ✅
    - ✅ Last selected view persistence - App remembers and restores last viewed list on startup
    - ✅ `PreferencesManager.kt` - SharedPreferences helper for app preferences
    - ✅ Reorganized Developer Options UI:
      - Backup section (Export Backup, Restore Backup)
      - Import section (Import from Google Tasks)
      - Danger Zone section (Wipe All Data)
    - ✅ Material Icons Extended dependency added (for AutoMirrored icons)

### ✅ Reading API Implemented (Proper Implementation)

**Automerge Java Reading API:** The `AmValue` type extraction implemented using proper `instanceof` checks:
- ✅ **Writing works**: `Transaction.set(ObjectId, String, String/Date)` supports scalar values directly
- ✅ **Reading implemented**: Proper type-safe approach using `is` checks (Kotlin pattern matching)
  - `doc.get()` returns `Optional<AmValue>`
  - Helper functions using correct nested classes:
    - `getObjectIdFromValue()` - Uses `is AmValue.Map`, `is AmValue.List`, `is AmValue.Text` with `getId()`
    - `getStringFromValue()` - Uses `is AmValue.Str` with `getValue()`
    - `getLongFromValue()` - Uses `is AmValue.Int` with `getValue()`, `is AmValue.Timestamp` with `getValue().time`
  - `documentToAppDoc()` - Reads all tasks from Automerge document
  - `readTask()` - Reads individual task objects from document
  - `readStringList()` - Reads string lists from document

**Implementation Approach:**
- Uses proper `instanceof` checks (`is` in Kotlin) as recommended by Automerge Java documentation
- Type-safe: Compile-time checks ensure correct usage
- Performant: No reflection overhead
- Maintainable: Uses intended API design pattern

**Key Fixes:**
- ✅ Changed from reflection to proper `is` checks after reviewing Javadoc
- ✅ Fixed list insertion: Changed `tx.set()` to `tx.insert()` for adding items to lists
- ✅ Fixed timestamp handling: Convert Long ↔ Date (Automerge uses Date, our model uses Long)

### 📋 Completed Milestones

1. ✅ **Automerge Integration** - Complete read/write implementation
2. ✅ **Basic CRUD Operations** - Tasks, tags, views fully functional
3. ✅ **UI Implementation** - Complete task list UI with editing, deletion, tags
4. ✅ **Views & Predicates** - Backend + UI complete, predicate builder Phase 1 done
5. ✅ **View Management** - Create, edit, reorder views with filters
6. ✅ **Recurrence Patterns** - Full implementation with Google Tasks-like behavior
7. ✅ **Google Tasks UI Redesign** - Header, tab bar, FAB, drag-to-reorder (needs refinement)

## Project Structure

```
prio-client/
├── apps/
│   └── android/                    # Native Android app (Kotlin + Compose)
│       └── app/src/main/java/com/prio/
│           ├── ui/                  # Compose UI (TaskListScreen, FilterBuilder, theme)
│           ├── data/                # Automerge integration (DocumentManager, AutomergeConverter)
│           └── domain/              # Business logic (models, store, predicates)
│
├── packages/
│   └── core/                        # TypeScript reference implementation
│       └── src/
│           ├── models/              # Type definitions
│           ├── store/               # TaskStore implementation
│           └── crdt/                # DocumentManager
│
└── [Documentation & Configs]
```

## Key Files

### Android App
- **Models:** `apps/android/app/src/main/java/com/prio/domain/models/`
  - `Task.kt`, `Tag.kt`, `View.kt`, `PredicateNode.kt`, `AppDoc.kt`
- **Store:** `apps/android/app/src/main/java/com/prio/domain/store/`
  - `TaskStore.kt` (interface) ✅
  - `TaskStoreImpl.kt` ✅ (CRUD operations implemented)
  - `PredicateEvaluator.kt` ✅
- **Data Layer:** `apps/android/app/src/main/java/com/prio/data/`
  - `DocumentManager.kt` ✅ (file-based persistence, wipeAllData, replaceDocument)
  - `AutomergeConverter.kt` ✅ (writing ✅, reading ✅ - using proper `is` checks, batch insert methods)
  - `TestDataGenerator.kt` ✅ (bulk test data generation)
  - `DataExportImport.kt` ✅ (export/import with binary and JSON support, file picker integration)
  - `GoogleTasksImporter.kt` ✅ (Google Tasks JSON import with field mapping)
  - `PreferencesManager.kt` ✅ (SharedPreferences helper for app preferences)
- **UI:** `apps/android/app/src/main/java/com/prio/ui/`
  - `TaskListScreen.kt` ✅ (Complete UI with tasks, tags, views, predicate builder, performance optimizations)
  - `FilterBuilder.kt` ✅ (Predicate builder UI components)
  - `DeveloperOptionsScreen.kt` ✅ (Developer tools: test data, wipe, export/import)
  - `MainActivity.kt` ✅ (wired up to show UI)
  - `theme/` ✅ (Material Design 3 theme)

### Configuration
- `apps/android/app/build.gradle` - Dependencies configured ✅
- `apps/android/build.gradle` - Root build config ✅
- `package.json` - Workspace root ✅

## Technical Decisions

1. **Native Android Approach**
   - Using `automerge-java` 0.0.8 (official Java/Kotlin wrapper)
   - No custom bridge needed
   - File-based storage for Phase 1 (can upgrade to Room/SQLite later)

2. **Architecture**
   - Monorepo: Each client app ports business logic to native language
   - `packages/core` is TypeScript reference, not shared runtime
   - Android uses Kotlin, Web (future) will use TypeScript/JS

3. **Phase 1 Scope**
   - ✅ Complete todo list with tags and views
   - ✅ Full CRUD: Tasks, tags, views
   - ✅ Predicate-based filtering (Phase 1: simple AND filters)
   - ✅ Single device, no sync
   - ✅ File-based persistence

## Dependencies

- `org.automerge:automerge:0.0.8` - Automerge Java library
- Kotlin 1.9.25
- Compose Compiler 1.5.15
- Compose BOM 2024.12.01
- AndroidX libraries (latest)

## Notes for Future Agents

1. **Automerge API - Writing ✅ Solved**
   - ✅ `Transaction.set(ObjectId, String, String)` works for strings
   - ✅ `Transaction.set(ObjectId, String, Long)` works for longs
   - ✅ `Transaction.set(ObjectId, String, Boolean)` works for booleans
   - ✅ Writing tasks to Automerge document is fully implemented

2. **Automerge API - Reading ✅ Implemented**
   - `doc.get(ObjectId, String)` returns `Optional<AmValue>`
   - Implemented using proper `is` checks (Kotlin pattern matching):
     - `getObjectIdFromValue()` - Uses `is AmValue.Map`, `is AmValue.List`, `is AmValue.Text` with `getId()`
     - `getStringFromValue()` - Uses `is AmValue.Str` with `getValue()`
     - `getLongFromValue()` - Uses `is AmValue.Int` with `getValue()`, `is AmValue.Timestamp` with `getValue().time`
   - `documentToAppDoc()` - Fully implemented to read tasks, tags, views, metadata
   - `readTask()`, `readTag()`, `readView()` - Read individual objects with all fields
   - `readStringList()`, `readPredicateNodeList()` - Read lists from document

3. **Current Implementation Status**
   - ✅ Writing: Tasks, tags, views can be saved to Automerge document
   - ✅ Reading: Tasks, tags, views can be read from Automerge document (using proper `is` checks)
   - ✅ UI: Complete task list UI with tags, views, and predicate builder
   - ✅ Testing: End-to-end write/read cycle verified and working

4. **File Locations**
   - All Android code: `apps/android/app/src/main/java/com/prio/`
   - Main entry: `apps/android/app/src/main/java/com/prio/MainActivity.kt`
   - Automerge integration: `apps/android/app/src/main/java/com/prio/data/AutomergeConverter.kt`
   - UI: `apps/android/app/src/main/java/com/prio/ui/TaskListScreen.kt`

5. **Build Commands**
   ```bash
   cd apps/android
   ./gradlew assembleDebug    # Build APK
   ./gradlew installDebug     # Install on device
   ```
   ✅ All compilation errors resolved - code compiles successfully

## What's Next (High-Level Plan)

Based on `cursor-plan.md` Phase 1 checklist, here are the next priorities:

### Immediate Next Steps (Priority Order)

1. **Performance Optimization** 🚧 **CURRENT FOCUS**
   - [ ] Investigate performance bottlenecks with 100+ tasks
   - [ ] Profile document reading/conversion operations
   - [ ] Optimize predicate evaluation (may be expensive with many tasks)
   - [ ] Consider pagination or lazy loading for very large datasets
   - [ ] Profile memory usage and identify memory leaks if any

2. **UI Bug Fixes**
   - [ ] Fix drag-to-reorder smoothness (currently limited to one position at a time)
   - [ ] Test and verify all UI interactions work correctly

3. **Testing & Refinement**
   - [ ] Test recurrence patterns end-to-end (daily, weekly, etc.)
   - [ ] Test predicate builder UI end-to-end
   - [ ] Test view reordering functionality (after drag fix)
   - [ ] Test multiple tag filters (verify crash fix works)
   - [ ] Test with many views/tags/filters (verify scrolling works)
   - [ ] Test complex predicate combinations
   - [ ] Test export/import with various data sizes
   - [ ] Test file picker on different Android versions
   - [ ] Add error handling and user feedback

4. **UI Enhancements** (Future)
   - [ ] Add swipe gestures for complete/delete
   - [ ] Improve animations (smooth transitions)
   - [ ] Add task details view (full task information)
   - [ ] Final polish (animations, transitions)

## Recent Achievements

- ✅ **Complete tag system**: Full CRUD + UI for tags
- ✅ **Google Tasks-like UI**: Clean, minimal Material Design 3 styling
- ✅ **Stable APIs only**: Removed all experimental features
- ✅ **Tag display**: Tags shown as chips on tasks
- ✅ **Tag management**: Create, assign, and remove tags in edit dialog
- ✅ **Views & Predicates system**: Complete backend + UI for views and predicate builder
- ✅ **Predicate Builder UI**: Phase 1 complete - simple filter builder with AND logic
- ✅ **View reordering**: Bulk reorder via `reorderViews()` API
- ✅ **Scrolling support**: All dialogs support scrolling for long lists
- ✅ **Multiple tag filters**: Fixed crash when creating views with multiple tag filters
- ✅ **Recurrence patterns**: Full implementation with Google Tasks-like behavior (single instance visible, replacement at midnight)
- ✅ **Google Tasks UI redesign**: Header, horizontal tab bar, FAB for adding tasks, drag-to-reorder dialog
- ⚠️ **Drag-to-reorder**: Implemented but needs refinement (smoothness issue - can only drag one position at a time)
- ✅ **Developer tools**: Test data generator, wipe data, export/import with file pickers
- ✅ **Performance optimizations**: Tag lookup caching, memoized filtering, document conversion caching
- ⚠️ **Performance**: Still sluggish with 100+ tasks - needs further investigation and optimization

## Questions to Resolve

1. ✅ ~~What is the correct method in automerge-java 0.0.8 Transaction interface for setting String/Long values?~~ **SOLVED**: `Transaction.set()` supports scalars directly (use Date for timestamps)
2. ✅ ~~How to extract values from `AmValue` in automerge-java 0.0.8?~~ **SOLVED**: Use proper `is` checks with nested classes (`AmValue.Str`, `AmValue.Int`, etc.)
3. ✅ ~~How to add items to Automerge lists?~~ **SOLVED**: Use `tx.insert()` instead of `tx.set()` for lists
4. ✅ ~~16KB page size compatibility warnings?~~ **ADDRESSED**: Restricted to 64-bit ABIs, warnings are from dependencies (will be fixed when libraries update)
5. ✅ ~~Experimental API usage?~~ **SOLVED**: Replaced FlowRow with stable Row implementation
6. ✅ ~~**Settings button functionality**~~ **SOLVED**: Implemented DeveloperOptionsScreen with all developer tools
7. ⚠️ **Drag-to-reorder smoothness**: Currently implemented but buggy - can only drag one position at a time. Needs refinement of position tracking logic in `ReorderViewsDialog`. The issue appears to be related to state updates during drag gestures and how position is tracked relative to the reordered list.
8. ⚠️ **Performance with large datasets**: App is sluggish with 100+ tasks despite using LazyColumn (virtualization) and performance optimizations. Potential bottlenecks:
   - Document reading/conversion (`documentToAppDoc()`)
   - Predicate evaluation for views
   - Recurring task instance checking (`checkAndReplaceAllRecurringInstances()`)
   - Need profiling to identify exact bottleneck
