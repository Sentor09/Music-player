package com.unshoo.pixelmusic.ui.glancewidget

import android.graphics.Bitmap
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.staticCompositionLocalOf
import com.unshoo.pixelmusic.data.preferences.ThemePreferencesRepository
import com.unshoo.pixelmusic.data.preferences.ThemePreference
import com.unshoo.pixelmusic.data.preferences.dataStore
import com.unshoo.pixelmusic.ui.theme.EditorialColors
import kotlinx.coroutines.flow.Flow

import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.glance.GlanceTheme
import androidx.glance.color.ColorProvider
import androidx.glance.unit.ColorProvider
import com.unshoo.pixelmusic.data.model.PlayerInfo

object AlbumArtBitmapCache {
    private const val CACHE_SIZE_BYTES = 4 * 1024 * 1024
    private val lruCache = object : LruCache<String, Bitmap>(CACHE_SIZE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int {
            return value.byteCount
        }
    }

    fun getBitmap(key: String): Bitmap? = lruCache.get(key)

    fun putBitmap(key: String, bitmap: Bitmap) {
        if (getBitmap(key) == null) {
            lruCache.put(key, bitmap)
        }
    }

    fun getKey(byteArray: ByteArray): String {
        return byteArray.contentHashCode().toString()
    }
}

data class WidgetColors(
    val surface: ColorProvider,
    val onSurface: ColorProvider,
    val artist: ColorProvider,
    val playPauseBackground: ColorProvider,
    val playPauseIcon: ColorProvider,
    val prevNextBackground: ColorProvider,
    val prevNextIcon: ColorProvider
)

internal fun Context.widgetThemeMode() = ThemePreferencesRepository(dataStore).playerThemePreferenceFlow

internal val LocalWidgetColors = staticCompositionLocalOf<WidgetColors> { error("Widget palette required") }

@Composable
internal fun WidgetTheme(info: PlayerInfo, mode: Flow<String>, initialMode: String, content: @Composable () -> Unit) {
    val useArtwork = mode.collectAsState(initialMode).value == ThemePreference.ALBUM_ART
    GlanceTheme {
        CompositionLocalProvider(LocalWidgetColors provides info.getWidgetColors(useArtwork), content = content)
    }
}

@Composable
private fun PlayerInfo.getWidgetColors(useArtwork: Boolean): WidgetColors {
    val theme = this.themeColors
    
    return if (useArtwork && theme != null) {
        WidgetColors(
            surface = ColorProvider(
                day = Color(theme.lightSurfaceContainer),
                night = Color(theme.darkSurfaceContainer)
            ),
            onSurface = ColorProvider(
                day = Color(theme.lightTitle),
                night = Color(theme.darkTitle)
            ),
            artist = ColorProvider(
                day = Color(theme.lightArtist),
                night = Color(theme.darkArtist)
            ),
            playPauseBackground = ColorProvider(
                day = Color(theme.lightPlayPauseBackground),
                night = Color(theme.darkPlayPauseBackground)
            ),
            playPauseIcon = ColorProvider(
                day = Color(theme.lightPlayPauseIcon),
                night = Color(theme.darkPlayPauseIcon)
            ),
            prevNextBackground = ColorProvider(
                day = Color(theme.lightPrevNextBackground),
                night = Color(theme.darkPrevNextBackground)
            ),
            prevNextIcon = ColorProvider(
                day = Color(theme.lightPrevNextIcon),
                night = Color(theme.darkPrevNextIcon)
            )
        )
    } else {
        WidgetColors(
            surface = ColorProvider(day = EditorialColors.lightContainer, night = EditorialColors.darkContainerHigh),
            onSurface = ColorProvider(day = EditorialColors.lightOnSurface, night = EditorialColors.darkOnSurface),
            artist = ColorProvider(day = EditorialColors.lightOnSurface, night = EditorialColors.darkOnSurface),
            playPauseBackground = if (useArtwork) ColorProvider(EditorialColors.fallbackSeed) else GlanceTheme.colors.secondaryContainer,
            playPauseIcon = if (useArtwork) ColorProvider(Color.White) else GlanceTheme.colors.onSecondaryContainer,
            prevNextBackground = GlanceTheme.colors.secondaryContainer,
            prevNextIcon = GlanceTheme.colors.onSecondaryContainer
        )
    }
}
