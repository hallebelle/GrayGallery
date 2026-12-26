# Manga Reader – Changelog & Handoff

> Paste this file into a new chat (any account) together with the zip/source to continue development.

## Goal
Android gallery app to view manga on a tablet.
- Device: 2944x1840 (16:10), Android 16 (API 36), MediaTek Dimensity 8300.
- Source: folders + subfolders of loose JPG/PNG/WebP images (no CBZ/PDF).
- Requirements: (1) Color mode and Grayscale mode. (2) Adjustable grid size, separately for landscape and portrait.

## Decisions made
- Kotlin + Jetpack Compose (Material 3), single module `:app`, package `com.example.mangagallery`.
- Folder access via Storage Access Framework (`OpenDocumentTree` + persistable permission). No broad storage permission needed on Android 16.
- Directory listing uses raw `DocumentsContract` queries (much faster than `DocumentFile`).
- Grayscale = Compose `ColorFilter` with `ColorMatrix.setToSaturation(0f)` at render time. Files are never modified; toggle is instant. Global setting.
- Grid columns stored separately: `colsPortrait` (1-8, default 3) and `colsLandscape` (2-12, default 5), chosen from current orientation. Changed through the "Grid" dialog (two sliders).
- Image loading: Coil 3 (content:// URIs; decodes at displayed size, memory+disk cache).
- Settings + per-folder reading progress: Jetpack DataStore (Preferences).
- Activity handles orientation changes itself (`configChanges`), so no recreation on rotate.
- Browsing model: a folder shows its subfolders first (cover = first image found inside, depth-limited to 4), then its images as thumbnails. Tapping a thumbnail opens the reader at that page. Natural sort (page2 < page10).
- Reader: HorizontalPager; images always fit the screen (no zoom); RTL default; double-page spread in landscape (cover alone by default); tap toggles the app's top bar (system bars stay hidden); last page remembered per folder ("Resume p.N" button).
- All settings live in one shared Options dialog (`ui/OptionsDialog.kt`), opened from the browser top bar and the reader top bar: Color/Grayscale, grid columns (portrait + landscape), reading direction, two-page spread, cover alone.

## Versions (verify / bump if Android Studio suggests)
AGP 8.9.1, Kotlin 2.1.20, Gradle 8.11.1, Compose BOM 2025.04.01, Coil 3.1.0, DataStore 1.1.4, compileSdk/targetSdk 36, minSdk 26.

## [0.7.0]
- Leaving the reader returns to the last viewed image; images that were on screen get a faint white frame. Each folder keeps its own scroll position (in memory only).
- New option "Block notification shade while reading" (default off) using screen pinning (`startLockTask`/`stopLockTask`). Android offers normal apps no other way to block the top swipe. Needs on-device testing.
- Not yet compiled.

## [0.6.0]
- Main screen and gallery (inside any folder) have separate grid sizes, per orientation. Both sets are in Options.
- Reader has no on-screen controls: the top bar, page counter and reader Options button are gone. Tapping the top or bottom area returns to the gallery; taps in the middle do nothing. Options are opened from the main screen or gallery.
- New setting for tap area height (5-35%, default 15%) with a preview.
- System bars are re-hidden when the reader window regains focus.
- Not yet compiled. (Supersedes the "tap toggles the app's top bar" decision above.)

## [0.5.0]
- Main screen ("Library") now lists imported folders. Several can be imported with the bottom-right "Import" button (main screen only). The top bar "Folder" button and the welcome screen are gone.
- Long-press a folder or subfolder to remove it from the app (with confirmation). Files are never deleted. Removed subfolders are stored as hidden URIs; importing the parent folder again restores them.
- The folder from earlier versions is migrated automatically and appears as one card.
- Not yet compiled.

## [0.4.0]
- App renamed to "Manga Reader" (label in `strings.xml`, welcome screen). Project folder/Gradle name and `applicationId` (`com.example.mangagallery`) are unchanged on purpose.
- Added adaptive launcher icon: red background, white open book with manga panels and a speech bubble. Vector only (`drawable/ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `mipmap-anydpi/ic_launcher*.xml`), including a monochrome layer for Android 13+ themed icons. Background color is `ic_launcher_background` in `values/colors.xml`.
- Removed "no launcher icon" from the TODO list.

## [0.3.1]
- Reader is fullscreen: Android status/navigation bars are hidden for the whole reading session and are no longer shown when tapping. Tap now only toggles the app's own top bar (back, page counter, Options). Bars come back when leaving the reader.

## [0.3.0]
- Image quality fix. Reader pages are now decoded at original resolution (capped at 4096 px on the long edge) and drawn with `FilterQuality.High` (mipmapped downscale). Before, Coil decoded at the layout size and Compose drew it with the default low-quality filter, which looked soft.
- New Options toggle "Original-resolution pages" (default on) to fall back to fit-to-screen decoding if memory/stutter is a problem.
- Thumbnails use `FilterQuality.Medium`, still decoded at displayed size.

## [0.2.0]
- Removed pinch/double-tap zoom from the reader; pages fit the screen (ContentScale.Fit).
- Moved Color/Grayscale (and Grid size, reading direction, two-page, cover-alone) into a single Options dialog. Top bars now only have Options (+ Folder / Resume in the browser).

## [0.1.0] – initial scaffold
Added: project setup, folder picker, library browser grid, color/grayscale toggle, per-orientation grid size, reader (RTL, double page, zoom), progress saving, GitHub Actions workflow that builds a debug APK.

### Status: NOT yet compiled (still true for 0.4.0)
The code was written without access to the Android SDK, so it has never been built. Expect possible small compile errors or version mismatches on first sync. Fix them first (paste the Gradle error into the chat).

## Known limitations / TODO ideas
- No pinch-to-resize on the grid (only the slider dialog).
- Cover lookup scans folders lazily; very large libraries may want a Room cache / pre-generated thumbnails.
- Reader has no page slider / jump-to-page yet.
- Ideas: per-series color/gray override, favorites, search, sort options, chapter "next/previous" navigation, last-read marker on folder cards, bigger-resolution check for very tall webtoon images.

## Build instructions
- Android Studio: File > Open > select this folder > wait for Gradle sync > Run (or Build > Build APK(s)).
- No Android Studio: push to a GitHub repo; Actions > "Build debug APK" produces the APK as an artifact.
- Debug APK installs directly; sideloading needs "install unknown apps" enabled.

## [0.8.0]
- Reader: top and bottom exit areas now block page swipes; swiping works only in the middle. A swipe inside an exit area does nothing (only a tap exits).
- Startup screen is black instead of white (window background, Android 12+ splash, settings-loading frame).
- Brighter last-viewed frame in the gallery: solid white between dark lines.
- Not yet compiled.

## [0.9.0]
- Options: accent color (System, Red, Orange, Green, Teal, Purple, Pink), in `ui/Accent.kt`. Default is System (wallpaper colors).
- Not yet compiled.

## [0.10.0]
- Backgrounds are neutral (white / dark gray) for every accent, including System. Accent changes only the accent colors.
- Status bar hidden on library, gallery and dialogs; a swipe from the top shows it briefly.
- Not yet compiled.

## [0.11.0]
- Options: "OLED black" background (default off). Forces the dark theme with pure black backgrounds; dialogs stay dark gray.
- Not yet compiled.

## [0.12.0]
- New launcher icon: white outline open book on black (also used for the themed/monochrome icon).
- Removed the "Resume p.N" button from the gallery top bar. The last-viewed frame still marks the page.
- Not yet compiled.
