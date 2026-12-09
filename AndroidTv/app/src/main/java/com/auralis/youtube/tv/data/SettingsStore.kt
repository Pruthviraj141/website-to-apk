package com.auralis.youtube.tv.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsStore(context: Context) {

    private val prefs = context.getSharedPreferences("auralis_tv_settings", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private fun readSettings(): AppSettings {
        val qualityName = prefs.getString(KEY_QUALITY, VideoQualityPref.AUTO_1080P.name)
        val codecName = prefs.getString(KEY_CODEC, CodecPref.H264_COMPAT.name)
        val quality = runCatching { VideoQualityPref.valueOf(qualityName ?: "") }
            .getOrDefault(VideoQualityPref.AUTO_1080P)
        val codec = runCatching { CodecPref.valueOf(codecName ?: "") }
            .getOrDefault(CodecPref.H264_COMPAT)

        return AppSettings(
            qualityPref = quality,
            codecPref = codec,
            sponsorBlockEnabled = prefs.getBoolean(KEY_SB_ENABLED, true),
            skipSponsor = prefs.getBoolean(KEY_SB_SPONSOR, true),
            skipSelfPromo = prefs.getBoolean(KEY_SB_SELFPROMO, true),
            skipIntroOutro = prefs.getBoolean(KEY_SB_INTRO_OUTRO, true),
            skipInteraction = prefs.getBoolean(KEY_SB_INTERACTION, false)
        )
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_QUALITY, next.qualityPref.name)
            .putString(KEY_CODEC, next.codecPref.name)
            .putBoolean(KEY_SB_ENABLED, next.sponsorBlockEnabled)
            .putBoolean(KEY_SB_SPONSOR, next.skipSponsor)
            .putBoolean(KEY_SB_SELFPROMO, next.skipSelfPromo)
            .putBoolean(KEY_SB_INTRO_OUTRO, next.skipIntroOutro)
            .putBoolean(KEY_SB_INTERACTION, next.skipInteraction)
            .apply()
    }

    companion object {
        private const val KEY_QUALITY = "quality_pref"
        private const val KEY_CODEC = "codec_pref"
        private const val KEY_SB_ENABLED = "sb_enabled"
        private const val KEY_SB_SPONSOR = "sb_sponsor"
        private const val KEY_SB_SELFPROMO = "sb_selfpromo"
        private const val KEY_SB_INTRO_OUTRO = "sb_intro_outro"
        private const val KEY_SB_INTERACTION = "sb_interaction"
    }
}

