@file:OptIn(ExperimentalOneConfigUiApi::class)

package com.oxevy.bundle.client.gui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import me.alpha432.oxevy.Oxevy
import me.alpha432.oxevy.features.modules.Module
import me.alpha432.oxevy.features.modules.render.LyricsTextModule
import me.alpha432.oxevy.util.KeyboardUtil
import net.minecraft.client.Minecraft
import net.minecraft.world.phys.EntityHitResult
import net.minecraft.world.entity.EquipmentSlot
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import org.apache.logging.log4j.LogManager
import org.polyfrost.compose.composables.NodeBox
import org.polyfrost.compose.composables.NodeCanvas
import org.polyfrost.compose.composables.NodeColumn
import org.polyfrost.compose.composables.NodeImage
import org.polyfrost.compose.composables.NodeMcText
import org.polyfrost.compose.composables.fade
import org.polyfrost.compose.composables.NodeRow
import org.polyfrost.compose.composables.NodeText
import org.polyfrost.compose.composables.PolyModifier
import org.polyfrost.compose.composables.align
import org.polyfrost.compose.composables.background
import org.polyfrost.compose.composables.clip
import org.polyfrost.compose.composables.fillWidth
import org.polyfrost.compose.composables.height
import org.polyfrost.compose.composables.padding
import org.polyfrost.compose.composables.size
import org.polyfrost.compose.composables.width
import org.polyfrost.compose.layout.PolyAlign
import org.polyfrost.compose.minecraft.mc.NodeMcItemIcon
import com.oxevy.bundle.client.gui.lobbysocial.seedOf
import org.polyfrost.compose.minecraft.mc.McPlayerFaces
import org.polyfrost.compose.render.FilterQuality
import org.polyfrost.compose.render.PolyBitmap
import org.polyfrost.compose.render.PolyColor
import org.polyfrost.compose.render.PolyFont
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch
import org.polyfrost.oneconfig.api.hud.v1.Hud
import org.polyfrost.oneconfig.api.hud.v1.HudManager
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import java.awt.image.BufferedImage
import java.util.Locale
import javax.imageio.ImageIO

/**
 * The legacy HUD elements rewritten as OneConfig Huds: they appear in "Edit HUD",
 * drag/scale there, and the matching legacy HudModule rendering is suppressed.
 */
object OxevyHuds {
    private val logger = LogManager.getLogger("Oxevy/Huds")

    internal val watermarkBitmap: PolyBitmap? by lazy {
        runCatching {
            val stream = OxevyHuds::class.java.getResourceAsStream("/assets/oxevy/textures/watermark.png") ?: return@lazy null
            val img: BufferedImage = ImageIO.read(stream)
            PolyBitmap(img.width, img.height, rgbaBytes(img))
        }.onFailure { logger.warn("Couldn't load the watermark texture", it) }.getOrNull()
    }

    private fun rgbaBytes(img: BufferedImage): ByteArray {
        val w = img.width
        val h = img.height
        val argb = IntArray(w * h)
        img.getRGB(0, 0, w, h, argb, 0, w)
        val out = ByteArray(argb.size * 4)
        for (i in argb.indices) {
            val c = argb[i]
            out[i * 4] = (c shr 16).toByte()
            out[i * 4 + 1] = (c shr 8).toByte()
            out[i * 4 + 2] = c.toByte()
            out[i * 4 + 3] = (c ushr 24).toByte()
        }
        return out
    }

    @JvmStatic
    fun registerAll() {
        val huds: List<Hud> = listOf(
            WatermarkHud(), CoordinatesHud(), FpsHud(), DirectionHud(), ServerInfoHud(),
            GameTimeHud(), MemoryHud(), PingHud(), ArrayListHud(), KeystrokesHud(),
            ArmorHud(), PotionEffectsHud(), TargetInfoHud(), InventoryHud(),
            TargetHud(), KeybindsHud(), MinimapHud(), MouseMovementHud(),
            PlayerModelHud(), MusicPlayerHud(), LyricsHud(),
        )
        for (hud in huds) {
            HudManager.register(hud, "oxevybundle", "assets/oxevybundle/brand/oxevybox.svg")
            me.alpha432.oxevy.features.modules.hud.HudModule.BRIDGED.add(hud.title)
            me.alpha432.oxevy.features.modules.hud.HudModule.BRIDGED.add("TargetHUD")
        }
        logger.info("Registered {} Oxevy HUD elements", huds.size)
    }
}

// the Mods-page card look, scaled to HUDs: dark card, rounded, on the hud background
private val CARD = PolyColor(0xF2101218.toInt())
private val CARD_RADIUS = 10f

private abstract class OxevyHud(id: String, title: String, category: Category) : Hud(id, title, category) {
    init {
        padLeft = 4f
        padRight = 4f
        padTop = 4f
        padBottom = 4f
        alignment = PolyAlign.TopLeft
    }

    override fun showByDefault(): Boolean = true

    override fun multipleInstancesAllowed(): Boolean = false

    override fun updateFrequency(): Long = 100_000_000L

    override fun update(): Boolean = false

    protected fun mc(): Minecraft = Minecraft.getInstance()

    val scale: Float get() = textScale.coerceAtLeast(0.01f)

    fun ink(): PolyColor = PolyColor(textColor, textChroma, textChromaSpeed)
}

@Composable
private fun HudLine(text: String, hud: OxevyHud) {
    NodeMcText(
        text = text,
        color = hud.ink(),
        shadow = hud.showShadow,
        scale = hud.scale,
    )
}

private class WatermarkHud : OxevyHud("oxevy-hud-watermark.json", "Watermark", Category.INFO) {
    override val description: String get() = "The Oxevy logo."

    @Composable
    override fun Content() {
        val bitmap = OxevyHuds.watermarkBitmap ?: return
        NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
            NodeImage(PolyModifier.size(100f * scale, 50f * scale), bitmap)
        }
    }
}

private class CoordinatesHud : OxevyHud("oxevy-hud-coordinates.json", "Coordinates", Category.INFO) {
    override val description: String get() = "Your current XYZ position."
    private var text = mutableStateOf("XYZ: 0 0 0")

    override fun update(): Boolean {
        val pos = mc().player?.blockPosition() ?: return false
        val next = "XYZ: ${pos.x} ${pos.y} ${pos.z}"
        if (next == text.value) return false
        text.value = next
        return true
    }

    @Composable
    override fun Content() = NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
        HudLine(text.value, this@CoordinatesHud)
    }
}

private class FpsHud : OxevyHud("oxevy-hud-fps.json", "FPS", Category.INFO) {
    override val description: String get() = "Frames per second."
    private var text = mutableStateOf("FPS: 0")

    override fun update(): Boolean {
        val next = "FPS: ${mc().fps}"
        if (next == text.value) return false
        text.value = next
        return true
    }

    @Composable
    override fun Content() = NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
        HudLine(text.value, this@FpsHud)
    }
}

private class DirectionHud : OxevyHud("oxevy-hud-direction.json", "Direction HUD", Category.INFO) {
    override val description: String get() = "Which way you are facing."
    private var text = mutableStateOf("Facing: South")

    override fun update(): Boolean {
        val p = mc().player ?: return false
        val yaw = (p.yRot % 360f + 360f) % 360f
        val facing = when {
            yaw < 45f || yaw >= 315f -> "South (+Z)"
            yaw < 135f -> "West (-X)"
            yaw < 225f -> "North (-Z)"
            else -> "East (+X)"
        }
        val next = "Facing: $facing"
        if (next == text.value) return false
        text.value = next
        return true
    }

    @Composable
    override fun Content() = NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
        HudLine(text.value, this@DirectionHud)
    }
}

private class ServerInfoHud : OxevyHud("oxevy-hud-serverinfo.json", "Server Info", Category.INFO) {
    override val description: String get() = "The server you are playing on."
    private var text = mutableStateOf("Singleplayer")

    override fun update(): Boolean {
        val mc = mc()
        val next = when {
            mc.player == null -> "Singleplayer"
            mc.hasSingleplayerServer() -> "Singleplayer"
            else -> mc.currentServer?.ip ?: "Multiplayer"
        }
        if (next == text.value) return false
        text.value = next
        return true
    }

    @Composable
    override fun Content() = NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
        HudLine(text.value, this@ServerInfoHud)
    }
}

private class GameTimeHud : OxevyHud("oxevy-hud-gametime.json", "Game Time", Category.INFO) {
    override val description: String get() = "The in-game time of day."
    private var text = mutableStateOf("12:00")

    override fun update(): Boolean {
        val level = mc().level ?: return false
        //? if >= 26.3 {
        /*val dayTicks = (level.getOverworldClockTime() % 24000L).toInt()
        *///?} else {
        val dayTicks = (level.dayTime % 24000L).toInt()
        //?}
        var hours = (dayTicks / 1000 + 6) % 24
        val minutes = (dayTicks % 1000) * 60 / 1000
        val suffix = if (hours < 12) "AM" else "PM"
        hours = hours % 12
        if (hours == 0) hours = 12
        val next = "%02d:%02d %s".format(hours, minutes, suffix)
        if (next == text.value) return false
        text.value = next
        return true
    }

    @Composable
    override fun Content() = NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
        HudLine(text.value, this@GameTimeHud)
    }
}

private class MemoryHud : OxevyHud("oxevy-hud-memory.json", "Memory", Category.INFO) {
    override val description: String get() = "Java memory usage."
    private var text = mutableStateOf("")

    override fun update(): Boolean {
        val runtime = Runtime.getRuntime()
        val used = (runtime.totalMemory() - runtime.freeMemory()) / 1048576L
        val max = runtime.maxMemory() / 1048576L
        val next = "Mem: ${used}MB / ${max}MB"
        if (next == text.value) return false
        text.value = next
        return true
    }

    @Composable
    override fun Content() = NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
        HudLine(text.value, this@MemoryHud)
    }
}

private class PingHud : OxevyHud("oxevy-hud-ping.json", "Ping", Category.INFO) {
    override val description: String get() = "Your connection latency."
    private var text = mutableStateOf("Ping: --")

    override fun update(): Boolean {
        val mc = mc()
        val info = mc.player?.let { mc.connection?.getPlayerInfo(it.uuid) }
        val next = if (info != null) "Ping: ${info.latency}ms" else "Ping: --"
        if (next == text.value) return false
        text.value = next
        return true
    }

    @Composable
    override fun Content() = NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
        HudLine(text.value, this@PingHud)
    }
}

private class ArrayListHud : OxevyHud("oxevy-hud-arraylist.json", "ArrayList", Category.INFO) {
    override val description: String get() = "The list of enabled modules."

    private data class Row(val id: String, val name: String, val subtitle: String, val key: String, val width: Float)

    private var rows = mutableStateOf(emptyList<Row>())
    /** Nanos at which each row appeared, for the fade-in animation. */
    private val rowAppearNanos = mutableMapOf<String, Long>()
    override fun update(): Boolean {
        val modules = Oxevy.moduleManager?.getModules() ?: return false
        val nameFont = PolyFont("poppins-medium", 13f)
        val subFont = PolyFont("poppins-medium", 10f)
        val keyFont = PolyFont("poppins-medium", 10f)
        val next = modules
            .filter { it.isEnabled() && it.getCategory() != Module.Category.HUD }
            .map { module ->
                val name = module.getDisplayName().ifBlank { module.getName() }
                val subtitle = enumSubtitle(module)
                val bound = !module.getBind().isEmpty()
                val key = if (bound) compactKey(KeyboardUtil.getKeyName(module.getBind().getKey())) else ""
                val subtitleWidth = if (subtitle.isEmpty()) 0f else 7f + subFont.measureTextWidth(subtitle)
                val badgeWidth = if (bound) 7f + keyFont.measureTextWidth(key) + 8f else 0f
                Row(module.getName(), name, subtitle, key,
                    nameFont.measureTextWidth(name) + subtitleWidth + badgeWidth + 7f + 2f + 10f + 6f)
            }
            .sortedByDescending { it.width }
        val now = System.nanoTime()
        rowAppearNanos.keys.retainAll(next.map { it.id }.toSet())
        for (row in next) {
            if (row.id !in rowAppearNanos) rowAppearNanos[row.id] = now
        }
        if (next == rows.value) return false
        rows.value = next
        return true
    }

    private fun enumSubtitle(module: Module): String {
        val settings = module.settings
        val setting = settings.firstOrNull {
            it.name.equals("Mode", ignoreCase = true) && it.isEnumSetting && it.value != null
        } ?: settings.firstOrNull { it.isEnumSetting && it.value != null } ?: return ""
        val label = setting.currentEnumName()?.takeIf { it.isNotBlank() && !it.equals("null", ignoreCase = true) }
            ?: setting.valueAsString
        return if (label.isBlank() || label.equals("null", ignoreCase = true)) "" else label
    }

    private fun compactKey(key: String): String = when (key) {
        "RIGHT SHIFT" -> "RShift"
        "LEFT SHIFT" -> "LShift"
        else -> key
    }

    override fun shouldShow(): Boolean = rows.value.isNotEmpty()

    @Composable
    override fun Content() {
        val current = rows.value
        if (current.isEmpty()) return
        val columnWidth = current.maxOf { it.width }
        NodeBox(modifier = PolyModifier.width(columnWidth)) {
            NodeColumn(3f, modifier = PolyModifier.width(columnWidth)) {
                for (row in current) key(row.id) {
                    val rowFade = { ((System.nanoTime() - (rowAppearNanos[row.id] ?: 0L)) / 150_000_000f).coerceIn(0f, 1f) }
                    NodeBox(modifier = PolyModifier
                        .background(PolyColor(0xFF12151C.toInt()), 7f)
                        .padding(10f, 5f, 6f, 5f)
                        .align(PolyAlign.Right)
                        .fade(rowFade)) {
                        NodeRow(7f) {
                            NodeText(row.name, PolyColor(0xFFF1F2F4.toInt()), 13f, font = "poppins-medium",
                                modifier = PolyModifier.align(PolyAlign.Center))
                            if (row.subtitle.isNotEmpty()) {
                                NodeText(row.subtitle, PolyColor(0xFFB6B8BF.toInt()), 10f, font = "poppins-medium",
                                    modifier = PolyModifier.align(PolyAlign.Center))
                            }
                            if (row.key.isNotEmpty()) {
                                NodeBox(modifier = PolyModifier
                                    .background(PolyColor(0xFF414349.toInt()), 3f)
                                    .padding(4f, 2f, 4f, 2f)
                                    .align(PolyAlign.Center)) {
                                    NodeText(row.key, PolyColor(0xFFF1F2F4.toInt()), 10f, font = "poppins-medium")
                                }
                            }
                            NodeBox(modifier = PolyModifier
                                .size(2f, 14f)
                                .background(PolyColor(0xFFB7BAC2.toInt()), 1f)
                                .align(PolyAlign.Center))
                        }
                    }
                }
            }
        }
    }
}

private class KeystrokesHud : OxevyHud("oxevy-hud-keystrokes.json", "Keystrokes", Category.PLAYER) {
    override val description: String get() = "Which movement keys you are pressing."
    private var tick = mutableStateOf(0)

    override fun updateFrequency(): Long = 50_000_000L

    override fun update(): Boolean {
        tick.value++
        return true
    }

    @Composable
    override fun Content() {
        tick.value
        val options = mc().options
        val active = PolyColor(0xFF05B473.toInt())
        val idle = PolyColor(0x66000000.toInt())
        val tile = 18f * scale
        val radius = 4f * scale

        @Composable
        fun KeyTile(label: String, pressed: Boolean, w: Float = tile) {
            NodeBox(modifier = PolyModifier.size(w, tile).background(if (pressed) active else idle, radius)) {
                NodeMcText(
                    text = label,
                    color = PolyColor(0xFFFFFFFF.toInt()),
                    scale = scale,
                    modifier = PolyModifier.align(PolyAlign.Center),
                )
            }
        }

        NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
            NodeColumn(2f * scale) {
                NodeRow(2f * scale) { KeyTile("W", options.keyUp.isDown, tile * 3.16f) }
                NodeRow(2f * scale) {
                    KeyTile("A", options.keyLeft.isDown)
                    KeyTile("S", options.keyDown.isDown)
                    KeyTile("D", options.keyRight.isDown)
                }
            }
        }
    }
}

private class ArmorHud : OxevyHud("oxevy-hud-armor.json", "Armor", Category.PLAYER) {
    override val description: String get() = "Your equipped armor."
    private var items = mutableStateOf(emptyList<ItemStack>())

    override fun update(): Boolean {
        val player = mc().player ?: return false
        val next = listOf(
            net.minecraft.world.entity.EquipmentSlot.HEAD,
            net.minecraft.world.entity.EquipmentSlot.CHEST,
            net.minecraft.world.entity.EquipmentSlot.LEGS,
            net.minecraft.world.entity.EquipmentSlot.FEET,
        ).map { player.getItemBySlot(it) }.filter { !it.isEmpty }
        if (next == items.value) return false
        items.value = next
        return true
    }

    override fun shouldShow(): Boolean = items.value.isNotEmpty()

    @Composable
    override fun Content() {
        val icon = 16f * scale
        NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
            NodeRow(4f * scale) {
                for (stack in items.value) key(stack.item.toString()) {
                    NodeMcItemIcon(stack, icon, PolyModifier)
                }
            }
        }
    }
}

private class PotionEffectsHud : OxevyHud("oxevy-hud-potions.json", "Potion Effects", Category.PLAYER) {
    override val description: String get() = "Your active potion effects."
    private var rows = mutableStateOf(emptyList<String>())

    override fun update(): Boolean {
        val player = mc().player ?: return false
        val next = player.activeEffects.map { effect ->
            val name = effect.effect.value().descriptionId
                .removePrefix("effect.")
                .substringAfterLast('.')
                .replace('_', ' ')
                .replaceFirstChar { it.uppercase(Locale.ROOT) }
            val seconds = effect.duration / 20
            val time = if (seconds <= 0) "" else " (${seconds / 60}:${"%02d".format(seconds % 60)})"
            "$name$time"
        }
        if (next == rows.value) return false
        rows.value = next
        return true
    }

    override fun shouldShow(): Boolean = rows.value.isNotEmpty()

    @Composable
    override fun Content() {
        NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
            NodeColumn(2f * scale) {
                for (row in rows.value) key(row) { HudLine(row, this@PotionEffectsHud) }
            }
        }
    }
}

private class TargetInfoHud : OxevyHud("oxevy-hud-targetinfo.json", "Target Info", Category.COMBAT) {
    override val description: String get() = "The health of the entity you are looking at."
    private var text = mutableStateOf("")

    override fun update(): Boolean {
        val entity = (mc().hitResult as? EntityHitResult)?.entity as? LivingEntity
        val next = entity?.let {
            "${it.displayName?.string ?: "Entity"}: ${it.health.toInt()}/${it.maxHealth.toInt()} HP"
        } ?: ""
        if (next == text.value) return false
        text.value = next
        return true
    }

    override fun shouldShow(): Boolean = text.value.isNotEmpty()

    @Composable
    override fun Content() = NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
        HudLine(text.value, this@TargetInfoHud)
    }
}

private class TargetHud : OxevyHud("oxevy-hud-targethud.json", "Target HUD", Category.COMBAT) {
    override val description: String get() = "A card with your target's health."
    private val armorSlots = listOf(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)
    private val handSlots = listOf(EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND)
    private var name = mutableStateOf("")
    private var percent = mutableStateOf(0f)
    private var hpText = mutableStateOf("")
    private var face = mutableStateOf<PolyBitmap?>(null)
    private var equipment = mutableStateOf(List(6) { ItemStack.EMPTY })
    private var alive = mutableStateOf(false)

    override fun updateFrequency(): Long = 50_000_000L

    override fun update(): Boolean {
        val mc = mc()
        val target = mc.crosshairPickEntity
        val valid = target != null && target.isAlive && target !== mc.player &&
            (mc.player?.distanceTo(target) ?: 99f) < 10f
        if (!valid) {
            if (alive.value) alive.value = false
            return true
        }
        val living = target as? LivingEntity
        val hp = living?.health ?: 0f
        val max = (living?.maxHealth ?: 20f).coerceAtLeast(1f)
        val label = target.displayName?.string ?: "Entity"
        name.value = label
        hpText.value = "${hp.toInt()} / ${max.toInt()} HP"
        percent.value = (hp / max).coerceIn(0f, 1f)
        val nextFace = (target as? Player)?.uuid?.let { McPlayerFaces.face(it) }
            ?: McPlayerFaces.face(seedOf(label))
        if (nextFace !== face.value) face.value = nextFace
        val nextEquipment = armorSlots.map { living?.getItemBySlot(it) ?: ItemStack.EMPTY } +
            listOf(living?.getMainHandItem() ?: ItemStack.EMPTY, living?.getOffhandItem() ?: ItemStack.EMPTY)
        if (nextEquipment != equipment.value) equipment.value = nextEquipment
        alive.value = true
        return true
    }

    override fun shouldShow(): Boolean = alive.value

    @Composable
    override fun Content() {
        val avatar = face.value
        // Bar spans the card edge to edge across the top corners.
        NodeBox(modifier = hudBackground()
            .background(PolyColor(0xFF12151C.toInt()), 11f)
            .clip(11f)
            .width(310f)) {
            NodeCanvas(PolyModifier.fillWidth().height(10f)) { x, y, width, height ->
                rect(x, y, width, height, PolyColor(0xFF414349.toInt()), 0f)
                rect(x, y, width * percent.value, height, PolyColor(0xFFB7BAC2.toInt()), 0f)
            }
            NodeColumn(8f, modifier = PolyModifier.padding(5f, 9f, 5f, 5f)) {
                NodeRow(5f) {
                    if (avatar != null) {
                        NodeImage(PolyModifier.size(40f, 40f).clip(3f), avatar)
                    }
                    NodeColumn(4f) {
                        NodeText(name.value, PolyColor(0xFFF1F2F4.toInt()), 13f, font = "poppins-medium")
                        NodeText(hpText.value, PolyColor(0xFFB6B8BF.toInt()), 10f, font = "poppins-medium")
                    }
                }
                NodeRow(9f) {
                    NodeRow(4f) {
                        for ((i, slot) in armorSlots.withIndex()) key(slot) {
                            NodeMcItemIcon(equipment.value[i], 20f, PolyModifier)
                        }
                    }
                    NodeRow(9f) {
                        for ((i, slot) in handSlots.withIndex()) key(slot) {
                            NodeMcItemIcon(equipment.value[armorSlots.size + i], 20f, PolyModifier)
                        }
                    }
                }
            }
        }
    }
}

private class KeybindsHud : OxevyHud("oxevy-hud-keybinds.json", "Keybinds", Category.INFO) {
    override val description: String get() = "Modules with keybinds."

    @Switch(title = "Sort Alphabetical", subcategory = "Display")
    var sortAlphabetical = false

    private var rows = mutableStateOf(emptyList<String>())

    override fun update(): Boolean {
        val modules = Oxevy.moduleManager?.getModules() ?: return false
        val entries = modules
            .filter { !it.getBind().isEmpty() && it.getCategory() != me.alpha432.oxevy.features.modules.Module.Category.HUD }
            .map {
                val keyName = me.alpha432.oxevy.util.KeyboardUtil.getKeyName(it.getBind().getKey())
                it.getName() to keyName
            }
        val sorted = if (sortAlphabetical) entries.sortedBy { it.first } else entries.sortedByDescending { (n, k) -> "$n [$k]".length }
        val next = sorted.map { (n, k) -> "$n§7 [§f$k§7]" }
        if (next == rows.value) return false
        rows.value = next
        return true
    }

    override fun shouldShow(): Boolean = rows.value.isNotEmpty()

    @Composable
    override fun Content() {
        NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
            NodeColumn(2f * scale) {
                for (row in rows.value) key(row) { HudLine(row, this@KeybindsHud) }
            }
        }
    }
}

private class MinimapHud : OxevyHud("oxevy-hud-minimap.json", "Minimap", Category.INFO) {
    override val description: String get() = "Terrain minimap of your surroundings."
    private var mod: me.alpha432.oxevy.features.modules.hud.MinimapHudModule? = null
    private var snap = mutableStateOf<me.alpha432.oxevy.features.modules.hud.MinimapHudModule.MinimapSnapshot?>(null)

    override fun update(): Boolean {
        if (mod == null) {
            mod = Oxevy.moduleManager?.getModules()
                ?.filterIsInstance<me.alpha432.oxevy.features.modules.hud.MinimapHudModule>()
                ?.firstOrNull()
        }
        val m = mod ?: return false
        val next = m.snapshot()
        val changed = snap.value == null || snap.value!!.pixels !== next.pixels || snap.value!!.dots != next.dots
        if (changed) snap.value = next
        return changed
    }

    @Composable
    override fun Content() {
        val current = snap.value ?: return
        val side = 120f * scale
        val bitmap = current.pixels?.let {
            PolyBitmap(current.res, current.res, rgbaBytes(it, current.res))
        }
        NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
            NodeColumn(2f * scale) {
                NodeCanvas(PolyModifier.size(side, side)) { x, y, w, h ->
                    rect(x, y, w, h, PolyColor(0xFF000000.toInt()))
                    if (bitmap != null) image(bitmap, x, y, w, h, FilterQuality.None)
                    for (dot in current.dots) {
                        val dotSize = 3f * scale
                        rect(x + dot.fx * w - dotSize / 2, y + dot.fy * h - dotSize / 2, dotSize, dotSize, PolyColor(dot.color), dotSize / 2f)
                    }
                    // self marker: green diamond in the center
                    val c = 4f * scale
                    rect(x + w / 2f - c / 2, y + h / 2f - c / 2, c, c, PolyColor(0xFF00CCFF.toInt()), 1f)
                }
                if (current.cardinals) {
                    NodeRow(0f) {
                        NodeMcText(text = "N", color = PolyColor(0xFFFFFFFF.toInt()), scale = scale * 0.8f, modifier = PolyModifier.align(PolyAlign.Center))
                        NodeMcText(text = "W", color = PolyColor(0x88FFFFFF.toInt()), scale = scale * 0.8f, modifier = PolyModifier.align(PolyAlign.Center))
                        NodeMcText(text = "E", color = PolyColor(0x88FFFFFF.toInt()), scale = scale * 0.8f, modifier = PolyModifier.align(PolyAlign.Center))
                        NodeMcText(text = "S", color = PolyColor(0x88FFFFFF.toInt()), scale = scale * 0.8f, modifier = PolyModifier.align(PolyAlign.Center))
                    }
                }
            }
        }
    }

    private fun rgbaBytes(argb: IntArray, res: Int): ByteArray {
        val out = ByteArray(argb.size * 4)
        for (i in argb.indices) {
            val c = argb[i]
            // native terrain texture stores ABGR; swap red/blue for RGBA
            out[i * 4] = (c and 0xFF).toByte()          // red (was blue channel)
            out[i * 4 + 1] = (c ushr 8 and 0xFF).toByte() // green
            out[i * 4 + 2] = (c ushr 16 and 0xFF).toByte() // blue (was red)
            out[i * 4 + 3] = (c ushr 24 and 0xFF).toByte() // alpha
        }
        return out
    }
}

private class MouseMovementHud : OxevyHud("oxevy-hud-mousemovement.json", "Mouse Movement", Category.INFO) {
    override val description: String get() = "Your last 10 seconds of mouse movement."

    private var mod: me.alpha432.oxevy.features.modules.hud.MouseMovementHudModule? = null
    private var points = mutableStateOf<FloatArray?>(null)
    private var stats = mutableStateOf("")

    override fun update(): Boolean {
        if (mod == null) {
            mod = Oxevy.moduleManager?.getModules()
                ?.filterIsInstance<me.alpha432.oxevy.features.modules.hud.MouseMovementHudModule>()
                ?.firstOrNull()
        }
        val m = mod ?: return false
        points.value = m.trail()
        stats.value = m.statsLine()
        return true
    }

    @Composable
    override fun Content() {
        val pts = points.value ?: return
        NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
            NodeColumn(3f * scale) {
                HudLine(stats.value, this@MouseMovementHud)
                NodeCanvas(PolyModifier.size(120f * scale, 46f * scale)) { x, y, w, h ->
                    rect(x, y, w, h, PolyColor(0x660A0A12.toInt()), 4f)
                    var i = 0
                    while (i + 3 < pts.size) {
                        line(x + pts[i] * w, y + pts[i + 1] * h, x + pts[i + 2] * w, y + pts[i + 3] * h, PolyColor(0xFF00FF66.toInt()), 1.5f)
                        i += 2
                    }
                }
            }
        }
    }
}

private class PlayerModelHud : OxevyHud("oxevy-hud-playermodel.json", "Player Model", Category.PLAYER) {
    override val description: String get() = "Your skin's head."

    @Composable
    override fun Content() {
        val player = mc().player ?: return
        val face = McPlayerFaces.face(seedOf(player.name?.string ?: "Steve")) ?: return
        val side = 40f * scale
        NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
            NodeImage(PolyModifier.size(side, side), face)
        }
    }
}

private class MusicPlayerHud : OxevyHud("oxevy-hud-musicplayer.json", "Music Player", Category.INFO) {
    override val description: String get() = "What you are listening to."

    private var mod: me.alpha432.oxevy.features.modules.hud.MusicPlayerHudModule? = null
    private var title = mutableStateOf("No media")
    private var artist = mutableStateOf("")
    private var position = mutableStateOf("0:00")
    private var length = mutableStateOf("0:00")
    private var progress = mutableStateOf(0f)
    private var cover = mutableStateOf<Pair<IntArray, Int>?>(null)

    override fun update(): Boolean {
        if (mod == null) {
            mod = Oxevy.moduleManager?.getModules()
                ?.filterIsInstance<me.alpha432.oxevy.features.modules.hud.MusicPlayerHudModule>()
                ?.firstOrNull()
        }
        val m = mod ?: return false
        val t = m.hudTitle()
        title.value = t.ifEmpty { "No media" }
        artist.value = m.hudArtist()
        position.value = m.hudPositionText()
        length.value = m.hudLengthText()
        progress.value = m.hudProgress()
        val px = m.hudCover()
        cover.value = if (px != null && px.isNotEmpty()) px to m.hudCoverSize() else null
        return true
    }

    @Composable
    override fun Content() {
        val cardW = 310f * scale
        val pad = 5f * scale
        val innerW = cardW - 2f * pad - 8f * scale
        val coverBox = 36f * scale
        val btnSmall = 20f * scale
        val btnBig = 28f * scale
        val btnGap = 3f * scale
        val btnW = btnSmall + btnGap + btnBig + btnGap + btnSmall
        NodeBox(modifier = hudBackground().background(PolyColor(0xFF12151C.toInt()), 11f)
            .width(cardW).padding(pad, 10f * scale, pad, 5f * scale)) {
            NodeColumn(8f * scale, modifier = PolyModifier.width(cardW - 2f * pad)) {
                NodeRow(9f * scale, modifier = PolyModifier.width(innerW)) {
                    val pixels = cover.value
                    if (pixels != null) {
                        NodeCanvas(PolyModifier.size(coverBox, coverBox)) { x, y, w, h ->
                            rect(x, y, w, h, PolyColor(0xFF414349.toInt()), 6f)
                            image(PolyBitmap(pixels.first.size, pixels.first.size, coverRgba(pixels.first)),
                                x, y, w, h, FilterQuality.Medium)
                        }
                    } else {
                        NodeBox(modifier = PolyModifier.size(coverBox, coverBox)
                            .background(PolyColor(0xFF414349.toInt()), 6f)
                            .align(PolyAlign.Center)) {
                            NodeText("\u266A", PolyColor(0xFFF1F2F4.toInt()), 16f, font = "poppins-medium",
                                modifier = PolyModifier.align(PolyAlign.Center))
                        }
                    }
                    NodeColumn(1f * scale, modifier = PolyModifier.width(innerW - coverBox - 9f * scale - btnW - 9f * scale)) {
                        NodeText(title.value, PolyColor(0xFFF1F2F4.toInt()), 13f, font = "poppins-medium")
                        if (artist.value.isNotBlank()) {
                            NodeText(artist.value, PolyColor(0xFFB6B8BF.toInt()), 10f, font = "poppins-medium")
                        }
                    }
                    NodeRow(btnGap) {
                        NodeBox(modifier = PolyModifier.size(btnSmall, btnSmall).align(PolyAlign.Center)) {
                            NodeMcText(text = "\u23EE", color = PolyColor(0xFFB6B8BF.toInt()), scale = scale,
                                modifier = PolyModifier.align(PolyAlign.Center))
                        }
                        NodeBox(modifier = PolyModifier.size(btnBig, btnBig)
                            .background(PolyColor(0xFF414349.toInt()), 6f).align(PolyAlign.Center)) {
                            NodeMcText(text = "\u23F8", color = PolyColor(0xFFF1F2F4.toInt()), scale = scale,
                                modifier = PolyModifier.align(PolyAlign.Center))
                        }
                        NodeBox(modifier = PolyModifier.size(btnSmall, btnSmall).align(PolyAlign.Center)) {
                            NodeMcText(text = "\u23ED", color = PolyColor(0xFFB6B8BF.toInt()), scale = scale,
                                modifier = PolyModifier.align(PolyAlign.Center))
                        }
                    }
                }
                NodeColumn(4f * scale, modifier = PolyModifier.width(innerW)) {
                    NodeRow(4f * scale, modifier = PolyModifier.width(innerW).padding(4f * scale, 0f, 4f * scale, 0f)) {
                        NodeText(position.value, PolyColor(0xFFB6B8BF.toInt()), 10f, font = "poppins-medium",
                            modifier = PolyModifier.fillWidth())
                        NodeText(length.value, PolyColor(0xFFB6B8BF.toInt()), 10f, font = "poppins-medium",
                            modifier = PolyModifier.align(PolyAlign.Right))
                    }
                    NodeCanvas(PolyModifier.size(innerW, 5f * scale)) { x, y, w, h ->
                        rect(x, y, w, h, PolyColor(0xFF414349.toInt()), 3f)
                        rect(x, y, w * progress.value.coerceIn(0f, 1f), h, PolyColor(0xFFB7BAC2.toInt()), 3f)
                    }
                }
            }
        }
    }
}

private fun coverRgba(pixels: IntArray): ByteArray {
    val out = ByteArray(pixels.size * 4)
    for (i in pixels.indices) {
        val c = pixels[i]
        out[i * 4] = (c and 0xFF).toByte()
        out[i * 4 + 1] = (c ushr 8 and 0xFF).toByte()
        out[i * 4 + 2] = (c ushr 16 and 0xFF).toByte()
        out[i * 4 + 3] = (c ushr 24 and 0xFF).toByte()
    }
    return out
}

private class LyricsHud : OxevyHud("oxevy-hud-lyrics.json", "Lyrics", Category.INFO) {
    override val description: String get() = "Track title and synced lyrics."

    // Karaoke highlight moves word by word, so re-poll every frame; update() is cheap
    // (atomic reads + string compares) and recomposition only fires when a value changes.
    // 1ns "throttle" = every frame without tripping the manager's frequency==0 warning.
    override fun updateFrequency(): Long = 1L

    private var mod: me.alpha432.oxevy.features.modules.hud.MusicPlayerHudModule? = null
    private var header = mutableStateOf("")
    private var time = mutableStateOf("")
    private var progress = mutableStateOf(0f)
    private var prevLine = mutableStateOf("")
    private var line = mutableStateOf("")
    private var wordIndex = mutableStateOf(-1)
    private var nextLine = mutableStateOf("")
    private var status = mutableStateOf("")
    private var hasLyrics = mutableStateOf(false)
    /** When the current line appeared; drives the per-frame fade-in via a live modifier. */
    private var lineStampNanos = System.nanoTime()

    override fun update(): Boolean {
        if (mod == null) {
            mod = Oxevy.moduleManager?.getModules()
                ?.filterIsInstance<me.alpha432.oxevy.features.modules.hud.MusicPlayerHudModule>()
                ?.firstOrNull()
        }
        val m = mod ?: return false
        var changed = false
        val t = m.lyricsTitle()
        val a = m.lyricsArtist()
        val header = buildString {
            if (t.isNotBlank()) append(t)
            if (a.isNotBlank()) { if (isNotEmpty()) append(" \u00B7 "); append(a) }
        }
        val l = if (m.lyricsHasLyrics()) m.lyricsFullLine() else ""
        val w = m.lyricsCurrentWordIndex()
        val s = m.lyricsStatus()
        val h = m.lyricsHasLyrics()
        val p = m.lyricsNeighborLine(-1)
        val n = m.lyricsNeighborLine(1)
        val pos = m.lyricsPositionText()
        val prog = m.lyricsSongProgress()
        if (header != this.header.value) { this.header.value = header; changed = true }
        if (pos != time.value) { time.value = pos; changed = true }
        if (prog != progress.value) { progress.value = prog; changed = true }
        if (p != prevLine.value) { prevLine.value = p; changed = true }
        if (l != line.value) { line.value = l; lineStampNanos = System.nanoTime(); changed = true }
        if (w != wordIndex.value) { wordIndex.value = w; changed = true }
        if (n != nextLine.value) { nextLine.value = n; changed = true }
        if (s != status.value) { status.value = s; changed = true }
        if (h != hasLyrics.value) { hasLyrics.value = h; changed = true }
        return changed
    }

    override fun shouldShow(): Boolean =
        header.value.isNotBlank() || status.value.isNotBlank() || line.value.isNotBlank()

    @Composable
    override fun Content() {
        val cardW = 310f * scale
        val pad = 5f * scale
        val innerW = cardW - 2f * pad
        NodeBox(modifier = hudBackground().background(PolyColor(0xFF12151C.toInt()), 11f)
            .width(cardW).padding(pad, 10f * scale, pad, 5f * scale)) {
            NodeColumn(8f * scale, modifier = PolyModifier.width(innerW)) {
                NodeRow(0f, modifier = PolyModifier.width(innerW).padding(7f * scale, 0f, 7f * scale, 0f)) {
                    NodeText(header.value.ifBlank { status.value }, PolyColor(0xFFB6B8BF.toInt()),
                        fittedSize(header.value.ifBlank { status.value }, 10f, innerW - 40f * scale),
                        font = "poppins-medium", modifier = PolyModifier.width(innerW - 40f * scale))
                    if (time.value.isNotBlank()) {
                        NodeText(time.value, PolyColor(0xFFB6B8BF.toInt()), 10f, font = "poppins-medium",
                            modifier = PolyModifier.width(40f * scale).align(PolyAlign.Right))
                    }
                }
                // Fade-in per line change; the live lambda is evaluated every render frame.
                val fade = { ((System.nanoTime() - lineStampNanos) / 250_000_000f).coerceIn(0f, 1f) }
                NodeColumn(6f * scale, modifier = PolyModifier.width(innerW).fade(fade)) {
                    if (hasLyrics.value && line.value.isNotBlank()) {
                        if (prevLine.value.isNotBlank()) {
                            NodeText(prevLine.value, PolyColor(0xFFB6B8BF.toInt()),
                                fittedSize(prevLine.value, 10f, innerW), font = "poppins-medium",
                                modifier = PolyModifier.align(PolyAlign.Center))
                        }
                        HudKaraokeLine(line.value, wordIndex.value, scale, innerW)
                        if (nextLine.value.isNotBlank()) {
                            NodeText(nextLine.value, PolyColor(0xFFB6B8BF.toInt()),
                                fittedSize(nextLine.value, 10f, innerW), font = "poppins-medium",
                                modifier = PolyModifier.align(PolyAlign.Center))
                        }
                    } else if (status.value.isNotBlank()) {
                        NodeText(status.value, PolyColor(0xFFB6B8BF.toInt()),
                            fittedSize(status.value, 13f, innerW), font = "poppins-medium",
                            modifier = PolyModifier.align(PolyAlign.Center))
                    }
                }
                NodeCanvas(PolyModifier.size(innerW, 5f * scale)) { x, y, w, h ->
                    rect(x, y, w, h, PolyColor(0xFF414349.toInt()), 3f)
                    rect(x, y, w * progress.value.coerceIn(0f, 1f), h, PolyColor(0xFFB7BAC2.toInt()), 3f)
                }
            }
        }
    }
}

/** Shrinks the font size so [text] fits [maxWidth]; never scales below 6px. */
private fun fittedSize(text: String, base: Float, maxWidth: Float, font: String = "poppins-medium"): Float {
    if (text.isBlank() || maxWidth <= 0f) return base
    val width = PolyFont(font, base).measureTextWidth(text)
    return if (width <= maxWidth || width <= 0f) base else (base * maxWidth / width).coerceAtLeast(6f)
}

/** Lyrics karaoke row: past words dim, current word in a badge, future words dim.
 *  The whole row is scaled down so long lines never leave the card frame. */
@Composable
private fun HudKaraokeLine(text: String, index: Int, scale: Float, maxWidth: Float) {
    val words = text.split(" ").filter { it.isNotBlank() }
    if (words.isEmpty()) return
    val current = if (index in words.indices) index else 0
    val past = words.take(current).joinToString(" ")
    val currentWord = words[current]
    val future = words.drop(current + 1).joinToString(" ")
    val font = "poppins-medium"
    val base = 13f
    val measure = PolyFont(font, base)
    val badgePad = 8f * scale
    val total = measure.measureTextWidth(past) + measure.measureTextWidth(currentWord) +
        measure.measureTextWidth(future) + badgePad + 8f * scale +
        (if (current > 0) 4f * scale else 0f) + (if (future.isNotEmpty()) 4f * scale else 0f)
    val size = if (total > maxWidth) (base * maxWidth / total).coerceAtLeast(6f) else base
    NodeRow(4f * scale, modifier = PolyModifier.align(PolyAlign.Center)) {
        if (past.isNotEmpty()) {
            NodeText(past, PolyColor(0xFFB6B8BF.toInt()), size, font = font)
        }
        NodeBox(modifier = PolyModifier.background(PolyColor(0xFF414349.toInt()), 4f)
            .padding(4f * scale, 2f * scale, 4f * scale, 2f * scale)) {
            NodeText(currentWord, PolyColor(0xFFF1F2F4.toInt()), size, font = font)
        }
        if (future.isNotEmpty()) {
            NodeText(future, PolyColor(0xFFB6B8BF.toInt()), size, font = font)
        }
    }
}

private class InventoryHud : OxevyHud("oxevy-hud-inventory.json", "Inventory", Category.PLAYER) {
    override val description: String get() = "A view of your inventory."
    private var items = mutableStateOf(emptyList<ItemStack>())

    override fun update(): Boolean {
        val player = mc().player ?: return false
        val next = player.inventory.nonEquipmentItems.toList()
        if (next == items.value) return false
        items.value = next
        return true
    }

    @Composable
    override fun Content() {
        val icon = 16f * scale
        NodeBox(modifier = hudBackground().background(CARD, CARD_RADIUS).padding(padLeft, padTop, padRight, padBottom)) {
            NodeColumn(2f * scale) {
                for (rowIndex in 0 until 3) key("row$rowIndex") {
                    NodeRow(2f * scale) {
                        for (col in 0 until 9) key("slot$rowIndex$col") {
                            NodeMcItemIcon(items.value.getOrNull(rowIndex * 9 + col) ?: ItemStack.EMPTY, icon, PolyModifier)
                        }
                    }
                }
            }
        }
    }
}
