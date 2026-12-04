package com.unshoo.pixelmusic.presentation.navigation

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

internal val LocalPlayerReducedMotion = staticCompositionLocalOf { false }

@Composable
internal fun playerReducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    fun isDisabled() = Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    var disabled by remember(resolver) { mutableStateOf(isDisabled()) }
    DisposableEffect(resolver) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { disabled = isDisabled() }
        }
        resolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        disabled = isDisabled()
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return disabled
}

