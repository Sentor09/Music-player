# PixelMusic redesign completion

## What shipped

PixelMusic now uses a dark-first Material 3 Expressive visual system in portrait. Album Art mode derives color roles from the current cover and uses a violet seed when artwork is missing. System Dynamic supplies the neutral player alternative. Shared tokens define editorial typography, color roles, spacing, shapes and spring motion. Ten reusable components cover artwork, media rows and cards, section headers, playback, seek, empty states, scrims, the mini-player and loading feedback. [Component gallery](verification/gate1/dark.png)

The shell joins Home, Library, Search and Settings through a four-tab NavigationBar. Its mini-player shows the current track and opens the existing player route by tap or upward swipe. Now Playing brings together the artwork hero, timeline, transport, Queue and Lyrics. The redesign also covers Home history and discovery, the seven Library tabs (Songs, Albums, Artists, Playlists, Folders, Favorites and Genres), collection details, grouped Search, Daily Mix, the Lyrics sheet, Settings and integration forms, Listening Stats and launcher widgets. [Shell](verification/gate2/2a-home.png) · [Player](verification/gate3/3a-art.png)

## Verification checklist

| Gate | Device and method | Verified result |
| --- | --- | --- |
| 0 | OnePlus CPH2707, Android 16 · screenshots and force-stop/relaunch | Sampled theme surfaces, Settings persistence and navigation. Missing-art fallback failed on this device before the fix. [Home](verification/home.png) · [Restarted preferences](verification/appearance-restarted.png) |
| 0.5 | Samsung SM-M336BU, Android 16 · track changes, pause and screenshot color sampling | Amber → teal → missing art reached the violet fallback surface (#483F77) and held after pause and repeat. [Paused fallback](verification/samsung-after-blank-paused.png) |
| 1 | Samsung SM-M336BU, Android 16 · Compose preview activity, screenshots and accessibility bounds | Ten components rendered. The 200% gallery scrolled through the full empty state. Slider and mini-player targets measured 48 dp. [Large-text gallery](verification/gate1/large-bottom.png) |
| 2 | Samsung SM-M336BU, Android 16 · device walkthrough and screenshots | Four-tab switching, dock transport and drag, system Back from the player, and bottom insets on gesture and three-button navigation. [Gesture](verification/gate2/2c-gestures.png) · [Three-button](verification/gate2/2c-buttons.png) |
| 3 | Samsung SM-M336BU, Android 16 · local playback, gestures and screenshots | Hero with and without art, transport, queue, Lyrics entry and reduced-motion behavior. [Queue](verification/gate3/3d-queue.png) · [Reduced motion](verification/gate3/3c-reduced.png) |
| 4 | Samsung SM-M336BU, Android 16 · walkthrough and screenshots | Home, seven Library tabs, album/artist/genre/folder detail, grouped and empty Search, and populated Daily Mix. [Library](verification/gate4/4b-songs.png) · [Grouped search](verification/gate4/4d-grouped.png) · [Daily Mix](verification/gate4/4e-mix.png) |
| 5 | Samsung SM-M336BU, Android 16 · screenshots and launcher interaction | Lyrics sheet states, Settings categories and integration forms, weekly Stats, and the 4×1 widget with transport and theme changes. [Lyrics](verification/gate5/5a-expanded.png) · [Settings](verification/gate5/5b-integrations.png) · [Widget](verification/gate5/5d-widget-neutral.png) |
| 6 | Samsung SM-M336BU, Android 16 · layout bounds, keyboard, TalkBack spot check, instrumentation, logcat, Compose tracing and heap samples | Corrected large-text layouts and measured targets. Two accessibility instrumentation tests passed at both 100% and 200%. Separately, the host lyrics and theme unit suites passed all 25 tests. [200% offset controls](verification/gate6/lyrics-offsets-200.png) · [Detailed audit](UI_REDESIGN_NOTES.md#gate-6-accessibility) |
| Seeded-data pass | Samsung SM-M336BU, Android 16 · launcher, screenshots and read-only library inspection | Fixed 4×2, fixed 2×2 and adaptive small passed with an active session. All three updated covers on Next and showed a neutral surface with Album Art colors off. Weekly Stats showed 16 minutes and 55 plays with all three rankings populated. Both server setup forms opened. [Small widget](verification/seeded/05-small-next.png) · [Stats](verification/seeded/06-stats-week.png) |
| Widget cold-start follow-up | Samsung SM-M336BU, Android 16 · force-stop, native launcher picker, first-tap screenshots and package/session logcat | Before the service fix, cold Play and Next failed before queue restoration. Both commands reached the service. [Play](verification/widget-cold/cold-play.png) · [Service timestamps](verification/widget-cold/service-excerpt.txt) |
| Widget fix acceptance | Samsung SM-M336BU, Android 16 · eight cold launcher taps, screenshots and Media3 logcat | Play started and Next advanced one item on the first tap on all four layouts. [Acceptance matrix](UI_REDESIGN_NOTES.md#widget-cold-start-fix-and-samsung-acceptance) |

## Verification that needs data or hardware

| Check | Prerequisite | Expected observation |
| --- | --- | --- |
| Playlist detail and editing | Editable playlist containing at least two local tracks | Open Edit, drag a track, leave and reopen, verify order, then play from detail. Also check the transition-editor entry. |
| Favorites | Permission to add and remove a test favorite, and a track with artwork | Check the row and cover, force-stop and relaunch, then remove and relaunch again. |
| Synced lyrics | Track with a matching timed sidecar or supported embedded timed lyrics | Watch highlight and auto-scroll through a line change. Tap a different line and compare playback position with its timestamp. All 43 local tracks were checked in the seeded pass. |
| Navidrome and Jellyfin | A linked, reachable account for each service | Open each dashboard, verify library and sync feedback, and inspect its configured Home entry. |
| OnePlus Classique | Connected OnePlus CPH2707 and the original covered and artless tracks | Repeat amber → teal → Classique → pause. Sample the fallback surface for #483F77. |
| Bookmark folder | Saved audio bookmark | Open its folder from Library and verify navigation back. |

## Deferred service and data work

- **Background completion.** Daily Mix cannot distinguish an unchanged or empty result from an unfinished refresh. Expose a per-operation completion event or observable state with success, unchanged/empty and error outcomes. Inventory the existing Library scan, server sync and download callbacks before extending the same contract to them.
- **Stats.** A rolling seven-day series requires daily totals from the data layer. The current chart shows the calendar week.
- **ViewModel coverage.** Gates 2–4 found existing actions for mini-player, Now Playing and collection playback. Outstanding state includes recently opened playlists for Home, Jellyfin's last-sync time, explicit-content flags and independent Daily Mix generation status. Lyrics has no persistent font-size setting.

## DJSpace

DJSpace has a registered route and no reachable product entry. Home overflow would make it available from the listening screen, Settings → Advanced would present it as a specialist tool, and a Library “More” tab would group it with collection tools while changing the seven-tab structure. Placement remains a product decision.

## Accessibility, performance and limits

The 4×1 widget transport targets measured **50.1 × 50.1 dp** with launcher layout bounds enabled. The five Lyrics offset controls measured **48 dp high** at both font scales. Device semantics exposed **Play / Paused** and **Pause / Playing**. TalkBack was enabled and audio was heard, but the exact spoken words and a full narrated traversal remain unverified. The final 200% sweep passed for the audited screens and available states, including scrolling to the Lyrics actions and the Connect button on both forms. [4×1 at 200%](verification/gate6/widget-2.0.png) · [Jellyfin form](verification/gate6/jellyfin-submit.png)

Three force-stopped Samsung ARM64 debug launches took **2.95–3.18 s** to first display. In a 3.2-second steady-playback trace, the timeline executed 12 times with zero executions of the Now Playing hero body or artwork. A separate mini-player trace also saw zero body or artwork executions. Three post-GC heap snapshots held **18 → 53 → 42 bitmaps** and one MainActivity apiece. These short samples showed no steady accumulation. Long-running and large-library behavior remain unmeasured. [Measurements](UI_REDESIGN_NOTES.md#gate-6-performance)

The 4×2, 2×2 and adaptive small widgets initially had build coverage only. Their active-session behavior was subsequently exercised on the launcher. After the service fix, all four layouts passed cold Play and Next with a saved queue. The empty-library case has no hardware result. Accounts retains service-specific palettes and Settings retains legacy category color helpers. The wider legacy color inventory is incomplete. Other recorded limits include delayed remote artwork, exhaustive dialog focus restoration, long album titles near durations, and singular counts using plural rank text. [Consolidated open items](UI_REDESIGN_NOTES.md#open-items)

## Definition of done

The portrait UI redesign is complete and device-verified across the main flows. The remaining functional work consists of data- and hardware-gated verification and the scoped service and data contracts above. The cold widget transport defect is fixed and verified on the Samsung. DJSpace placement, the legacy-color inventory and the recorded visual observations remain separate close-out decisions.


## Post-redesign equalizer fixes and decisions — pending

The equalizer UI/accessibility changes are **not device-verified** and are not added to the verified redesign list. Custom curve preservation and pinned custom preset visibility are post-redesign behavioral changes; duplicate-name rejection is a product decision requiring sign-off. The existing equalizer ViewModel diff crosses the stated review boundary. See [equalizer reclassification and stop](UI_REDESIGN_NOTES.md#equalizer-review-reclassification--stop).


## Post-redesign decisions — equalizer

Duplicate names are to be rejected; enforcement at the repository boundary is proposed and awaits separate sign-off. Dialog validation is not a repository guarantee. The equalizer UI/accessibility changes remain **unverified on the requested Samsung** and are not in the verified list. See [equalizer follow-up](UI_REDESIGN_NOTES.md#equalizer-contract-revert-and-verification--follow-up).


### Equalizer OnePlus device pass — incomplete

Equalizer device verification was partially performed on OnePlus CPH2707 (Android 16). Samsung SM-M336BU was not connected; the passing observations are OnePlus-only, and Samsung re-check is optional. The equalizer is **not moved to the verified list**: 200% graph labels overlap and spoken TalkBack band labels remain unverified. The debug install/build passed, and the tested custom band survived both return timings and force-stop. Audio remains a human check. Duplicate-name repository enforcement remains a pending data-layer decision. [Evidence and results](UI_REDESIGN_NOTES.md#equalizer-device-verification-oneplus-cph2707)
