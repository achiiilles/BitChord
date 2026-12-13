package com.music.bitchord.data

import android.content.Context
import java.security.MessageDigest

data class AlbumTitleLogoAdjustment(
    val scale: Float = 1f,
    // Deslocamentos em frações do lado do quadrado de recorte.
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val cropEnabled: Boolean = false,
) {
    fun bounded(): AlbumTitleLogoAdjustment = copy(
        scale = scale.coerceIn(0.25f, 4f),
        offsetX = offsetX.coerceIn(-1.5f, 1.5f),
        offsetY = offsetY.coerceIn(-1.5f, 1.5f),
    )
}

object AlbumTitleLogoAdjustmentStore {
    private const val PREFS = "album_title_logo_adjustments"

    private fun prefix(browseId: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(browseId.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it.toInt() and 0xff) } + "."
    }

    fun get(context: Context, browseId: String): AlbumTitleLogoAdjustment {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = prefix(browseId)
        if (!prefs.contains(key + "scale")) return AlbumTitleLogoAdjustment()
        return AlbumTitleLogoAdjustment(
            scale = prefs.getFloat(key + "scale", 1f),
            offsetX = prefs.getFloat(key + "x", 0f),
            offsetY = prefs.getFloat(key + "y", 0f),
            cropEnabled = prefs.getBoolean(key + "crop", false),
        ).bounded()
    }

    fun set(context: Context, browseId: String, adjustment: AlbumTitleLogoAdjustment) {
        val bounded = adjustment.bounded()
        val key = prefix(browseId)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat(key + "scale", bounded.scale)
            .putFloat(key + "x", bounded.offsetX)
            .putFloat(key + "y", bounded.offsetY)
            .putBoolean(key + "crop", bounded.cropEnabled)
            .apply()
    }

    fun clear(context: Context, browseId: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val key = prefix(browseId)
        prefs.edit()
            .remove(key + "scale")
            .remove(key + "x")
            .remove(key + "y")
            .remove(key + "crop")
            .apply()
    }
}
