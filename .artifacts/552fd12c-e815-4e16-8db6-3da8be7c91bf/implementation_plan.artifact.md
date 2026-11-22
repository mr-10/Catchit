# File Sharing App Redesign and Functionality Fixes

This plan outlines the redesign of the `FileBrowserScreen` to match the ShareIt-style reference, along with critical fixes for media thumbnail loading, installed application discovery, and document discovery.

## User Review Required

- **Design:** The UI will be significantly updated to include a search bar, horizontal category navigation, and a bottom action bar.
- **Functionality:**
  - Installed apps will now be discovered via `PackageManager` instead of just scanning for APK files.
  - Video thumbnails will be loaded asynchronously and cached.
  - Document discovery will be re-evaluated to ensure proper indexing.

## Open Questions

- None at this time.

## Proposed Changes

### [UI / Presentation]

#### [MODIFY] [FileBrowserScreen.kt](file:///E:/Work/CatchItNew/app/src/main/java/com/mr10/catchit/ui/screen/FileBrowserScreen.kt)
- Redesign the top app bar to match the reference (Back arrow, Title, Status indicator).
- Add the search bar below the top app bar.
- Implement the six-category horizontal navigation bar with active state styling.
- Add the filter and sort controls below the categories.
- Replace the current list/grid with the new layout, including the bottom action bar for file selection.

### [Data / Logic]

#### [MODIFY] [FileBrowserViewModel.kt](file:///E:/Work/CatchItNew/app/src/main/java/com/mr10/catchit/ui/screen/FileBrowserViewModel.kt)
- Refactor the data loading logic to support the new UI requirements.
- Implement `PackageManager` query logic for the "Apps" category.
- Ensure efficient, asynchronous thumbnail loading and caching for all media categories.

## Verification Plan

### Automated Tests
- Build and verify the application compiles.

### Manual Verification
- Deploy to an Android device.
- Verify the UI matches the reference image structure.
- Test video thumbnail loading.
- Verify installed application discovery and selection.
- Confirm document discovery and file selection logic.
- Ensure the bottom action bar and "Next" button work as expected.
