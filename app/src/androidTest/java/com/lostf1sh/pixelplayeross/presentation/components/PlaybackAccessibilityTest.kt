package com.unshoo.pixelmusic.presentation.components

import android.util.Log
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.unshoo.pixelmusic.ui.theme.EditorialColors
import com.unshoo.pixelmusic.ui.theme.generateColorSchemeFromSeed
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.unshoo.pixelmusic.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlaybackAccessibilityTest {
    @get:Rule val compose = createComposeRule()

    @Test fun editorialTextAndBannerContrast() {
        val colors = generateColorSchemeFromSeed(EditorialColors.fallbackSeed)
        for ((mode, scheme) in listOf("light" to colors.light, "dark" to colors.dark)) {
            val dark = mode == "dark"
            val surface = if (dark) EditorialColors.darkSurface else EditorialColors.lightSurface
            val pairs = mapOf(
                "body" to ((if (dark) EditorialColors.darkOnSurface else EditorialColors.lightOnSurface) to surface),
                "supporting" to ((if (dark) EditorialColors.darkOnSurfaceVariant else scheme.onSurfaceVariant) to surface),
                "error" to (scheme.onErrorContainer to scheme.errorContainer),
                "success/player" to (scheme.onPrimaryContainer to scheme.primaryContainer),
                "lyrics" to (lyricsSheetColors(scheme).lyricHighlight to scheme.primaryContainer)
            )
            for ((label, pair) in pairs) {
                val (fg, bg) = pair
                val ratio = (maxOf(fg.luminance(), bg.luminance()) + .05) /
                    (minOf(fg.luminance(), bg.luminance()) + .05)
                Log.i("PixelMusicA11y", "$mode $label %08X %08X %.2f".format(fg.toArgb(), bg.toArgb(), ratio))
                assertTrue("$mode $label = $ratio", ratio >= 4.5)
            }
        }
    }

    @Test fun measuresOffsetButtonsAndExposesPlaybackState() {
        compose.setContent {
            var playing by remember { mutableStateOf(false) }
            MaterialTheme {
                Column {
                    val colors = MaterialTheme.colorScheme
                    LyricsSyncControls(modifier = Modifier.padding(horizontal = 16.dp), offsetMillis = 100, onOffsetChange = {}, backgroundColor = colors.surface,
                        accentColor = colors.primary, onAccentColor = colors.onPrimary, onBackgroundColor = colors.onSurface)
                    EditorialPlayPauseButton(playing, { playing = !playing })
                }
            }
        }
        val buttons = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertEquals(6, buttons.size)
        buttons.take(5).forEach { button ->
            val size = button.size
            val width = with(compose.density) { size.width.toDp().value }
            val height = with(compose.density) { size.height.toDp().value }
            Log.i("PixelMusicA11y", "offset target ${width} x ${height} dp at fontScale=${compose.density.fontScale}")
            assertTrue(width >= 47.9f && height >= 47.9f)
        }
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val play = compose.onNodeWithContentDescription(context.getString(R.string.cd_play))
        assertEquals(context.getString(R.string.presentation_batch_g_cast_paused), play.fetchSemanticsNode().config[SemanticsProperties.StateDescription])
        play.performClick()
        assertEquals(context.getString(R.string.presentation_batch_g_cast_playing), compose.onNodeWithContentDescription(context.getString(R.string.cd_pause))
            .fetchSemanticsNode().config[SemanticsProperties.StateDescription])
    }
}
