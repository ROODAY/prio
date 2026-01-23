# Prio

A local-first, cross-platform todo app built with native client apps and Automerge (CRDT).

## Architecture

This is a **monorepo** containing multiple client applications that share business logic:

- `apps/android/` - Native Android app (Kotlin + Jetpack Compose)
- `packages/core/` - Shared TypeScript business logic (reference implementation)

### Current Stack (Phase 1 - Android)

- **UI**: Native Android (Kotlin + Jetpack Compose)
- **Data Layer**: Automerge via `automerge-java` (official Java/Kotlin wrapper)
- **Persistence**: File-based storage (Automerge document binary)
- **State Management**: Automerge CRDT documents

### Native Automerge Integration

We use **Automerge Java** (`org.automerge:automerge`) which:
- Wraps the Rust Automerge core
- Provides a clean Java/Kotlin API
- Works natively on Android
- No custom bridge needed!

## Prerequisites

- **Android Studio** (latest stable)
- **JDK 17+**
- **Kotlin** (comes with Android Studio)

## Setup

### 1. Install Dependencies

```bash
npm install  # For packages/core (TypeScript)
```

### 2. Open Android Project

Open `apps/android/` in Android Studio. Gradle will sync automatically.

### 3. Build and Run

```bash
cd apps/android
./gradlew assembleDebug    # Build APK
./gradlew installDebug     # Install on connected device
```

Or use Android Studio's Run button.

## Development

### Android App

```bash
cd apps/android
./gradlew assembleDebug    # Build APK
./gradlew installDebug     # Install on connected device
```

### Shared Core (TypeScript)

The `packages/core` contains shared business logic that can be:
- Used directly by web app (when added)
- Ported to Kotlin for Android (manual port, or use as reference)

## Next Steps

1. Complete Automerge CRUD operations
2. Implement simple todo list UI
3. Test basic functionality
4. Add web app (Phase 2)

## License

See `LICENSE` file.
