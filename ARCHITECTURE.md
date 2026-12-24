# skMedia Architecture

## Overview

Single-module Android app (Kotlin + Jetpack Compose, Material 3) for managing downloaded photos/videos on-device storage. No network access. File operations use direct `java.io.File` access under `/storage/emulated/0` with `MANAGE_EXTERNAL_STORAGE` (Android 11+) or legacy storage permission.

- Package: `gay.fatty.skmedia`
- minSdk 26, targetSdk/compileSdk 36 (36.1)
- UI: Compose BOM 2026.06.01, Material 3, Coil 2.7.0 (`coil-compose`, `coil-video`, `coil-gif`)
- Persistence: Preferences DataStore (`skmedia_settings`)

## Modules and responsibilities

### `data/` (pure JVM where possible, unit-tested)

| File | Responsibility |
| --- | --- |
| `MediaTypes.kt` | Extension → `MediaKind` (image/video), stem/extension helpers, sidecar (`.description`, `.info.json`, etc.) matching. |
| `MediaModels.kt` | `MediaItem` (path, name, kind, size, mtime, sourceRoot) and `Album` (name, relativePath, dirPath, count, cover). |
| `AlbumNames.kt` | Validates album names; one album name maps to one folder `<root>/<name>`. Rejects empty, `.`, control, `/\:*?"<>|`, >48 chars; spaces/emoji stay in the single folder name. |
| `AlbumPresets.kt` | Bottom album-assignment presets as one flat target list. Keeps verbatim `rawGooglePhoto` / `rawTelegram` reference lists; `albums` is the deduplicated union excluding `tt` / `k1`, with no categories. |
| `SimulatedMedia.kt` | Debug-only simulated media: generates 60 images under app-specific external files; uses local git-ignored sample asset when present, otherwise placeholder colors. `ensure` only generates when the directory is missing, so moved-away files are not recreated on restart; only explicit reset regenerates all 60. |
| `MediaScanner.kt` | Recursive source scan (skips hidden and symlinked dirs, dedupes overlapping sources, sorts newest first); album discovery (dirs directly containing media become albums named by concatenated relative segments); single-album scan; `sourceLabel` display helper. |
| `ConfirmedMediaStore.kt` | Append-only local ledger (`Android/data/.../files/confirmed_media.tsv`) of media files successfully confirmed into albums: timestamp, album name, source path, destination path. Passive data collection only; provides `count()` and `countsByAlbum()`; writes are serialized and failures never block moves. |
| `FileMover.kt` | Moves selected media into a single album folder: creates the folder, unique-name conflicts (`name (1).ext`), moves matching sidecars, `renameTo` with copy+delete fallback, prunes empty album dirs inside album root only. Reports source→destination pairs for moved media. |
| `SettingsStore.kt` | DataStore for `sources` (newline-separated list), `album_root`, and `blur_media`; defaults computed from external storage root. |
| `FileDeleter.kt` | Permanently deletes selected media and matching same-stem sidecars; reports deleted/sidecar/failure counts. |
| `MediaRepository.kt` | Coroutine/IO wrapper around scanner, mover and deleter; notifies `MediaScannerConnection` about moved media. |

### `util/StoragePermission.kt`

- `isGranted`: `Environment.isExternalStorageManager()` on API 30+; legacy READ/WRITE check below.
- `openAllFilesSettings`: launches app-specific “All files access” screen, falling back to the global list screen.

### `SkMediaApp.kt`

- Application-scoped Coil `ImageLoader` with `ImageDecoderDecoder`/`GifDecoder` and `VideoFrameDecoder` so GIFs and video first frames render in the grid.

### `ui/`

| File | Responsibility |
| --- | --- |
| `SkMediaViewModel.kt` | Single `StateFlow<SkMediaUiState>`; permission check on resume, initial settings load, serialized refresh (`Mutex`), navigation state (`Screen`), selection, per-file `pendingAssignments` staging (`path → album`), batch confirm move, add/remove/update source/root actions, blur/simulation toggles, snackbar messages. `displayedItems()` derives gallery filter or album contents. |
| `SkMediaRoot.kt` | Root Box wrapping Scaffold: top bars only on Albums/Settings (gallery and album detail are bar-free), bottom navigation, hosts custom move dialog and in-window `MediaViewerOverlay`, back handling (viewer handles back itself while open). |
| `GalleryScreen.kt` | Non-scrolling paginated grid sized to available space; top-left refresh + source filters (+ × exit-selection button while selecting); tap selects immediately, tapping a thumbnail's bottom-left preview corner (or holding) opens the single-item preview (pinch zoom), drag multi-selects; page bar (delete-selected on the left, page numbers, then prev/next/confirm on the right); bottom target-album chips (no swipe); staged thumbnails darken and show their pending album name; debug blur; subtle skeuomorphic styling (`design.md`). |
| `theme/Skeuomorphic.kt` | Reusable Subtle Skeuomorphic UI helpers: raised gradients, app/panel gradients, framed thumbnails, recessed double-line divider. |
| `AlbumsScreen.kt` | Album cards with cover/count/relative path. |
| `SettingsScreen.kt` | Permission status, album root editor, source list add/remove with validation. |
| `MoveToAlbumDialog.kt` | Live album-name validation + path preview, existing album picker. |
| `PermissionScreen.kt` | Explains why access is needed and triggers the system grant flow. |
| `theme/Theme.kt` | Material 3 dynamic color (API 31+) with light/dark fallback. |

## Data flow

1. `MainActivity` creates `SkMediaViewModel` and calls `onResume()` (also on every `onResume`).
2. ViewModel checks permission; when granted loads DataStore settings, then `refreshNow()`: scans sources → `media`, scans root → `albums`, scans current album detail if any. Results update immutable `SkMediaUiState`.
3. UI renders `displayedItems()` in a fixed grid page; tapping selects immediately and enters `selectionMode`, tapping a thumbnail's bottom-left 32dp preview corner (or holding) opens the single-item preview, dragging selects along the stroke, back or the × exit-selection button exits selection mode and clears the set; selection is pruned on refresh and cleared on navigation/filter changes. Tapping an album chip (or confirming a custom album) toggles the current selection into `pendingAssignments` and clears the selection: files already staged for that same album are unstaged, others are staged for it; later selections can be staged to different albums; staged thumbnails stay darkened with their pending album name. The confirm button is enabled once any pending assignment exists. The album hint row has a fixed height so selection controls never resize the grid page.
4. Confirm move flow: group `pendingAssignments` by album → `FileMover.moveToAlbum` per album on `Dispatchers.IO` → append one `ConfirmedMediaRecord` per moved media file to `ConfirmedMediaStore` → refresh scans → snackbar reports moved/sidecar/skipped/failure counts; failed files stay staged. The collected ledger is not used for behavior/UI yet.
5. Delete flow: trash button (enabled with a non-empty selection) opens an AlertDialog → on confirm `FileDeleter.deleteMedia` on `Dispatchers.IO` removes selected files + same-stem sidecars → state drops deleted pending assignments, keeps failed selected paths, refreshes.
6. Settings writes update DataStore, update state immediately, then refresh. Debug blur is persisted and applied to thumbnails, album covers, and viewer media. Simulated media mode is persisted and replaces active source scanning with the generated simulated directory; reset regenerates it on IO.

## Key decisions

- **Design language**: UI follows `design.md` (Subtle Skeuomorphic UI) via `ui/theme/Skeuomorphic.kt` — top-light/bottom-dark gradients, restrained raised controls, framed thumbnails, and recessed two-line separators.

- **Direct file access over MediaStore**: moving arbitrary files between nested folders under `skMedia` requires filesystem operations; `MANAGE_EXTERNAL_STORAGE` makes this reliable on Android 11+.
- **Album name = one folder name**: `<albumRoot>/<albumName>` (e.g. `skMedia/🤏🐣`, `skMedia/胖熊🐻`). Spaces and emoji are preserved in the same folder name; album discovery lists direct child folders of the album root that directly contain media.
- **Gallery hides filed media**: scan results drop files under the album root and files whose normalized name + byte size already exist in any album (ignoring ` (n)` conflict suffixes), so moved/confirmed media never reappears in the gallery even if a source overlaps the album root or simulated files are regenerated.
- **Sidecar handling**: ytdlnis-style `.description`/`.info.json` files stay attached to their media when moved and get the same conflict suffix.
- **Viewer overlay avoids window/gesture conflicts**: the single-item viewer renders as an in-activity Compose overlay (black full-screen Box + `BackHandler`) rather than a `Dialog` window, and video uses `VideoView` without the system `MediaController`; play/pause, progress slider, and time are in-window Compose controls. This keeps edge-swipe system back reliable over any part of the viewer.
- **Selection state in ViewModel**: survives recomposition/rotation; dialog/viewer local UI state is `remember`/`rememberSaveable`.
- **No database**: filesystem is the source of truth; DataStore only holds settings.
- **Shared release signing**: `app/build.gradle.kts` reads the user-level `VOLTCHIME_*` signing properties/env vars (same keystore as VoltChime, alias `upload`). CI (`.github/workflows/build-release.yml`) decodes the keystore from repository secrets, builds a signed release APK and publishes it as a GitHub Release. Keystore and passwords never live in the repo. `versionCode = buildRunNumber`, `versionName = 1.0.<buildRunNumber>`; Settings displays `BuildConfig.VERSION_NAME`/`VERSION_CODE`.
- **Debug vs release**: debug uses the default debug certificate and cannot update a release-signed install; release builds from CI and locally share the same certificate.

## Tests

JVM unit tests in `app/src/test/java/gay/fatty/skmedia/data/`:

- `AlbumNamesTest`: single-folder mapping, trimming, Unicode/emoji, invalid characters/names, length limit.
- `AlbumPresetsTest`: every preset album name is valid; raw lists preserved; `tt`/`k1` excluded; flat target list is deduplicated with the expected count.
- `PaginationTest`: page-number token window keeps current page and bounds.
- `MediaTypesTest`: classification, stems/extensions, sidecar matching.
- `MediaScannerTest`: recursive scan, hidden exclusions, dedupe, single-folder album discovery, labels, album-root overlap and filed-in-album exclusion.
- `FileDeleterTest`: deletes media + matching sidecars only, keeps unrelated files, reports missing files.
- `FileMoverTest`: single-folder moves, conflicts, sidecars, skips, pruning rules, missing files, invalid names, moved source→destination reporting.
- `ConfirmedMediaStoreTest`: appending records, escaping tabs/newlines/backslashes, cumulative load/count/per-album counts, malformed line tolerance.

## Known limitations

- No delete/undo; viewer shows a single item without swipe navigation by design.
- MediaStore notifications are best-effort; app always rescans filesystem directly.
- Album root changes do not migrate existing albums.
