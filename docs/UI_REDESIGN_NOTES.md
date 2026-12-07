# UI redesign notes

## Step 1: theme foundation

- Added editorial color, spacing, typography, and spring tokens and updated Material shapes.
- Reused the existing HCT artwork palette generator; no new dependency was needed. The album-color local exposes the current palette's primary color when the existing application-wide artwork theme is enabled, and violet otherwise. The underlying raw seed is not currently exposed by that theme contract.
- Existing explicit theme and artwork-color preferences are preserved. The setup flow already initializes new users to dark mode.
- Verified with `:app:assembleDebug`.

## Step 2: component foundation (in progress)

- Added stateless editorial artwork, media row/card, section header, play/pause, seek, empty state, scrim, mini-player, and loading placeholder components in `EditorialComponents.kt`.
- These components are not yet connected to the existing screens or player shell. The mini-player gestures, animated shimmer, additional menu/toggle controls, and full player integration remain to be implemented.
- Verified the current components with `:app:assembleDebug`.

## Phase 1 verification

The connected device reported model 22120RN86I running Android 14. The debug APK assembled successfully. Installation failed before launch.

| Check | Result |
|---|---|
| Debug build | Pass |
| Install debug APK | Fail |
| Launch and shell stability | Untested |
| Dark surface and editorial typography | Untested |
| Local playback and artwork palette changes | Untested |
| Theme preference persistence after restart | Untested |
| Navigation and blocking visual regressions | Untested |

Device logcat excerpt:

    12:47:46.380 D PackageInstallerSession: Marking session 344111792 as failed: INSTALL_FAILED_USER_RESTRICTED: Install canceled by user

The device package installer rejected the APK. No project source file is implicated. Retry with the phone unlocked and accept the installation prompt, then repeat the on-device checks before Gate 1.

The retry targeted a different phone, model 23027RAD4I running Android 15. Gradle packaged the APK successfully. Device logcat reported `INSTALL_FAILED_USER_RESTRICTED: Install canceled by user` from PackageInstallerSession at 12:56:48.319. Installation failed before launch. All on-device UI checks remain untested. Check USB installation approval on this phone before retrying. No project source file is implicated.
On the OnePlus CPH2707 running Android 16, installDebug succeeded and MainActivity launched with status ok. The foreground UI showed Home, Search, Library and the mix section. Theme appearance, palette changes, preference persistence and the navigation walkthrough still require verification.

## Gate 0 verification

OnePlus CPH2707, Android 16. Evidence files below are in `docs/verification/`. Stopped on a reproducible missing-art fallback failure. No source changes or crash fixes.

| Check | Result | Device evidence |
|---|---|---|
| A. Visual theme | Partial | home.png and search.png contain #0B0B0F. Home also contains #1A1A22 and #23232E, and library.png contains #121218. Search shows “Browse by genre”, rendered by GenreCategoriesGrid using MaterialTheme.typography.titleLarge. A full audit of legacy overrides remains open. |
| B. Album-art colors | PASS on Samsung | Amber #6E390D → teal #00504A → violet fallback surface #483F77 (derived from fallback seed #7C5CFF). Pause and repeat passed. The original OnePlus CPH2707 Classique reproducer was not rerun after the fix. |
| C. Preference persistence | PASS | appearance-original.png shows Dark and app-wide now-playing colors off. After changing both, force-stopping, relaunching, and reopening Appearance, appearance-restarted.png shows Light and the switch checked. Both were reverted (appearance-restored.png). |
| D. Navigation and rotation | Partial | Home, Search, Library, Settings, Appearance and album detail opened. Back returned from album detail to the Library album grid. home-rotated.png and album-rotated.png show both screens in landscape. Rotation mode restored to free. Remaining route walkthrough stopped on B. |
| E. Regression walkthrough | DEFERRED — landscape out of scope (product decision, 2026-12-04) | Historical landscape observations retained below. |

### Reachable routes

Observed on the device: Home, Search, Library, Settings, SettingsCategory (Appearance), AlbumDetail. All other Screen.kt destinations below have registrations in AppNavigation.kt. Device reachability remains unverified for these destinations:

Accounts, PaletteStyle, Experimental, NavBarCrRad, PlaylistDetail, DailyMixScreen, RecentlyPlayed, Stats, Duplicates, GenreDetail, DJSpace, ArtistDetail, EditTransition, About, EasterEgg, ArtistSettings, DelimiterConfig, WordDelimiterConfig, Equalizer, DeviceCapabilities, NavidromeDashboard, JellyfinDashboard, CloudDownloads, AudioBookmarks, AudioBookmarkFolder.

### Old-theme screens still to wire

All three sampled top-level screens rendered editorial surface roles. HomeScreen, LibraryScreen and SearchScreen still use existing screen layouts. The existing player sheet is visible across all three. No whole-screen legacy theme was established by the captures.

### Album-art seed extraction and propagation

1. The existing mini-player responds to different covers. With app-wide album colors disabled, the Library background stays dark. The new editorial mini-player is still unwired.
2. Investigate SheetThemeState.kt, especially the retained lastAlbumScheme path, and verify which song owns the palette supplied by ThemeStateHolder. Proposed minimal correction: retain a palette only for its own track and use the violet-derived default when a different track has no artwork. Root cause requires confirmation. No relevant crash or palette log line was available in the sampled logcat buffer.
3. Recheck the landscape Home Shuffle control and finish navigation and visual coverage after the fallback issue is addressed.

## Gate 0.5 diagnosis — Check B

Pre-fix source trace. SheetThemeState.kt:48 returns the system scheme for an empty artwork URI. A placeholder on screen does not establish that the URI is empty. A nonempty URI that fails to load takes a different path. Lines 71–85 reject an active palette with a mismatched artwork URI. Lines 87–99 remember the previous palette, then update its song ID without invalidating the palette value. Line 106 reads that value without checking its owner. Line 50 prefers it over the system fallback when extraction is pending or fails. Both player schemes use that result. The mini-player draws primaryContainer, so compare against the violet-derived container rather than the raw seed hex.

ColorSchemeProcessor and ThemeStateHolder cache individual palettes by artwork identity. AppWideNowPlayingTheme guards paused-palette retention by song ID. ExternalMediaStateHolder's cached playback file and LibraryActionRow's last-item tint are unrelated. The existing SheetThemeStateTest explicitly expects previous-palette reuse for pending artwork. A candidate change is to remove cross-track retention, return the violet-derived scheme for unresolved artwork in album-art mode, preserve the user-theme branch and accept a matching async result when available. Update the corresponding test if confirmed.

Reproduction pending. ADB currently reports only Samsung SM-M336BU on Android 16 with the debug app installed. Its MediaStore title query returned no Classique match. The OnePlus CPH2707 used for the recorded amber → teal → Classique sequence is absent. The prior screenshots establish the visible defect but do not establish the runtime branch. No source changes or new pass results.

Samsung reproduction before edits: Android 16 SM-M336BU, temporary local tracks Amber → Teal → Blank → pause. At mini-player pixel (640,1900) the three screenshots samsung-before-{amber,teal,blank}.png measured #723338, #00504A and #00504A. The sheet resolver accepts a retained palette for an unresolved nonempty URI without checking ownership, bypassing fallback. For truly empty URIs it uses the ambient scheme instead of explicitly selecting the artwork fallback. Remove the redundant sheet cache; select a matching active palette or the existing violet-derived scheme, leaving the system-preference branch independent. The animation consumes this resolved target. Landscape Home uses the rail and places the sheet above an otherwise full-height navigation viewport; individual list end padding cannot prevent a control drawing behind the dock. Original rotation setting was lock 0.

## Gate 0.5 fixes

- SheetThemeState.kt selects the current URI-matched palette or the existing HCT scheme derived from #7C5CFF. The sheet no longer retags a previous palette on song changes. System Dynamic continues to select the ambient scheme. Both sheet sizes consume one animated target.
- SheetThemeStateTest.kt now expects the fallback for unresolved artwork.
- MainActivity.kt reserves the collapsed dock height and its bottom clearance in the rail layout's navigation viewport. Sheet dimensions are unchanged.

## Gate 0.5 verification

Both debug builds passed. The combined build installed and launched on SM-M336BU running Android 16. Screenshots are under docs/verification/.

B **PASS**. Pixel (640,1900) in samsung-after-amber.png was #6E390D, teal was #00504A, blank was #483F77 and blank-paused remained #483F77. Returning to amber restored #6E390D, then blank again returned to #483F77. The container is a tonal role derived from violet. System Dynamic produced #483F77 for both amber and blank (samsung-system-Amber.png and samsung-system-Blank.png). Restored Album Art and removed the three temporary tracks.

E **FAIL on landscape visual verification**. The Home Shuffle accessibility bounds now end at y=855 above the sheet starting at y=878, but samsung-land-Home.png still shows the control partially visible in the default viewport. The rightmost player control also extends beneath Samsung's side system navigation strip. Library, Search, Settings and album detail captures are samsung-land-*.png. This device has a side navigation strip in landscape. This historical finding was subsequently deferred by the portrait-only scope decision below. No matching PixelMusic entry in the sampled Android crash buffer. Returned rotation to its original lock 0. A and D remain partial and deferred. Gate 1 was not started.

## Scope decisions

2026-12-04. Supported redesign scope is portrait with gesture or three-button system navigation. Exclude landscape layouts, side rails and two-pane adaptations from all gates. The historical landscape observations are closed by this decision.

## Gate 0.5 close-out

B passed on Samsung SM-M336BU, Android 16. See samsung-after-blank-paused.png and the recorded sequence above. The OnePlus Classique case was not rerun post-fix. E is deferred by product decision. A and D remain partial.

Portrait Library passed in both system navigation modes at 1080 × 2408. In three-button mode the mini-player ended at y=1997, the app navigation began at 2020 and all labels ended at 2220. In gesture mode these coordinates were 2090, 2113 and 2313. See verification/samsung-portrait-buttons.png and verification/samsung-portrait-gestures.png. The phone started in three-button mode and finished in gesture mode as requested. No inset or orientation change was needed in code.
## Gate 1 component audit

The ten Step 2 components use theme or dimension tokens and take Modifier as their first optional parameter. A source search before changing signatures found no external calls to the editorial functions. All ten appear in the shared light, dark and 200% preview fixture.

| Component | Interaction, semantics and state | Touch target |
|---|---|---|
| AlbumArt | Caller supplies artwork, title, placeholder seed and crossfade choice. The shared loader describes the artwork and handles failed loads. | Display only |
| MediaRow | Button role, click label, selected semantics, optional long press and trailing content. Caller owns playing state. | Artwork and padding establish at least 48 dp |
| MediaCard | Button role and title label. Caller supplies metadata, aspect ratio and click action. | 48 dp minimum |
| SectionHeader | Heading semantics and optional labeled action. | Material text button |
| PlayPauseButton | State and action come from caller. Icon label follows state. Press animation scales the glyph. | Minimum 48 dp |
| SeekBar | Labeled Material slider with adjustable progress semantics, caller-owned position and seek callback. | Sized for accessible adjustment |
| EmptyState | Accessible title and message, decorative icon, optional caller-provided action. | Supplied action owns its target |
| GradientScrim | Decorative gradient from the supplied or ambient artwork color. | Display only |
| MiniPlayer | Caller supplies artwork, title, artist, playing state, progress, seed and actions. Labeled expand, playback and next controls. | Material icon buttons and expandable row |
| LoadingShimmer | Animated highlight and localized loading description. | Display only |

Replaced EditorialComponents.kt with EditorialMedia.kt, EditorialPlayback.kt and EditorialFeedback.kt. Added ComponentPreviews.kt. Updated EditorialTokens.kt, OptimizedAlbumArt.kt and strings_components.xml. The shared artwork loader preserves the crossfade default for existing callers and allows the editorial artwork surface to show through placeholders.

The original literal sizes were 48 dp for artwork and the empty icon, 72/32 dp for the playback button and glyph, 40 dp for mini artwork, 2 dp for progress, and 96 dp inside the reused placeholder. A repeat search found zero dp, sp or hexadecimal Color literals in the audited files. The wider components directory still has matches in 83 legacy files outside the ten Step 2 components. The legacy color audit remains deferred.

## Gate 1 verification

Final :app:assembleDebug passed. Installed the arm64 debug APK on Samsung SM-M336BU (Android 16). Compose tooling opened the gallery directly through PreviewActivity without an app navigation route. All ten components rendered in portrait. At 200% font scale the gallery scrolled to the entire empty-state message, with no observed overlap, inaccessible content or crash. The slider initially exposed 124 px of accessibility height. Giving its thumb a minimum-height container increased the final SeekBar bounds to [17,1678][1063,1813], exactly 135 px (48 dp at 450 dpi). The two mini-player buttons also measured 135 × 135 px.

Gallery screenshots under verification/gate1/ are light.png, dark.png, large-top.png and large-bottom.png. The phone finished at its original 1.0 font scale and automatic night mode, with gesture navigation selected and the regular PixelMusic activity launched. Gate 1 ends here.

## Gate 2 shell + mini-player

### Step 2A navigation shell

PixelMusicShell.kt owns the existing AppNavigation host, drawer, player overlay and portrait inset calculations. MainActivity retains its original controller, launch preference and pending-intent handling. PlayerInternalNavigationBar.kt uses Material 3 tabs. The manifest already opts into predictive back. The existing expanded player registers PlayerSheetPredictiveBackHandler.

### Route reachability

Source entry points as of Gate 2. A denotes a top-level or direct entry. B denotes an entry through a secondary screen. Account, media and bookmark entries depend on available data.

| Screen | Class | Entry point |
|---|---|---|
| Player (added in Step 2B) | A | Tap or swipe up on the mini-player. Existing full-player content and queue. |
| Home | A | shell tab and drawer |
| Search | A | shell tab |
| Library | A | shell tab |
| Settings | A | shell tab, top bars and drawer |
| Accounts | A | Settings account row or search |
| SettingsCategory | A | Settings category list or search |
| PaletteStyle | B | Appearance category |
| Experimental | B | settings category |
| NavBarCrRad | B | Appearance category |
| PlaylistDetail | A | Library or Search playlist |
| DailyMixScreen | A | Home mix card |
| RecentlyPlayed | A | Home history |
| Stats | A | Home stats |
| Duplicates | B | Music Management |
| GenreDetail | A | Library or Search genre |
| DJSpace | C | HomeOptionsBottomSheet has a navigation callback, but Home never sets showOptionsBottomSheet to true. |
| AlbumDetail | A | Library or Search album |
| ArtistDetail | A | Library or Search artist |
| EditTransition | B | playlist detail, transition editor |
| About | A | Settings About |
| EasterEgg | B | About screen |
| ArtistSettings | B | Music Management |
| DelimiterConfig | B | Artist settings |
| WordDelimiterConfig | B | Artist settings |
| Equalizer | A | drawer or Settings |
| DeviceCapabilities | A | Settings or settings search |
| NavidromeDashboard | A | Home cloud shortcut or Accounts (server-dependent) |
| JellyfinDashboard | A | Home cloud shortcut or Accounts (server-dependent) |
| CloudDownloads | A | Settings or settings search |
| AudioBookmarks | A | Library bookmarks |
| AudioBookmarkFolder | B | bookmark list, requires a bookmarked song |

DJSpace has no live UI entry. Folders and lyrics use existing nested UI rather than separate Screen declarations.

Legacy-color inventory (source matches for literal hex Color or Material 2 MaterialTheme in presentation/screens). No visual restyle was applied to these screens. AccountsScreen, SettingsScreen.

### Step 2A device checks

The Step 2A debug build installed and launched on the SM-M336BU (Android 16). Home, Library, Search and Settings switched through the four-tab bar. Appearance opened from Settings and Back returned. The shell preserves the launch-tab preference and the existing NavController used by intent handlers. The prior portrait inset calculation and spacer were reused. Captures are in verification/gate2, including 2a-home.png, 2a-search.png, 2a-settings.png and 2a-buttons.png. The final settled Library inset pair is 2c-buttons.png and 2c-gestures.png.

The Samsung walkthrough also opened Daily Mix, Recently Played, Stats, Genre Detail, Album Detail, Artist Detail, Audio Bookmarks, Accounts, Music Management and Appearance categories, Palette Style, navigation corner radius, developer/Experimental settings, Duplicates, Artist Settings, both delimiter editors, Equalizer, Device Capabilities, Downloads, About and the Easter Egg. Secondary Back returned through the launching UI. Both server connection forms opened.

Five registered destinations have source-verified entry points whose prerequisites were absent on this device. PlaylistDetail and EditTransition require a playlist, AudioBookmarkFolder requires a saved bookmark, and the Navidrome and Jellyfin dashboards require linked accounts. The device had zero playlists, bookmarks and linked accounts. Automatic approval review rejected saving a temporary playlist for the walkthrough. These five are unverified on hardware. DJSpace is the separate orphan recorded above.

### Step 2B mini-player

The debug build passed and ran on Samsung. ShellMiniPlayer.kt collects stablePlayerState, currentPlaybackPosition, playerThemePreference, activePlayerColorSchemePair and currentThemedAlbumArtUri with lifecycle awareness. The current song controls dock visibility. EditorialPlayback.kt accepts the resolved container color and optional previous action. playPause(), previousSong() and nextSong() are existing PlayerViewModel methods. No playback API was missing. A tap or upward drag opens Screen.Player through AppNavigation.kt; that destination renders UnifiedPlayerSheetV2 and its existing full player, lyrics and queue. A downward drag hides the dock for the session. Its gesture handler occupies the dock only.

Played a local Library song, paused, advanced to a different title, and opened Now Playing by swiping up. Swiping down from the dock hid it; relaunch restored it. On a track with a placeholder the dock measured #483F77 in album-art mode (2b-no-art.png) and #23232E in System Dynamic (2b-system.png). Restored Album Art. 2b-player.png shows the functional player. ShellPlayerEvents.kt keeps the existing permission result launchers and toast collectors active throughout the app.

### Step 2C predictive back and final verification

The first return from the player left the tabs translated off-screen. PixelMusicShell.kt now derives tab visibility from the current route, waits for the existing sheet to collapse, and preserves the caller's back stack. The final :app:assembleDebug passed and the arm64 APK installed. A right-edge system back swipe from Now Playing returned to Library with all four tab labels and the dock visible (2c-player.png and 2c-edge-back.png). Library, Search and Settings each returned to the configured Home start destination on Back. Now Playing remained open during the reverse-portrait rotation check. The original upright portrait rotation setting was restored.

At x=560 on the 1080 × 2408 captures the gap between dock and app navigation was 23 px in both modes: y=1997–2019 on three-button navigation and y=2090–2112 on gesture navigation. All four labels were visible. Final device state: gesture navigation, font scale 1.0, automatic system night mode, original Album Art player preference, rotation lock 0, PixelMusic open.

SettingsScreen.kt received bottom content padding for its new top-level bar. Its custom category palettes remain on the legacy inventory because swapping those themed pairs would change their visual meaning. MainRootRoutes.kt reflects the four-tab order. The selected Search and Settings vector assets are shell_search_filled.xml and shell_settings_filled.xml.

Outstanding verification is tracked under [Open items](#open-items).

## Gate 3 Now Playing

### Step 3A — portrait layout

The portrait player uses NowPlayingHero.kt from FullPlayerContent.kt. The existing full player route still owns collapse, the back stack, and its dialogs. The shell hides its tabs and dock while the route is open. The full-bleed background uses a Coil-cached, downsampled and filtered artwork thumbnail with increased saturation. The foreground artwork is square with 28 dp corners. A static violet-to-black gradient is visible when the request has no result. EditorialGradientScrim gained a color-stop list. Artwork, play/pause and seek reuse the Gate 1 components.

The 3A debug build installed on the Samsung SM-M336BU. Opened and closed the hero with local tracks 1672149437193 and Kumkumala. See verification/gate3/3a-no-art.png and verification/gate3/3a-art.png. No new playback behavior was connected in this stage.

### Step 3B — control audit and wiring

| Control | Existing interface | Result |
|---|---|---|
| Play/pause | PlayerViewModel.playPause and StablePlayerState.isPlaying | Wired |
| Previous and next | previousSong and nextSong | Wired |
| Seek, elapsed and remaining | seekTo, currentPlaybackPosition and the existing duration provider | Wired. Local thumb position during drag, commit on release, haptic feedback at tenths and release. |
| Shuffle | toggleShuffle and existing shuffle-enabled provider | Wired |
| Repeat | cycleRepeatMode and existing repeat-mode provider | Wired |
| Favorite | toggleFavorite and existing favorite provider | Wired |
| Artist / album | triggerArtistNavigationFromPlayer and triggerAlbumNavigationFromPlayer | Wired, including the existing multi-artist picker |
| Equalizer | Existing Screen.Equalizer and shell NavController | Wired through the overflow menu |
| Bookmark | Existing AddBookmarkDialog and its AudioBookmarksViewModel callback | Preserved in overflow |
| Manage queue | Existing queue sheet action and queueFlow | Preserved in overflow |
| Lyrics | Existing LyricsSheet, playback state, lyric lookup and import callbacks | Entry point verified separately in Step 3D |

The debug build installed and ran. Pause/play changed the transport icon. Next from Kumkumala selected Paathashalaloo, updating artist, cover and duration; Previous restored Kumkumala. A drag changed its time to 2:27 elapsed and 2:10 remaining. Exercised two shuffle taps and a full three-mode repeat cycle. Tapping Sid Sriram opened artist detail. The overflow exposed album detail, bookmark, equalizer and queue management. Favorite wiring was checked in source; no favorite or bookmark was written as test data. See verification/gate3/3b-wired.png.

The no-art → Kumkumala transition settled on the real cover and warm background while the route stayed open (3b-live-cover.png). The shared sheet theme accepts the active palette only for the matching artwork URI. Coil replaces the static fallback when its background request succeeds. This confirms convergence with local artwork; a deliberately slow network fetch was not simulated. With System Dynamic selected, background samples at x=16 and y=210, 1300 and 2150 all measured #23232E (3b-neutral.png). Album Art was restored.

### Step 3C — gestures and reduced motion

The 3C debug build installed and ran. On the square cover, a left swipe advanced from Kumkumala to Paathashalaloo and a right swipe returned. A 45 px drag kept the current track. Dragging the slider changed the time to 2:51 without skipping. A downward swipe collapsed to the previous destination. Set animator_duration_scale from 1.0 to 0, opened and collapsed the player, then restored 1.0. See verification/gate3/3c-reduced.png.

PlayerMotion.kt observes the system setting. The player route uses short scale/fade transitions in normal motion and no transitions at zero scale. The portrait sheet snaps to its route endpoint. No shared-element transition was added. The version catalog declares animation 1.11.4 and Compose BOM 2026.06.01. Gradle dependencyInsight resolved animation-android 1.12.0-beta01 for debugRuntimeClasspath. Inspection of that AAR confirmed SharedTransitionLayout is present.

### Step 3D — queue and lyrics

The Queue action opens HeroQueueSheet.kt, a read-only list backed by the existing lifecycle-collected queueFlow. It shows artwork, titles, artists and the current item. The overflow retains the original queue management surface. Lyrics opens the existing LyricsSheet.kt with its search, import, timing and playback callbacks. The Samsung track had no local lyrics. The first run exposed a second dialog over the modal drag handle. FetchLyricsDialog.kt now allows its existing search/import content to render within the lyrics sheet. No placeholder was introduced.

The final debug APK built and installed. The original Manage queue surface showed 39 upcoming tracks and reorder actions; Equalizer opened its preset and frequency controls. An edge back gesture returned to the four-tab shell with playback paused and PixelMusic in the foreground. The read-only queue showed real local songs. Lyrics showed the genuine missing-lyrics search and import prompt. In both gesture and three-button mode, each sheet dismissed by dragging the handle and by Back, returning to the hero. The gesture-mode screenshots are 3d-queue.png and 3d-lyrics.png. The three-button captures are 3d-buttons.png, 3d-queue-buttons.png and 3d-lyrics-buttons.png. The hero's bottom actions and modal handles were visible. The final build also passed a downward collapse after the shell's legacy vertical recognizer was disabled on the expanded portrait hero. The slider's bounds are excluded from the hero's collapse gesture.

Files changed across Gate 3: NowPlayingHero.kt, FullPlayerContent.kt, HeroQueueSheet.kt, UnifiedPlayerSheetLayers.kt, UnifiedPlayerSheetV2.kt, EditorialPlayback.kt, EditorialFeedback.kt, LyricsSheet.kt, FetchLyricsDialog.kt, PlayerMotion.kt, PixelMusicShell.kt, AppNavigation.kt and strings_components.xml. Playback contracts, repositories, playback service and dependencies were preserved.

Outstanding verification is tracked under [Open items](#open-items).

## Gate 4 screens

Samsung SM-M336BU, Android 16, debug ARM64 build. Each sub-step passed `:app:assembleDebug` and ran on this phone. Screenshots below are in [verification/gate4](verification/gate4/).

### 4A · Home

Home uses a single vertical LazyColumn with a local-time greeting, recent album cards, a 2:1 Daily Mix hero, five recent tracks and Favorites. Jump back in derives albums from observed listening history. The existing history does not identify recently opened playlists. Favorites observes the existing favorite IDs. Configured servers link to their dashboards. Navidrome exposes a last-sync time. Jellyfin exposes its connection state.

On device, recent albums, mix, history and stats contained data. Favorites showed its empty state. Neither server was configured. Shuffle started a track through the existing library/mix playback paths. The Home hero starts the mix or opens its full screen. Verified all three See all destinations on the phone: Albums, Songs and Favorites. Listening history, the expandable song collage and mix preview, stats, settings, streaming, debug and changelog actions remain accessible.

Evidence includes `4a-home.png`, `4a-history.png`, `4a-favorites.png` and `4a-buttons.png`.

### 4B · Library

Material 3 PrimaryScrollableTabRow is available in the pinned build. The Samsung's tab order is Songs, Albums, Artists, Playlists, Folders, Favorites and Genres. The first six retain their saved keys, ordering, pager and reorder flow. Genres reads the existing genres flow. The pinned search field opens the existing Search destination.

Songs uses the editorial row, paged stable keys and its existing fast-scroll label provider. Albums uses an adaptive 160 dp grid or the existing list. Its Material segmented control uses the existing persistent layout preference. The control uses rememberSaveable and the persistent preference. Switching tabs and rotating the display to 2408 × 1080 and back to portrait retained List. Grid was restored. Artists use circular 96 dp artwork. Playlists use first-track artwork and track count. Selection, folder breadcrumbs, current-track location, shuffle, import and bookmarks retain their existing callbacks. The More menu opens the existing sort sheet or cycles the storage scope on supported tabs. There was no duplicate finder in the Library UI.

Songs, Albums, Artists, Folders and Genres had data. Playlists and Favorites were empty. Create playlist opened the existing Manual / Describe it chooser. Dismissed without creating a playlist. Verified navigation from the search field and all seven tabs. The final APK uses the shell’s top-level navigation helper for Home → Library and Library → Search. On the Samsung, Home → Albums → Search → Home and Library → Search → album detail → back → Home both returned to the greeting.

Evidence includes `4b-songs.png`, `4b-albums.png`, `4b-artists.png`, `4b-playlists.png`, `4b-folders.png`, `4b-liked.png`, `4b-genres.png` and `4b-buttons.png`.

### 4C · Collection details

Album, artist, playlist, genre and folder details share the artwork layer with a blurred backdrop, editorial scrim and foreground art. Album, artist and genre retain their existing collapsing toolbars. Playlist uses its Material LargeFlexibleTopAppBar with scroll behavior. Folders retain the pinned Library breadcrumb as the in-list header scrolls away. Artist images are circular. Existing download, artist image editing, genre tools and playlist editing/drag handles are preserved.

Play and Shuffle use existing playback methods, including the playlist ID for playlist queues and the existing folder playback callback. “Favorite tracks” calls likeSelectedSongs for the displayed songs. Collection options calls addSelectedToQueue. The model exposes track numbers and a current-song ID, which drive numbering, the highlighted row and equalizer icon. Song exposes no explicit-content field. The editable playlist keeps its original rows in reorder/remove mode. No playback contract was missing.

| Detail | Device result | Screenshot |
| --- | --- | --- |
| Album | Brahmastra Telugu opened with its three tracks and album art | `4c-albums.png` |
| Artist | Anirudh Ravinchander opened with a nested album section and one track | `4c-artists.png` |
| Folder | Download opened with seven direct tracks and a child folder | `4c-folders.png` |
| Genre | Telugu opened with tracks grouped by artist and album | `4c-genres.png` |
| Playlist | Wired, data-unverified. The Library empty state and creation chooser were verified | `4b-playlists.png` |

### 4D · Search

The Material 3 SearchBar expands with its results on focus. A blank query retains genre browsing and shows existing search history as chips. Song, album, artist and playlist filters call updateSearchFilter. The All filter previews five items per group and See all selects that group's existing filter. The filtered list shows the results returned by searchAll. Its contract has no page token. The results list uses the IME bottom inset in density-independent units.

Searching for “a” returned both Songs and Albums. See all switched to the Songs filter. A Brahmastra search showed the album above the Samsung keyboard and tapping it opened the three-track detail. Its history chip restored the query. A query with no match showed the editorial empty state. Evidence includes `4d-results.png`, `4d-empty.png` and `4d-grouped.png`.

### 4E · Daily Mix

The dated hero uses the existing matching first-track palette when available and the violet fallback otherwise. Play all calls playSongs with the first song and full mix. Shuffle, track options and removal keep their existing handlers. Refresh mix calls forceUpdateDailyMix. The UI uses the existing library-loading signal for the shimmer and provides an empty state with refresh. The mix holder exposes a track list and no independent generation-in-progress flag.

Home opened the populated mix, Play all started the first displayed song, and pausing returned the mini-player to Play. Refresh was exercised with a populated list. Regeneration can produce the same songs. The empty and loading branches were checked in source. Evidence includes `4e-mix.png`, `4e-refresh.png` and `4e-buttons.png`.

Outstanding verification is tracked under [Open items](#open-items).

## Gate 5 · Feature surfaces (closed)

### 5A · Lyrics

The existing player lyrics sheet has partially expanded and full-height drag anchors. Album Art mode uses the active artwork palette with a violet fallback. System Dynamic uses the same neutral surface token as the player. Synced lyrics keep timed highlighting, spring auto-scroll, translation, romanization and offset-adjusted tap-to-seek. Static lyrics use centered body text with 1.6 line spacing by default and honor a saved alignment. Existing offset controls call setLyricsSyncOffset. Source attribution uses Lyrics.areFromRemote. The player exposes local/online provenance and no persistent lyric-font-size control. The existing search, picker, manual search, import, save and immersive controls remain reachable.

Samsung verification covered the missing-lyrics state on Impact Moderato and a local plain-lyrics track, Bestringtones.net - Ringtone download. Its embedded USLT tag supplied the text; the sheet showed Local lyrics and Static. A read-only scan of the first 256 KiB of 47 public audio files found that lyric tag. No synced fixture was identified. Synced rendering and seek are source-verified. Back and swipe dismissal were exercised in both navigation modes. Evidence in [gate5](verification/gate5/) includes 5a-partial.png, 5a-expanded.png, 5a-local-track.png and 5a-buttons.png.

### 5B · Settings and diagnostics

The root sections reuse the existing category, account, download, equalizer, backup, device and developer destinations. Search and deep-link highlight keys retain their existing targets. Material ListItem supplies the standard preference rows. Subsections group their controls on a tonal surface. Advanced contains the existing Behavior category for cross-cutting gestures and haptics. Device capabilities keeps its report, storage, decoder, playback and diagnostic cards, with monospace readouts. The two login activities keep their original fields, progress indicator, validation, library selection and completion callbacks. Tonal banners use the existing login states. Successful authentication still returns to the caller.

Settings source inventory from SettingsRegistry and SettingsCategoryScreen, grouped by destination. Labels include subsection names where the source supplies them.

| Section or existing destination | Preferences and controls |
| --- | --- |
| Appearance | App Language, App Theme, Use now playing colors across the app, Use Smooth Corners, Player Theme, Show player file info, Album Art Palette Style, Carousel Style, Collage Pattern, Auto-Rotate Patterns, NavBar Style, Compact mode, NavBar Corner Radius, Immersive Lyrics, Default Tab, Library Navigation, Global Theme, Now Playing, Home Collage, Navigation Bar, Lyrics Screen, App Navigation |
| Playback | Keep playing after closing, Keep screen awake while playing, Enable ReplayGain, Resume when headphones reconnect, Crossfade, Smart crossfade, Playback speed, Audio output mode, Persistent Shuffle, Show queue history, Background Playback, Volume Normalization (ReplayGain), Headphones, Queue and Transitions |
| Playback · Equalizer | Equalizer |
| Library | Excluded Directories, Artists, Minimum Song Duration, Minimum Tracks per Album, Album Art Cache Limit, Refresh Library, Automatic M3U sync, Sync playlists now, Auto-scan .lrc files, Find duplicate tracks, Online lyrics from LRCLIB, Artist artwork from Deezer, Lyrics Source Priority, Reset Imported Lyrics, Accounts, Downloads, ListenBrainz, Library Structure, Filtering, Sync and Scanning, Playlist synchronization, Optional online services, Lyrics Management |
| Data | Export Backup, Import Backup, Create Backup, Restore Backup |
| About and diagnostics · Device capabilities | Device Capabilities, Advanced performance diagnostics |
| About and diagnostics · Developer options | Experimental, Force Daily Mix Regeneration, Force Stats Regeneration, Force Album Palette Regeneration, Test Setup Flow, Trigger Test Crash, Experiments, Maintenance, Diagnostics |
| About and diagnostics · About | About PixelMusic, Application |
| Advanced · Behavior | Back gesture controls folders, Tap background closes player, Haptic feedback, Folders, Player Gestures, Haptics |
| Library · Downloads | Cloud download management through its existing route |
| Integrations · Accounts | Subsonic/Navidrome, Jellyfin and ListenBrainz, with existing connect and account management flows |

Device checks covered Dark → Light → Dark, Album Art → System Dynamic → Album Art, Keep screen awake while playing off → on → off, and Auto-scan .lrc files off → on → off. The Samsung opened the Subsonic/Navidrome and Jellyfin forms without credentials. Authenticated success and server error rendering remain source-verified. Diagnostics reported 16 formats, 8 hardware decoders and 43 local songs. Back returned from subsections to Settings and from Settings to Home. Preference reachability was mapped in source; four settings were exercised on-device. Screenshots include 5b-appearance.png, 5b-playback.png, 5b-library.png, 5b-integrations.png, 5b-navidrome.png, 5b-jellyfin.png, 5b-data.png, 5b-diagnostics.png and 5b-advanced.png.

### 5C · Stats

The calendar-week decision uses the existing StatsViewModel summary. The weekly card draws each supplied TimelineEntry.totalDurationMs with Compose Canvas, scaled against the largest daily value. Its title is **This week**, and its labels come from the Monday–Sunday buckets. On this device the interval was 30 November–6 December 2026. The weekly card appears only for the week selection. Other selections keep the existing timeline and its range-specific labels, metrics and filters.

Listening time uses displayMedium. The ranked artist, album and song cards use read-only editorial media rows. They keep the order, duration, artwork and counts supplied by the summary. The full tracks-in-range list and its expansion control are still available. Each redesigned card has an empty state. Listening Stats also opens from Settings under About and diagnostics.

On the Samsung, the week initially showed 7 minutes and 28 plays. The chart showed Mon through Sun and all three rankings had entries, including Sis Sriram, Ori Devuda and library tracks. No redesigned Stats card was empty in the tested week. Playback tests can increase these totals. Screenshots are in [verification/gate5](verification/gate5/): 5c-week.png, 5c-artists.png, 5c-albums.png and 5c-songs.png.

### 5D · Launcher widgets

The adaptive PixelPlayer widget and the fixed 4×1 bar, 4×2 controls and 2×2 grid share the editorial 24 dp outer radius and the widget palette. Each observes the existing player theme preference. Album Art mode takes its accent from PlayerInfo.themeColors, with violet available while artwork colors are missing. The neutral palette uses launcher day/night surface tokens. Changing the player theme requests a redraw through the existing WidgetUpdateReceiver. Transport buttons still use PlayerControlActionCallback and the existing MusicService actions.

Placed the 4×1 bar on the Samsung launcher. Its first view showed the placeholder until a playback snapshot arrived. The widget then showed Kumkumala, switched Play to Pause, advanced to Deva Deva, and paused again. Switching to System Dynamic while paused kept the cover and title and changed the sampled background from #FCEAE7 to #F1EFF7. After restoring Album Art and selecting a different album, the widget displayed the new track and its different cover. The 4×1 instance remains on the launcher. Screenshots: 5d-widget-playing.png, 5d-widget-album.png, 5d-widget-neutral.png and 5d-widget-new-art.png. The other three providers were build-checked.

### 5E · Regression sweep

Samsung SM-M336BU, Android 16, ARM64 debug build. Home opened, all seven Library tabs rendered, and Albums opened the Brahmastra Telugu detail with three tracks. Songs, Albums, Artists, Genres and Folders contained data. Playlists and Favorites showed their existing empty states. Search found the local album. Back dismissed the IME, collapsed expanded Search, then returned to Home.

The final APK also passed a change from Week to Date to Today and back. The weekly chart disappeared on Today and returned for Week to Date. Stats → Back returned to the Settings group that opened it; Settings → Back returned to Home. Now Playing opened from the mini-player. Lyrics displayed the local text, Back returned to Now Playing, and collapsing the player returned to Home. Synced lyrics remain source-verified, device-unverified.

The final :app:assembleDebug build passed and was installed. In three-button portrait navigation the weekly Stats card rendered with all seven day labels, and both Back transitions passed (5e-stats-buttons.png). Restored gesture navigation (2), font scale 1.0, automatic system night mode, dark app theme and Album Art player mode. The final foreground screen was Home with playback paused.

## Gate 6A Daily Mix decision

Home’s empty-mix Refresh and both Refresh mix buttons on the detail screen announce **Refreshing mix** on user activation. The UI observes the result list and library-loading flag. It has no generation-completion event. The stored timestamp is written after scheduling the job. An unchanged list or an empty result can produce no observable transition. The visual loading behavior stays tied to its existing input. No completion message or new spinner was added.

## Gate 6A presentation fixes

| Finding | Implementation | Samsung SM-M336BU, Android 16 |
| --- | --- | --- |
| 4×1 widget transport | Kept previous, play/pause and next. Reduced outer padding. The first 48 dp build rendered at 112–113 px in One UI Home. The final RemoteViews request is 60 dp. | **FIXED + DEVICE-VERIFIED.** With layout bounds on, each clickable container measured 141 × 141 px, **50.1 × 50.1 dp** at 450 dpi. Play and Pause changed the state/action label, and Next changed the track. The screenshot shows the widget at 200%. |
| Lyrics offsets | Removed the 52 dp fixed row height and the child fill-height constraint. Buttons have a 48 dp minimum and the row can grow. | **FIXED + DEVICE-VERIFIED** in a mounted Compose instrumentation test on the physical phone, using the sheet’s 16 dp horizontal margins. See measurements below. Verification with a playing synced track remains deferred. |
| Playing/paused | Hero and mini-player expose a state description on the button alongside its action. The Glance transport combines the localized action and state in its label. | **FIXED + REPORTED** for speech. The on-device assertion read Paused with Play and Playing with Pause. TalkBack was enabled and its Samsung tutorial appeared. The user heard audio but could not identify the words. Exact spoken wording remains unverified. |

With the physical display at 450 dpi, the five offset targets measured **60.1, 60.4, 78.6, 60.4 and 60.4 dp wide**, each **48.0 dp high**, at both 1.0 and 2.0. The middle target resets the offset. The regression test mounts the production composable without inserting songs or lyrics into the library. [200% offset control capture](verification/gate6/lyrics-offsets-200.png)

## Gate 6 accessibility

Evidence includes source inspection, the Android accessibility hierarchy, keyboard probes, rendered screenshots and on-device Compose assertions. P = PASS for the inspected path, F = VIOLATIONS-FIXED, R = REPORTED (unverified or partial), — = NOT-APPLICABLE. **Order** covers row grouping and traversal. **Focus** covers keyboard traversal and dismissal. R does not imply a reproduced defect. Device coverage excludes the seeded states already listed below.

| Screen | Icon descriptions | Targets | Contrast | Order | State | Focus | Live updates | Motion |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Home | F | R | P | F | P | R | F | R |
| Daily Mix | F | R | R | R | P | R | F | R |
| Library · Songs | F | R | R | F | P | R | R | R |
| Library · Albums | F | R | P | F | P | R | — | R |
| Library · Artists | F | R | P | F | P | R | — | R |
| Library · Playlists (empty) | P | R | P | P | P | R | — | R |
| Library · Folders | R | R | P | R | P | R | — | R |
| Library · Favorites (empty) | P | R | P | P | P | R | — | R |
| Library · Genres | P | R | P | P | P | R | — | R |
| Search | F | F | R | R | P | R | R | R |
| Album detail | F | R | R | F | P | R | — | R |
| Artist detail | F | R | R | F | P | R | — | R |
| Genre detail | F | R | R | F | P | R | — | R |
| Folder detail | R | R | R | F | P | R | — | R |
| Mini-player | F | P | F | F | F | R | F | R |
| Now Playing | F | P | F | R | F | F | F | P |
| Lyrics | P | F | F | R | P | R | F | R |
| Queue sheet | F | — | P | F | P | F | R | R |
| Settings root | R | P | P | P | — | R | — | P |
| Appearance, Playback, Music Management, Behavior | R | F | P | F | F | R | R | P |
| Equalizer, Backup & Restore, Developer Options, About | R | R | R | R | R | R | R | R |
| Accounts and Downloads | R | R | R | R | R | R | R | R |
| Listening Stats | P | R | P | F | P | R | R | R |
| Device Capabilities / Diagnostics | P | R | R | R | — | R | — | R |
| Subsonic / Navidrome setup | F | R | P | P | P | R | R | R |
| Jellyfin setup | F | R | P | P | P | R | R | R |
| Launcher 4×1 | F | F | R | R | F | R | R | — |

Shared editorial artwork is decorative where adjacent text names the item. Media rows group song metadata. The Settings preference row owns the switch action, label and checked state. The queue groups the current-item state with its track. The mini-player announces track metadata politely and the hero title uses a polite live region when the song changes. Its passive strip draws progress without creating a focus stop or expanding into the transport buttons. The lyrics loader uses a polite live region. Stats day labels include each bar’s duration. Search result transport buttons now request 48 dp. Album and artist headers gain space for large subtitles, and server form toolbars ellipsize long headings. Auth forms retain the existing error snackbar and success toast; seeded authentication and announcement timing remain open.

The recent-track overflow now announces More options. Settings chevrons are decorative. After the passive progress strip stopped reserving accessibility bounds, the Samsung measured the mini-player transport at **48 × 48 dp**, up from **48 × 38 dp**. The hero’s secondary buttons measured 135 × 135 px (48 dp). The primary playback button measured 203 × 203 px (72.2 dp). The seek control exposes a labeled Material slider with a normalized range. The album backdrop now uses at least a 66% black scrim behind white text. Lyrics use an opaque, lightly tinted surface. Mini-player text and icons use the foreground role for the displayed container.

Runtime spot checks also found a 48 × 48 dp Search clear button, a 48 × 48 dp album-result Play action, 48 dp-high Library tabs and a 48 × 48 dp Queue handle. The measured Settings rows were at least 72 dp high, with the entire row owning its action. First Tab entered the toolbar on Home and Library, Back on collection details, and Clear on a populated search. These focus samples cover the first keyboard stop. Narrated traversal and focus restoration across every dialog remain reported. The player keyboard probe reached Collapse, Favorite, More options, artist, seek, shuffle and previous in sequence. A subsequent keyboard-only test opened Queue and Lyrics with Enter. Tab entered the queue handle, and Back restored focus to Queue and Lyrics respectively. Earlier the Queue dismissal selected Collapse player. With animator duration zero, the exercise opened and dismissed the player, Lyrics prompt and Settings section. The lyrics artwork loop, per-frame lyric interpolation and shimmer now explicitly honor reduced motion.

The device instrumentation test generated both app palettes from the fallback seed #7C5CFF and used their rendered sRGB role values. Ratios use relative luminance.

| Role | Light foreground / background | Ratio | Dark foreground / background | Ratio |
| --- | --- | ---: | --- | ---: |
| Body | #1A1A22 / #FFFFFF | 17.29 | #ECECF1 / #121218 | 15.85 |
| Supporting | #48454E / #FFFFFF | 9.39 | #A6A6B3 / #121218 | 7.75 |
| Error banner | #93000A / #FFDAD6 | 7.24 | #FFDAD6 / #93000A | 7.24 |
| Success banner / album player container | #483F77 / #E6DEFF | 7.22 | #E6DEFF / #483F77 | 7.22 |
| Highlighted lyric on tonal container | #605690 / #E6DEFF | 5.03 | #CABEFF / #483F77 | 5.47 |

All sampled pairs passed 4.5:1. Actual artwork images, per-service palettes and every possible generated seed were not exhaustively measured. Earlier lyrics fading reduced inactive text to 30% opacity; the new treatment retains at least 96% of the text layer opacity.

## Gate 6 font-scale 200%

The Samsung ran in portrait at system font scale 2.0. The final checks restored 1.0. Tap targets were measured on clickable containers. Icon paint bounds are smaller. Screenshots are in [verification/gate6](verification/gate6/). PASS denotes the visible state and exercised controls. It does not certify every string, authentication outcome or library dataset.

| Screen | Result | Evidence or limitation |
| --- | --- | --- |
| Home and mini-player | PASS | [Home](verification/gate6/home.png). Hero and card actions fit, transport remains reachable. |
| Daily Mix | PASS | [Mix](verification/gate6/daily-mix.png). Populated state. |
| Library · Songs, Albums, Artists, Playlists, Folders, Favorites, Genres | FIXED | [Library](verification/gate6/library.png). All seven tab captures document the initial sweep. The linked Library capture shows the corrected toolbar. The large title previously wrapped its final letter. The title now fits beside a labeled overflow icon. |
| Search | FIXED | [Browse](verification/gate6/search.png) and [results](verification/gate6/search-results.png). Clear and album-result Play each measured 48 × 48 dp. |
| Album, artist, genre and folder details | FIXED | [Album](verification/gate6/detail-ALBUMS.png), [artist](verification/gate6/detail-ARTISTS.png), [genre](verification/gate6/detail-Genres.png), [folder](verification/gate6/detail-FOLDERS.png). Actions wrap onto another line. |
| Now Playing | PASS | [Player](verification/gate6/player.png) and [three-button player](verification/gate6/three-button-player.png). Portrait scroll reaches the bottom actions. |
| Lyrics | FIXED | [Missing-lyrics prompt](verification/gate6/lyrics-actions.png). The prompt scrolls and the offset controls were measured separately. Full synced-lyrics playback remains outside this pass. |
| Queue | PASS | [Queue](verification/gate6/queue.png). Rows ellipsize and scroll. |
| Settings root and subsections | PASS | [Settings](verification/gate6/settings.png). Appearance, Playback, Music Management, Behavior, Data, Developer Options, About, Equalizer, Accounts and Downloads have individual captures. Subtitles wrap in standard preference rows. |
| Stats | FIXED | [Stats](verification/gate6/listening-stats.png). The longest day label determines chart cell width. Bars and labels scroll horizontally together when necessary. |
| Diagnostics | PASS | [Device capabilities](verification/gate6/diagnostics.png). Populated runtime report. |
| Subsonic / Navidrome and Jellyfin setup | PASS | [Subsonic](verification/gate6/subsonic-submit.png) and [Jellyfin](verification/gate6/jellyfin-submit.png). Forms scroll to credentials and Connect. |
| Launcher 4×1 | FIXED | [Widget](verification/gate6/widget-2.0.png). Both metadata lines and three transports fit. Longer metadata uses one line per field. |

## Gate 6 performance

Three force-stopped ARM64 debug launches on the Samsung produced ActivityTaskManager **Displayed** times of **2.951 s, 3.161 s and 3.176 s** (range 2.951–3.176 s). No comparable pre-redesign first-frame measurement was recorded. Startup was left unchanged.

| Area | Before | After and evidence |
| --- | --- | --- |
| Home and Library Songs | Home reads the scroll threshold through derivedStateOf. Albums, history and favorites have stable IDs. Songs uses paged IDs, placeholder keys and item content types. | Retained the existing list state and keys. The device library contained 43 tracks; very large collection behavior remains unmeasured. |
| Mini-player | The shell evaluated the progress fraction when constructing the whole player. | The shell passes a provider. The passive track reads it during drawing. |
| Player | HeroTimeline already read the supplied position independently of title, artist and artwork. | Retained that boundary. Now Playing loads one cached, small prefiltered Coil thumbnail. Collection headers now reuse that transformation, replacing a scrolling full-header blur modifier. |
| Synced lyrics | The entire list consumed interpolated time each frame, and each visible row received the changing position. Inactive lyric lines blurred while scrolling. | Time is retained as state. The list observes changes in the derived line index. Only the active word-timed row reads frame time. Inactive-line blur is static and enabled only while paused and stationary. Synced-track device coverage remains deferred. |
| Baseline profile | Generator journeys name startup, Home, Daily Mix, Stats, Settings, Library tabs/playback, Search, player sheet and queue. | Source coverage, not a newly generated profile. Legacy selectors need validation against redesigned menus. Lyrics, widget transport and the two setup forms warrant dedicated journeys. No profile-generation command was found in repository Markdown. |

A temporary Compose runtime tracer recorded component executions while scrolling down and back on the Samsung. The Home screen entry did not rerun on every frame; individual section/item lambdas ran one to three times as they entered view. The populated Songs run recorded six EnhancedSongListItem executions, with 43 tracks in the library. During a 3.2-second steady playback sample the hero timeline executed 12 times. The tracer saw zero executions of the Now Playing hero body or editorial artwork during that interval. In a separate 3.2-second mini-player-only sample, playback stayed active and the runtime tracer recorded 33 distinct function names. Neither ShellMiniPlayer, EditorialMiniPlayer nor EditorialAlbumArt executed during that window. These samples describe the tested debug build and scroll gestures.

Heap dumps were taken after GC in one process. The counts below come from HPROF instance records. PSS is the adjacent dumpsys meminfo sample. Full heaps stayed in local build output.

| Screen | HPROF bytes | Bitmap instances | MainActivity instances | Total PSS (KiB) |
| --- | ---: | ---: | ---: | ---: |
| Home | 54,193,675 | 18 | 1 | 318,554 |
| Library Songs after scrolling | 64,479,988 | 53 | 1 | 345,691 |
| Now Playing | 62,865,120 | 42 | 1 | 339,689 |

The bitmap count fell between Songs and Now Playing. The widget bitmap LRU is capped at 4 MiB. These three snapshots showed no obvious accumulating Activity or bitmap count. They do not establish a leak-free long-running session.

### Gate 6 closeout

Gate 6 closed with the REPORTED items in the audit. The final debug APK and Android test APK built successfully. Both accessibility instrumentation tests passed on the Samsung at 1.0 and 2.0 font scale. The existing lyrics and theme unit suites passed all 25 tests. At 200%, the expanded lyrics prompt scrolled to Search, Import and Cancel, and both server forms scrolled to Connect. Playback tests exercised real tracks and contributed to local listening history.

Final device checks found gesture navigation (2), font scale 1.0, animator duration 1.0, automatic system night mode, dark app theme and Album Art player mode. TalkBack and layout bounds were off. PixelMusic was in the foreground on Home with Play visible and playback paused.

## Seeded-data verification

Samsung SM-M336BU, Android 16, portrait. The pass used option (a), existing data only. No playlists, favorites, lyrics files or server configurations were created. Playing existing tracks can contribute to listening history.

| Check | Result | Device observation and evidence |
| --- | --- | --- |
| Playlist edit, drag reorder, persistence and playback | UNVERIFIABLE | Library showed “No playlist has been created.” There was no detail screen to exercise. The existing `PlaylistViewModel.reorderSongsInPlaylist` method is available. [Playlists](verification/seeded/01-playlists.png) |
| Favorite persistence, removal and artwork | UNVERIFIABLE | Favorites showed “No liked songs yet” both before and after a force-stop and relaunch. Adding a favorite would change persistent data. [Before](verification/seeded/02-favorites.png) · [After relaunch](verification/seeded/02-favorites-relaunch.png) |
| Navidrome and Jellyfin dashboards | UNVERIFIABLE | Accounts showed “No linked accounts yet.” Library and sync status require a configured account for each service. [Accounts](verification/seeded/03-accounts.png) |
| Navidrome and Jellyfin setup forms | PASS | Both connection forms opened from Settings. Neither was submitted. [Navidrome](verification/seeded/03-navidrome.png) · [Jellyfin](verification/seeded/03-jellyfin.png) |
| Synced lyrics highlight, auto-scroll and tap-to-seek | UNVERIFIABLE | Read-only inspection of the 43 local tracks found no timed lyrics in the checked tags, cached lyrics or matching sidecars. The Lyrics screen offered to find lyrics. [Lyrics](verification/seeded/04-lyrics.png) |
| Fixed 4×2 widget | PASS | With a player session available, Play and Pause changed state. Next changed Kumkumala to Paathashalaloo and replaced the cover. System Dynamic gave the widget a neutral `#F1EFF7` surface. [Paused](verification/seeded/05-4x2-album.png) · [Playing](verification/seeded/05-4x2-playing.png) · [Next track](verification/seeded/05-4x2-next.png) · [Neutral](verification/seeded/05-4x2-neutral.png) |
| Fixed 2×2 widget | PASS | The grid displayed both covers in sequence, responded to playback controls and used the same neutral surface with Album Art colors off. [Paused](verification/seeded/05-2x2-album.png) · [Playing](verification/seeded/05-2x2-playing.png) · [Next track](verification/seeded/05-2x2-next.png) · [Neutral](verification/seeded/05-2x2-neutral.png) |
| Adaptive small widget | PASS | Resized the adaptive widget on the Samsung launcher from 940×548 to 440×548 pixels. The small layout showed artwork above its play and skip controls. Next replaced the cover, Pause stopped playback, and System Dynamic restored the neutral surface. [Paused](verification/seeded/05-small-album.png) · [Playing](verification/seeded/05-small-playing.png) · [Next track](verification/seeded/05-small-next.png) · [Neutral](verification/seeded/05-small-neutral.png) |
| Initial 4×2 Play after pinning, without a player session | FAIL | The first Play tap did not start playback. Opening and pausing a track in the app enabled the successful widget sequence above. The initial failed tap has no separate screenshot. |
| Weekly Stats | PASS | No weekly card was empty at Gate 5. This pass showed 16 minutes, 55 plays, a weekly chart and populated artist, album and song rankings. [Week](verification/seeded/06-stats-week.png) · [Artists](verification/seeded/06-stats-artists.png) · [Albums](verification/seeded/06-stats-albums.png) · [Songs](verification/seeded/06-stats-songs.png) |
| OnePlus CPH2707 Classique fallback | UNVERIFIABLE | Only the Samsung was connected. A OnePlus screenshot was unavailable. [Connected devices](verification/seeded/07-connected-devices.txt) |

**Cleanup and exit.** Each temporary widget was removed before the next was placed. Android's final widget bindings showed only the original 4×1 bar. Widget images above are cropped launcher screenshots. The captured [transport callbacks](verification/seeded/05-widget-actions.txt) include Previous, Next and Play/Pause on the fixed grid and adaptive small layouts. The temporary instrumentation probe was removed from test sources, both debug APK targets built successfully, and the rebuilt test APK was installed. Production code and dependencies were unchanged.

PixelMusic finished on Home with Paathashalaloo paused. Final settings showed gesture navigation (2), font scale 1.0, dark app theme, Album Art player mode, no enabled accessibility service and layout bounds off. [Restored Home](verification/seeded/08-restored-home.png)

## Follow-up 1 · Cold widget transport

**Reported to the playback service layer.** On Samsung SM-M336BU (Android 16), force-stopped the debug package, opened the One UI launcher widget picker, added “Full controls with shuffle and repeat” and tapped its Play control. PixelMusic's activity was never opened between force-stop and tap. The launcher displayed the last track and Play both before and after the tap.

| Check | Result | Evidence |
| --- | --- | --- |
| Cold Play, first tap | FAIL | Android allowed foreground-service startup after rejecting the ordinary background start. Media3 created a session. Playback ended paused at 8,111 ms and the session was released. [Widget](verification/widget-cold/cold-play.png) · [Package and MediaSession logcat](verification/widget-cold/cold-play.txt) |
| Cold Next, first tap with no live session | FAIL | Next reached the service. The saved queue returned to index 5 at 8,111 ms, on the same track. The new session was released. [Widget](verification/widget-cold/cold-next.png) · [Logcat](verification/widget-cold/cold-next.txt) |
| Cold Pause | UNVERIFIABLE as a separate tap | On this paused snapshot the launcher offered only Play. Both states use the same toggle action. A stale widget displaying Pause would be a separate reproduction. |
| Warm 4×2 transport, artwork and theme | PASS | After opening the app and pausing Kumkumala, the widget switched to Playing, advanced to Paathashalaloo with its different cover, and paused. The Album Art surface changed from #FCEAE3 to #FAEBE0 across the tracks. With Album Art colors off the widget used #F1EFF7. [First cover](verification/widget-cold/warm-album.png) · [Playing](verification/widget-cold/warm-playing.png) · [Next](verification/widget-cold/warm-next.png) · [Paused, neutral](verification/widget-cold/warm-neutral.png) |
| All four layouts cold | No shared widget code changed | The 4×2 failures above are measured. Cold results for the other three layouts remain open for service-fix acceptance. |

**Dispatch and ordering.** The 4×2 uses the shared [Glance controls](../app/src/main/java/com/unshoo/pixelmusic/ui/glancewidget/WidgetComponents.kt). A broadcast PendingIntent reaches Glance's ActionCallbackBroadcastReceiver. [PlayerControlActionCallback](../app/src/main/java/com/unshoo/pixelmusic/ui/glancewidget/PlayerControlActionCallback.kt) sends an explicit action intent to MusicService, with a foreground-service retry when Android rejects a background start. There is no widget MediaController connection to wait for on this path.

[MusicService](../app/src/main/java/com/unshoo/pixelmusic/data/service/MusicService.kt) creates its session and launches queue restoration asynchronously. Its onStartCommand immediately prepares/toggles or seeks the current player and evaluates whether to stop the temporary foreground service. Restoration later installs the saved items, index and playWhenReady. The service logged Play at 18:22:34.208 and restoration of 43 items, index 5, paused at 18:22:34.303. Next arrived at 18:23:08.093 and the same index was restored at 18:23:08.182. Connecting to the session alone would still precede a usable timeline. Retrying a delivered toggle or skip risks performing it twice. [Service logcat excerpt](verification/widget-cold/service-excerpt.txt)

**Fix boundary.** Sequence cold commands after the service knows the queue-restoration outcome, apply each command once, and evaluate foreground teardown after that decision. Handle a genuinely empty snapshot explicitly. The UI-only pass changed no service, Media3 contract or widget dispatch. The [project completion summary](REDESIGN_COMPLETION.md) covers the redesign and remaining acceptance checks.

**Exit check.** Both debug APK targets built successfully. Removed the 4×2 and confirmed the original 4×1 was the only PixelMusic launcher binding. Home showed Paathashalaloo paused. Device reads confirmed gesture navigation (2), font scale 1.0, dark theme, Album Art mode, no enabled accessibility service and layout bounds off. [Restored Home](verification/widget-cold/restored-home.png)

## Widget cold-start fix and Samsung acceptance

MusicService now holds widget intents in arrival order until initial queue restoration finishes. A paused transport command waits for the widget update before temporary foreground teardown. Superseded start IDs cannot tear down a newer start. Play on an empty player returns without setting playWhenReady.

Samsung SM-M336BU, Android 16, debug ARM64. Each trial started with the app process absent and no running playback service, and used one launcher transport tap. Each trace contains one widget callback, restoration of the 43-track paused queue, then command handling. Play reached Media3 PLAYING. Next advanced exactly one item and remained paused. The three temporary layouts were added from the native picker after force-stop. The adaptive widget was resized to 440 × 548 px. During setup one fixed-grid tap never reached the app. The recorded cold-grid trial began after dismissing launcher selection and passed on its first transport tap.

| Layout | Cold Play | Cold Next (zero-based queue index) |
| --- | --- | --- |
| Original 4×1 | PASS · [Widget](verification/widget-fix/4x1-play.png) · [Logcat](verification/widget-fix/4x1-play.txt) | PASS · 5 → 6 · [Widget](verification/widget-fix/4x1-next.png) · [Logcat](verification/widget-fix/4x1-next.txt) |
| Full controls 4×2 | PASS · [Widget](verification/widget-fix/4x2-play.png) · [Logcat](verification/widget-fix/4x2-play.txt) | PASS · 4 → 5 · [Widget](verification/widget-fix/4x2-next.png) · [Logcat](verification/widget-fix/4x2-next.txt) |
| Grid 2×2 | PASS · [Widget](verification/widget-fix/2x2-play.png) · [Logcat](verification/widget-fix/2x2-play.txt) | PASS · 6 → 7 · [Widget](verification/widget-fix/2x2-next.png) · [Logcat](verification/widget-fix/2x2-next.txt) |
| Adaptive small | PASS · [Widget](verification/widget-fix/small-play.png) · [Logcat](verification/widget-fix/small-play.txt) | PASS · 7 → 8 · [Widget](verification/widget-fix/small-next.png) · [Logcat](verification/widget-fix/small-next.txt) |

The debug APK assembled and installed. The host unit suite passed 581 of 582 tests. The unrelated Library folder-navigation test used Android paths with the Windows host separator and returned forward for a parent-folder transition. The device run used the populated queue throughout. Empty-library behavior remains unverified on hardware.

Removed the three temporary widgets and confirmed the original 4×1 binding remained. PixelMusic finished on Home with Paathashalaloo paused, gesture navigation, 100% font scale, dark theme, Album Art mode, TalkBack off and layout bounds off. [Restored Home](verification/widget-fix/restored-home.png)

## Open items

- **Seeded data.** The Samsung needs an editable playlist with multiple tracks for the order-persistence and detail playback checks. Favorite add/remove persistence and row artwork need permission to change a favorite. Each authenticated dashboard, its sync feedback and its Home chip need a configured account. Both setup forms opened. Transition editing and bookmark folder navigation remain open from Gate 2. Weekly Stats empty branches are source-checked. Daily Mix loading and empty states still need suitable data or timing.
- **Navigation.** DJSpace is registered and still needs a live product entry point.
- **Device coverage.** Repeat the Classique artwork sequence when OnePlus CPH2707 is connected. Synced lyric highlighting, auto-scroll and tap-to-seek need a track with timed lyrics. An artificially delayed remote-art request remains device-unverified.
- **Existing API coverage.** Gates 2–4 reported no missing ViewModel action for mini-player, Now Playing or collection playback controls. Remaining state gaps are recently opened playlists for Home’s Jump back in, Jellyfin last-sync time for its Home chip, explicit-content metadata for track badges, and an independent Daily Mix generation signal for its loading indicator. Lyrics also lacks a persistent font-size control.
- **Rolling seven-day totals.** Deferred. A complete rolling series requires a Stats ViewModel/data-layer change outside the UI gate. The shipped week chart uses the existing calendar-week data.
- **Legacy colors.** Gate 2 identified AccountsScreen and SettingsScreen. Accounts retains its service palettes. Settings now uses tonal grouped root rows, but its source still contains legacy category color helpers. A full color inventory remains open.
- **Visual follow-ups from the sweep.** Long album titles can sit close to the trailing duration. English rank subtitles use plural wording for a count of one. Both were visible on the Samsung; navigation and playback still worked.
- **Async completion signals (data layer).** Daily Mix exposes no reliable completion outcome for unchanged or empty results. In a dedicated task, inventory Library scan, server sync and download callbacks before deciding which additional flows need an observable completion contract.
- **Gate 6 device evidence.** Exact spoken playback wording, exhaustive TalkBack traversal and focus restoration on untested dialogs, authenticated server feedback, and synced lyric playback remain reported.


## Equalizer review reclassification — STOP

This audit is source-based. No device verification was performed in this session. The active marker reads the existing `editingPresetName` and `currentPreset` state; it introduced no persistence field or ViewModel state.

### A. UI and accessibility

- Screen clarity, neutral unavailable-effect message, and off-state explanation are UI changes. The message is not proof that an effect is unsupported by the device.
- Graph-band frequency/level semantics are Gate 6 follow-through, pending TalkBack verification. The saved-preset active marker reads existing state and is pending device verification.
- These changes are not yet verified; the equalizer's local accent and controls should also be checked against the project's token/component rules.

### B. Post-redesign behavior

- **Custom curve — behavior change, proposed fix.** Before: select Custom in the preset row after choosing or adjusting a non-flat curve; the UI passed a newly constructed ten-zero preset to `selectPreset`, resetting the curve. Expected: Custom starts from the current curve. Current implementation adds `startCustomPreset` to the ViewModel and copies the current curve; returning to Custom after selecting another preset now copies that other preset, rather than restoring the last custom curve. Neither reproduction nor persistence is device-verified. This is a behavior change, not an observed device-proven fix.
- **Pinned custom presets — proposed fix.** Before: pin a custom preset, then inspect the preset row; its source filtered out all custom presets even though `accessiblePresets` included pinned entries. Expected: the pinned custom preset appears in the row. The filter was changed; device reproduction and verification remain pending.
- The ViewModel diff also adds direct `setViewMode` and changes editing-name cleanup on rename/delete. These are separate contract/behavior changes requiring review under the stated boundary.

### C. Product decision — owner sign-off required

Save/rename dialogs now reject duplicate names case-insensitively (and reserve Custom) rather than silently replacing an existing name. Alternatives: overwrite, auto-suffix, merge, or confirm overwrite. Rejection was chosen to prevent unintended replacement; it needs product-owner acceptance or amendment. No dedicated unit test for this policy was identified. The underlying repository still replaces an exact-name preset on save, so this rejection is a dialog-level rule, not a storage guarantee. No decision behavior was changed in this audit.

### Verification status

STOP: the existing ViewModel diff adds `setViewMode` and `startCustomPreset` and modifies rename/delete behavior, crossing the explicit no-ViewModel-contract-change boundary. The duplicate-name decision also awaits owner sign-off. Per the request, no device interaction or new build was attempted after identifying this condition. Previous Kotlin compilation passed, but it does not establish device behavior.

| Requested check | Result |
| --- | --- |
| Three views and navigation, portrait 100% | NOT RUN — stop boundary |
| Preset row and selection | NOT RUN — stop boundary |
| Custom curve persistence and switching | NOT RUN — stop boundary |
| Off/on state | NOT RUN — stop boundary |
| Unavailable effects | NOT RUN — stop boundary |
| Saved-presets active marker and pinned row | NOT RUN — stop boundary |
| TalkBack graph and preset labels | NOT RUN — stop boundary |
| Duplicate rejection on device | UNVERIFIABLE — no authorization to create preset data; source-verified only |

**HUMAN CHECK REQUIRED:** Audio effect verification requires a human listener: confirm a boosted band audibly changes the sound and that Off produces a flat response. No audio was tested. No device settings were changed in this session.


## Equalizer contract revert and verification — follow-up

**Contract:** Removed the added `setViewMode` and `startCustomPreset` ViewModel methods and restored the prior rename/delete logic. View selection is screen-local `rememberSaveable`, initialized from the existing preference; changing the view does not write that preference. The preset row uses the existing pinned/custom state and the saved-preset marker uses existing state.

**Custom behavior:** Selecting Custom applies the currently displayed bands through the existing `selectPreset`, then uses `setBandLevel` with the unchanged first band to persist the custom bands. Selecting another preset and then Custom therefore starts with the newly selected curve, not the last custom curve. Persistence is debounced, and the two existing operations perform separate preference writes; transient UI state and interruption before completion remain unverified on device. The custom-curve behavior and pinned-row change remain post-redesign behavior, not verified fixes. No repository, audio-effect, Media3, Room, or ViewModel contract was added.

**Device:** Samsung SM-M336BU was not connected. `adb devices -l` reported only OnePlus CPH2707 (3C161400VHW00000). The request specified Samsung; no substitute phone was altered. No screenshots were captured, and device settings remained untouched.

| Samsung check | Result | Screenshot |
| --- | --- | --- |
| Open equalizer; three views; portrait 100% | NOT RUN — Samsung absent | none |
| Presets, pinned custom and active marker | NOT RUN — Samsung absent | none |
| Custom curve and persistence | NOT RUN — Samsung absent | none |
| Off state and unavailable effects | NOT RUN — Samsung absent | none |
| 200% font spot check | NOT RUN — Samsung absent | none |
| TalkBack frequency/level and preset labels | NOT RUN — Samsung absent | none |

### Duplicate-name enforcement — proposed data-layer change (pending sign-off)

Product decision: reject duplicate names with a clear message. `EqualizerPreferencesRepository.saveCustomPreset`, currently line 219 (removal at 221), removes an existing exact-name entry before adding the new one; `EqualizerViewModel.saveCurrentAsCustomPreset` calls it. Dialog validation does not protect other callers or concurrent writes. Proposed follow-up: atomically check normalized names inside the repository's DataStore edit and return an explicit duplicate result; the caller must surface that result without selecting or pinning an unsaved preset. The repository is the common persistence boundary and can make the check and write atomic. This result contract and caller handling require a separate approved data/ViewModel change. Alternatives are auto-suffix and overwrite-with-confirm. Add repository tests for case-insensitive duplicate rejection, preserving the original bands, distinct names, and concurrent duplicate saves; add a caller/UI test for the displayed error. Repository behavior was not changed in this session.

**HUMAN CHECK REQUIRED — confirm a boosted band audibly changes sound and Off is flat.** No audio verification was performed.

Build: `:app:assembleDebug --offline` **PASS** (1m 42s). The ViewModel diff against the starting contract contains no intended code changes.


## Equalizer device verification (OnePlus CPH2707)

Equalizer device verification was **partially performed** on OnePlus CPH2707 (Android 16), serial 3C161400VHW00000. Samsung SM-M336BU was not connected; the observations below are OnePlus-only, and Samsung re-check remains an optional follow-up. Verification is not complete because the 200% graph fails and spoken TalkBack labels were not established. `:app:installDebug --offline` built and installed successfully. Evidence is under `verification/equalizer-oneplus/`.

| Check | Result | Evidence / limitation |
| --- | --- | --- |
| Equalizer opens; three modes at 100% | PARTIAL | Opened from Settings → Playback. [Graph](verification/equalizer-oneplus/01-graph.png), [Sliders](verification/equalizer-oneplus/02-sliders.png), [Both](verification/equalizer-oneplus/03-both.png). Both mode extends under the mini-player; scrolling and all lower content were not exhaustively audited. |
| Default and pinned preset row; selection | PARTIAL | Default row shown in graph screenshot. Existing saved preset `hre` is marked Pinned in [sheet](verification/equalizer-oneplus/04-saved.png); its actual row visibility and preset selection/graph update were not verified to avoid replacing the user's pre-existing unsaved Custom curve. |
| Saved presets and active marker | PARTIAL | Sheet opens with existing pinned `hre` ([sheet](verification/equalizer-oneplus/04-saved.png)); active-marker behavior was not verified because the current preset was unsaved Custom and selecting the saved preset would replace the current curve. No preset data was created. |
| Custom persistence, 5-second return | PASS | Existing Custom 62 Hz changed from −5 to +6 dB ([adjusted](verification/equalizer-oneplus/05-adjusted.png)); after Back, 5-second wait and reopen, +6 remained ([return](verification/equalizer-oneplus/06-return-5s.png)). Custom chip selection itself was not exercised. |
| Custom persistence, 1-second return | PASS | Changed 62 Hz to +8 dB, navigated Back immediately, waited 1 second, reopened: +8 ([return](verification/equalizer-oneplus/07-return-1s.png)). |
| Custom persistence, force-stop | PASS | After the short-return test, force-stopped and relaunched debug package; +8 remained ([restart](verification/equalizer-oneplus/08-restart.png)). |
| Off state | PASS with caveat | Copy and independent switches message visible after scrolling to top ([off](verification/equalizer-oneplus/13-off-top.png)); immediately toggling off while scrolled left the new message above the viewport ([initial off](verification/equalizer-oneplus/10-off.png)). Equalizer was turned back on. |
| Unavailable effects | UNVERIFIED | Previously dismissed effects were not reset; a neutral unavailable message was not observed. Do not infer device support from this. |
| 200% font | FAIL | Graph dB labels overlap and custom preset text truncates ([large](verification/equalizer-oneplus/11-large.png)); [off at 200%](verification/equalizer-oneplus/14-large-off.png). Preset row is horizontally scrollable. |
| TalkBack | UNVERIFIED | Enabling TalkBack opened its update welcome screen ([capture](verification/equalizer-oneplus/15-talkback.png)); no graph focus or spoken announcements were verified. TalkBack was restored off. |

Restoration: 62 Hz returned to original −5 dB with other displayed band values unchanged ([restored curve](verification/equalizer-oneplus/09-restored-curve.png)). Original system font scale was **0.9**, restored to 0.9 after testing; accessibility enabled returned to 0, no accessibility services enabled. Theme and navigation mode were not changed. App relaunched to [Home](verification/equalizer-oneplus/16-home.png); playback was paused before force-stop. No saved presets were modified.

AUDIO: HUMAN CHECK REQUIRED — confirm on this OnePlus that boosting a band (e.g., 60Hz) audibly changes the sound and that Off produces a flat response. The agent did not and cannot verify audio perception.

The duplicate-name repository enforcement proposal remains pending; no repository or ViewModel contract change was made during this device pass.
