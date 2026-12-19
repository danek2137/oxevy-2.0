package com.oxevy.bundle.client.party

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.oxevy.bundle.client.OxevyBundleConfig
import com.oxevy.bundle.client.network.eos.EosNativeSupport

object PartyVoiceSettings {
    private const val DEFAULT_VOLUME = 1f
    private const val MAX_VOLUME = 2f

    var memberVolumes by mutableStateOf(parseVolumes(OxevyBundleConfig.voiceMemberVolumes))
        private set

    var memberMutes by mutableStateOf(parseMutes(OxevyBundleConfig.voiceMemberMutes))
        private set

    fun inputDevice(): String = OxevyBundleConfig.voiceInputDevice

    fun outputDevice(): String = OxevyBundleConfig.voiceOutputDevice

    fun inputGain(): Float = OxevyBundleConfig.voiceInputVolume / 100f

    fun outputGain(): Float = OxevyBundleConfig.voiceOutputVolume / 100f

    fun inputVolume(): Float = OxevyBundleConfig.voiceInputVolume

    fun outputVolume(): Float = OxevyBundleConfig.voiceOutputVolume

    fun setInputVolume(percent: Float) {
        OxevyBundleConfig.voiceInputVolume = percent
        RtcVoice.setInputGain(inputGain())
    }

    fun setOutputVolume(percent: Float) {
        OxevyBundleConfig.voiceOutputVolume = percent
    }

    fun saveVolumes() = OxevyBundleConfig.save()

    fun inputMode(): VoiceInputMode = OxevyBundleConfig.voiceInputMode

    fun setInputMode(mode: VoiceInputMode) {
        OxevyBundleConfig.voiceInputMode = mode
        OxevyBundleConfig.save()
    }

    fun proximityRange(): Float = OxevyBundleConfig.voiceProximityRange.coerceIn(16f, 128f)

    fun pushToTalk(): Boolean = OxevyBundleConfig.voiceInputMode == VoiceInputMode.PUSH_TO_TALK

    fun activityThreshold(): Float {
        val db = -70f + OxevyBundleConfig.voiceActivityThreshold.coerceIn(0f, 100f) * 0.6f
        return Math.pow(10.0, db / 20.0).toFloat()
    }

    fun voiceAvailable(): Boolean = OxevyBundleConfig.voiceEnabled && EosNativeSupport.unsupportedReason == null

    fun volumeOf(player: String): Float = memberVolumes[player.lowercase()] ?: DEFAULT_VOLUME

    fun isMuted(player: String): Boolean = player.lowercase() in memberMutes

    fun setVolume(player: String, volume: Float) {
        val key = player.lowercase()
        val clamped = volume.coerceIn(0f, MAX_VOLUME)
        memberVolumes = if (clamped == DEFAULT_VOLUME) memberVolumes - key else memberVolumes + (key to clamped)
        OxevyBundleConfig.voiceMemberVolumes = memberVolumes.entries.joinToString(",") { "${it.key}=${it.value}" }
        OxevyBundleConfig.save()
    }

    fun toggleMute(player: String) {
        val key = player.lowercase()
        memberMutes = if (key in memberMutes) memberMutes - key else memberMutes + key
        OxevyBundleConfig.voiceMemberMutes = memberMutes.joinToString(",")
        OxevyBundleConfig.save()
    }

    fun setInputDevice(name: String) {
        OxevyBundleConfig.voiceInputDevice = name
        OxevyBundleConfig.save()
        PartyVoice.onSettingsChanged(restartAudio = true)
    }

    fun setOutputDevice(name: String) {
        OxevyBundleConfig.voiceOutputDevice = name
        OxevyBundleConfig.save()
        PartyVoice.onSettingsChanged(restartAudio = true)
    }

    private fun parseVolumes(raw: String): Map<String, Float> = raw.split(',').mapNotNull { entry ->
        val key = entry.substringBefore('=', "").trim().lowercase()
        val value = entry.substringAfter('=', "").toFloatOrNull()
        if (key.isEmpty() || value == null) null else key to value.coerceIn(0f, MAX_VOLUME)
    }.toMap()

    private fun parseMutes(raw: String): Set<String> = raw.split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
}
