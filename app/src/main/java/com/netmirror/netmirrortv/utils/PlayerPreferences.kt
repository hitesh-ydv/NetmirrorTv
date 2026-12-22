package com.netmirror.netmirrortv.utils

import android.content.Context
import android.content.SharedPreferences

/**
 * Stores and restores user's preferred player settings (Audio, Subtitle, Quality).
 */
object PlayerPreferences {
    private const val PREFS_NAME = "netmirror_player_prefs"
    private const val KEY_PREFERRED_AUDIO = "preferred_audio"
    private const val KEY_PREFERRED_SUBTITLE = "preferred_subtitle"
    private const val KEY_PREFERRED_QUALITY = "preferred_quality"
    private const val KEY_SUBTITLE_SIZE = "subtitle_font_size"
    private const val KEY_SUBTITLE_COLOR = "subtitle_color"
    private const val KEY_SUBTITLE_BG_COLOR = "subtitle_bg_color"
    private const val KEY_SUBTITLE_BG_OPACITY = "subtitle_bg_opacity"
    private const val KEY_SUBTITLE_SPACING = "subtitle_bottom_spacing"
    private const val KEY_MIN_BUFFER_MS = "min_buffer_ms"

    const val DEFAULT_MIN_BUFFER_MS: Long = 30_000L // 30 seconds

    data class BufferConfig(
        val minMs: Int,
        val maxMs: Int,
        val backMs: Int
    )

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveMinBufferMs(context: Context, minBufferMs: Long) {
        prefs(context).edit().putLong(KEY_MIN_BUFFER_MS, minBufferMs).apply()
    }

    fun getMinBufferMs(context: Context): Long {
        val saved = prefs(context).getLong(KEY_MIN_BUFFER_MS, DEFAULT_MIN_BUFFER_MS)
        val validBuffers = longArrayOf(30_000L, 120_000L, 300_000L, 480_000L, 600_000L)
        return if (validBuffers.contains(saved)) saved else DEFAULT_MIN_BUFFER_MS
    }

    fun getBufferConfig(minBufferMs: Long): BufferConfig {
        return when (minBufferMs) {
            120_000L -> BufferConfig(minMs = 120_000, maxMs = 180_000, backMs = 30_000)
            300_000L -> BufferConfig(minMs = 300_000, maxMs = 390_000, backMs = 60_000)
            480_000L -> BufferConfig(minMs = 480_000, maxMs = 600_000, backMs = 90_000)
            600_000L -> BufferConfig(minMs = 600_000, maxMs = 720_000, backMs = 120_000)
            else -> BufferConfig(minMs = 30_000, maxMs = 50_000, backMs = 10_000) // Default 30 sec
        }
    }

    fun savePreferredAudio(context: Context, audio: String) {
        prefs(context).edit().putString(KEY_PREFERRED_AUDIO, audio).apply()
    }

    fun getPreferredAudio(context: Context): String? {
        return prefs(context).getString(KEY_PREFERRED_AUDIO, null)
    }

    fun savePreferredSubtitle(context: Context, subtitle: String) {
        prefs(context).edit().putString(KEY_PREFERRED_SUBTITLE, subtitle).apply()
    }

    fun getPreferredSubtitle(context: Context): String? {
        return prefs(context).getString(KEY_PREFERRED_SUBTITLE, null)
    }

    fun savePreferredQuality(context: Context, quality: String) {
        prefs(context).edit().putString(KEY_PREFERRED_QUALITY, quality).apply()
    }

    fun getPreferredQuality(context: Context): String? {
        return prefs(context).getString(KEY_PREFERRED_QUALITY, null)
    }

    fun savePreferredSubtitleSize(context: Context, sizeSp: Float) {
        prefs(context).edit().putFloat(KEY_SUBTITLE_SIZE, sizeSp).apply()
    }

    fun getPreferredSubtitleSize(context: Context): Float {
        return prefs(context).getFloat(KEY_SUBTITLE_SIZE, 22f)
    }

    fun savePreferredSubtitleColor(context: Context, colorName: String) {
        prefs(context).edit().putString(KEY_SUBTITLE_COLOR, colorName).apply()
    }

    fun getPreferredSubtitleColor(context: Context): String? {
        return prefs(context).getString(KEY_SUBTITLE_COLOR, "White")
    }

    fun savePreferredSubtitleBgColor(context: Context, colorName: String) {
        prefs(context).edit().putString(KEY_SUBTITLE_BG_COLOR, colorName).apply()
    }

    fun getPreferredSubtitleBgColor(context: Context): String {
        return prefs(context).getString(KEY_SUBTITLE_BG_COLOR, "Black") ?: "Black"
    }

    fun savePreferredSubtitleBgOpacity(context: Context, opacity: Float) {
        prefs(context).edit().putFloat(KEY_SUBTITLE_BG_OPACITY, opacity).apply()
    }

    fun getPreferredSubtitleBgOpacity(context: Context): Float {
        return prefs(context).getFloat(KEY_SUBTITLE_BG_OPACITY, 1.0f)
    }

    fun savePreferredSubtitleSpacing(context: Context, spacingFraction: Float) {
        prefs(context).edit().putFloat(KEY_SUBTITLE_SPACING, spacingFraction).apply()
    }

    fun getPreferredSubtitleSpacing(context: Context): Float {
        val saved = prefs(context).getFloat(KEY_SUBTITLE_SPACING, 0f)
        val validSpacings = floatArrayOf(0f, 20f, 40f, 60f, 80f, 100f)
        return if (validSpacings.any { kotlin.math.abs(it - saved) < 0.5f }) saved else 0f
    }

    fun getPreferredSubtitleDelay(context: Context): Long =
        context.getSharedPreferences("subtitle_timing_prefs", Context.MODE_PRIVATE)
            .getLong("subtitle_delay_ms", 0L)

    fun savePreferredSubtitleDelay(context: Context, delayMs: Long) {
        context.getSharedPreferences("subtitle_timing_prefs", Context.MODE_PRIVATE)
            .edit()
            .putLong("subtitle_delay_ms", delayMs)
            .apply()
    }
}
