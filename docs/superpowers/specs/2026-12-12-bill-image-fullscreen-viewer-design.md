# Bill Image Compact Pill & Full-Screen Viewer Design

## Intent & Why
Receipts attached via **Capture bill** are rendered inside a narrow half-width pane in `EntryScreen`. Users sometimes only need a quick inline pinch-zoom while entering amounts, and other times need a full-screen view to read dense or multi-page receipts clearly. Combining the page counter and expand icon into one compact top-right pill removes the separate bottom dot row to give the receipt more vertical room while clearly signaling that full-screen view is available.

## Goals
- Replace the bottom dot indicator row in `BillImagePager` with a single compact translucent pill in the top-right corner showing `current/total` + expand icon (`OpenInFull`) for multiple images, or just the expand icon for a single image.
- Keep inline pinch-to-zoom (`1x`–`3x`) and bounded panning inside the inline preview.
- Open a full-screen viewer at the currently displayed image when the user taps the top-right pill (at any zoom level) or single-taps the inline image while at `1x` zoom.
- Support cycling through multiple attached images inside the full-screen viewer (horizontal swipe when at `1x` zoom, plus `<` / `>` arrow buttons), pinch-to-zoom (`1x`–`4x`), bounded panning, double-tap zoom toggle (`1x` ↔ `2x`), and a top overlay with `current / total` counter (when 2+ images) and Close button (plus system Back dismiss).
- Sync the inline preview page to whichever image was last viewed when closing the full-screen viewer.

## Non-Goals
- Deleting, reordering, rotating, or sharing individual bill images.
- OCR / automatic item extraction.
- Showing bill images on `ReviewScreen`, `QrPagerScreen`, or `HistoryScreen`.
- Adding new third-party dependencies (existing Compose Foundation, Material 3, `material-icons-extended`, and Coil 3 suffice).

## Anti-Goals
- Gesture conflicts where horizontal swiping in full-screen is blocked by zoom/pan gesture handling at `1x` zoom, or where panning an inline zoomed receipt accidentally triggers full-screen.
- Unbounded panning that lets the user drag a receipt completely off-screen.
- Losing `EntryScreen` state or resetting the viewed bill page when entering or closing full-screen.

## Constraints
- Preserve `BillImagePager(imageUris: List<String>, modifier: Modifier = Modifier)` signature so `EntryScreen` requires no breaking changes.
- Reuse existing libraries (`androidx.compose.foundation.pager.HorizontalPager`, `androidx.compose.material.icons.filled.OpenInFull`, `Icons.Default.Close`, `coil3.compose.AsyncImage`).
- Respect system bars in full-screen (`safeDrawingPadding()`).
- Minimum Android SDK 29, Kotlin / Compose toolchain as configured in `app/build.gradle.kts`.

## Approaches Considered
1. **Full-screen Compose `Dialog` overlay (`usePlatformDefaultWidth = false`) — Chosen**
   - Keeps `EntryScreen` mounted underneath with zero navigation-argument serialization for URI lists, preserves all in-progress keypad/item state, and passes the last viewed page index directly back to `BillImagePager` on dismiss.
2. **Dedicated `NavHost` destination (`Route.BillViewer`)**
   - Rejected: requires passing or sharing `EventBuilderViewModel` and initial/returned page state across routes, adding navigation complexity with no user-facing benefit over an overlay dialog.
3. **Inline preview-only (removing inline zoom)**
   - Rejected by user: quick inline pinch-zoom is still useful when entering amounts without leaving the keypad.

## Decided Behavior
- **Inline preview (`BillImagePager`):**
  - Rounded clipped preview container (`RoundedCornerShape(12.dp)`) with subtle `surfaceVariant` background.
  - Bottom `20.dp` dot-indicator row removed.
  - Top-right translucent dark pill (`Color.Black.copy(alpha = 0.55f)`, white content, `CircleShape`): shows `"${currentPage + 1}/$pageCount"` + `OpenInFull` icon when `pageCount > 1`, or just `OpenInFull` icon when `pageCount == 1`. Always opens full-screen on tap.
  - Inline `<` / `>` arrow buttons remain for `pageCount > 1` (`userScrollEnabled = false`).
  - Inline pinch-to-zoom (`1x`–`3x`) and bounded pan remain active; single-tap on the image opens full-screen only when `scale <= 1f`.
- **Full-screen viewer (`FullScreenBillImageDialog`):**
  - Edge-to-edge black background overlay (`Dialog` with `usePlatformDefaultWidth = false`, `decorFitsSystemWindows = false`) with `safeDrawingPadding()` on overlay controls.
  - Top bar: `"${currentPage + 1} / $pageCount"` badge on the left (only when `pageCount > 1`) and Close (`Icons.Default.Close`) button on the right. System Back also dismisses.
  - Gestures per image: pinch-to-zoom (`1x`–`4x`), bounded pan while zoomed, double-tap toggles `1x` ↔ `2x`. Multi-touch pinch and zoomed 1-finger pan consume gestures; 1-finger horizontal drag at `1x` passes through to `HorizontalPager` so swiping between images works naturally.
  - `<` / `>` arrow buttons at `CenterStart` / `CenterEnd` when `pageCount > 1` and a previous/next page exists.
  - Switching away from a page resets that page's zoom/pan back to `1x`.
  - Dismissing returns `pagerState.currentPage` to `BillImagePager`, which scrolls to that page.

## Left to the Builder
- Exact padding, icon sizes, typography weights, and alpha values for the translucent overlays so they remain legible over white receipts.
- Decomposition into pure testable helper functions for zoom/pan clamping, double-tap toggle, badge formatting, and page clamping.
