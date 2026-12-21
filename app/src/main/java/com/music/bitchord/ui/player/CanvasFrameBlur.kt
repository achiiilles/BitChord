package com.music.bitchord.ui.player

import android.graphics.Bitmap
import android.view.TextureView
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * #276: the tiny frame of the animated album cover, for the top-bar buttons.
 *
 * On Android 11 and below there is no live backdrop blur (no RenderEffect), so
 * the circle behind the back and ⋮ buttons reads this instead: a 16×16 read of
 * the cover, refreshed a few times a second, drawn blurred behind the icon.
 * Above 12 the Haze glass is used and this stays empty.
 *
 * One holder for the whole app: the player publishes while a clip is playing
 * on screen, and clears on dispose, so a stale frame never outlives its page.
 */
object CanvasFrameBlur {
    private val _frame = MutableStateFlow<ImageBitmap?>(null)
    val frame: StateFlow<ImageBitmap?> = _frame.asStateFlow()

    fun publish(bitmap: Bitmap) {
        _frame.value = bitmap.asImageBitmap()
    }

    fun clear() {
        _frame.value = null
    }
}

/**
 * #276: one 16×16 read of the view's current frame, or null when the surface
 * has nothing to give yet (not available, not measured). Cheap by design: the
 * requested size is what gets copied, and the caller scales it up with
 * filtering, which is the blur.
 */
internal fun TextureView.grabFrameBlur(sizePx: Int = 16): Bitmap? {
    if (!isAvailable || width <= 0 || height <= 0) return null
    return runCatching { getBitmap(sizePx, sizePx) }.getOrNull()
}
