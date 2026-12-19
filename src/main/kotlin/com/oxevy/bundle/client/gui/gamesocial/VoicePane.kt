@file:OptIn(ExperimentalOneConfigUiApi::class)

package com.oxevy.bundle.client.gui.gamesocial

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.components.Divider
import org.polyfrost.oneconfig.api.ui.v1.components.IconButton
import org.polyfrost.oneconfig.api.ui.v1.components.SectionHeader
import org.polyfrost.oneconfig.api.ui.v1.components.Select
import org.polyfrost.oneconfig.api.ui.v1.components.TabItem
import org.polyfrost.oneconfig.api.ui.v1.components.TabRow
import org.polyfrost.oneconfig.api.ui.v1.components.TabStyle
import org.polyfrost.oneconfig.api.ui.v1.components.Text
import org.polyfrost.oneconfig.api.ui.v1.components.TooltipPlacement
import org.polyfrost.oneconfig.api.ui.v1.theme.OneConfigTheme
import com.oxevy.bundle.client.gui.lobbyshell.BackButton
import com.oxevy.bundle.client.gui.lobbyshell.LobbyIcons
import com.oxevy.bundle.client.gui.lobbyshell.PanelTitle
import com.oxevy.bundle.client.gui.lobbyshell.VoiceButtons
import com.oxevy.bundle.client.gui.lobbysocial.DeviceVolume
import com.oxevy.bundle.client.gui.lobbysocial.LocalSocialLook
import com.oxevy.bundle.client.gui.lobbysocial.ScrollFade
import com.oxevy.bundle.client.network.http.responses.Party
import com.oxevy.bundle.client.network.http.responses.PartyVoiceMode
import com.oxevy.bundle.client.party.PartyAudio
import com.oxevy.bundle.client.party.PartyRepository
import com.oxevy.bundle.client.party.PartyVoice
import com.oxevy.bundle.client.party.PartyVoiceSettings
import com.oxevy.bundle.client.party.VoiceInputMode

private val Edge = 24.dp
private val ControlWidth = 300.dp
private val ControlHeight = 32.dp
private val LabelRoom = 140.dp

@Composable
internal fun VoicePane(window: SocialWindowState, modifier: Modifier) {
    val current by PartyRepository.party.collectAsState()
    val voice by PartyVoice.ui.collectAsState()
    val party = current
    val back = LocalSocialLook.current.backButton
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().height(64.dp).padding(horizontal = Edge),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (back) BackButton(window::closeVoice)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                PanelTitle("Voice and devices")
                Text(voiceStatus(party, voice.inVoice), color = OneConfigTheme.current.mutedText, style = OneConfigTheme.current.typography.small, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
            }
            if (party != null) VoiceButtons(party)
            if (!back) IconButton(icon = LobbyIcons.CLOSE, contentDescription = "Close voice settings", onClick = window::closeVoice, modifier = Modifier.size(34.dp), tint = OneConfigTheme.current.textColor, tooltipPlacement = TooltipPlacement.BelowStart)
        }
        Divider()
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val control = (maxWidth - Edge * 2 - LabelRoom).coerceAtMost(ControlWidth)
            ScrollFade(Modifier.fillMaxSize().padding(start = Edge, end = Edge, top = Edge), 28.dp) {
                Section("Devices") {
                    SettingRow("Microphone") { DeviceSelect(true, control) }
                    SettingRow("Microphone volume") { VolumeControl(true, control) }
                    SettingRow("Speaker") { DeviceSelect(false, control) }
                    SettingRow("Speaker volume") { VolumeControl(false, control) }
                }
                Section("Talking") {
                    if (party != null) SettingRow("Voice mode") { ModeControl(party, control) }
                    SettingRow("Input") { InputControl(control) }
                }
                Spacer(Modifier.height(Edge))
            }
        }
    }
}

private fun voiceStatus(party: Party?, inVoice: Boolean): String = when {
    !PartyVoiceSettings.voiceAvailable() -> "Voice isn't available here"
    party == null -> "Join a party to use voice"
    inVoice -> "Connected"
    else -> "Not in voice"
}

@Composable
private fun Section(title: String, rows: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title, Modifier.padding(bottom = 4.dp))
        rows()
    }
}

@Composable
private fun SettingRow(label: String, control: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), style = OneConfigTheme.current.typography.body, maxLines = 1, overflow = TextOverflow.Ellipsis, softWrap = false)
        control()
    }
}

@Composable
private fun DeviceSelect(input: Boolean, width: Dp) {
    val device = if (input) PartyVoiceSettings.inputDevice() else PartyVoiceSettings.outputDevice()
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    var scans by remember { mutableStateOf(0) }
    LaunchedEffect(pressed) { if (pressed) scans++ }
    val options = remember(input, device, scans) {
        val devices = listOf("") + if (input) PartyAudio.inputDevices() else PartyAudio.outputDevices()
        if (device in devices) devices else devices + device
    }
    Select(
        selected = device,
        options = options,
        onSelect = { option -> if (input) PartyVoiceSettings.setInputDevice(option) else PartyVoiceSettings.setOutputDevice(option) },
        modifier = Modifier.width(width),
        label = { PartyAudio.deviceLabel(it).ifBlank { "Default" } },
        interactionSource = source,
        contentDescription = if (input) "Microphone" else "Speaker",
    )
}

@Composable
private fun VolumeControl(input: Boolean, width: Dp) {
    DeviceVolume(input, Modifier.width(width).height(ControlHeight), label = null)
}

@Composable
private fun ModeControl(party: Party, width: Dp) {
    val tabs = remember { listOf(TabItem(PartyVoiceMode.Party, "Everyone"), TabItem(PartyVoiceMode.Proximity, "Proximity")) }
    val mode = if (party.settings.voiceMode == PartyVoiceMode.Proximity) PartyVoiceMode.Proximity else PartyVoiceMode.Party
    TabRow(tabs, mode, { PartyRepository.setVoiceMode(it) }, Modifier.width(width), style = TabStyle.Segmented, enabled = PartyRepository.isLeader(party))
}

@Composable
private fun InputControl(width: Dp) {
    val tabs = remember { listOf(TabItem(VoiceInputMode.VOICE_ACTIVITY, "Voice activity"), TabItem(VoiceInputMode.PUSH_TO_TALK, "Push to talk")) }
    var mode by remember { mutableStateOf(PartyVoiceSettings.inputMode()) }
    TabRow(
        tabs,
        mode,
        {
            mode = it
            PartyVoiceSettings.setInputMode(it)
        },
        Modifier.width(width),
        style = TabStyle.Segmented,
    )
}
