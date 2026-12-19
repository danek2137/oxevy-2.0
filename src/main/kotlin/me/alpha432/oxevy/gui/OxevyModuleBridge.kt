@file:OptIn(ExperimentalOneConfigUiApi::class)

package me.alpha432.oxevy.gui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import me.alpha432.oxevy.Oxevy
import me.alpha432.oxevy.features.modules.Module
import me.alpha432.oxevy.features.settings.Setting
import org.apache.logging.log4j.LogManager
import org.polyfrost.oneconfig.api.config.v1.Config
import org.polyfrost.oneconfig.api.config.v1.Properties
import org.polyfrost.oneconfig.api.config.v1.Property
import org.polyfrost.oneconfig.api.config.v1.Tree
import org.polyfrost.oneconfig.api.config.v1.Visualizer
import org.polyfrost.oneconfig.api.toggle.v1.ModToggle
import org.polyfrost.oneconfig.api.ui.v1.ExperimentalOneConfigUiApi
import org.polyfrost.oneconfig.api.ui.v1.ModToggles
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI
import org.polyfrost.oneconfig.api.ui.v1.components.ProvidePopupSounds
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPage
import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages
import org.polyfrost.oneconfig.api.ui.v1.page.PageGroup
import org.polyfrost.oneconfig.api.ui.v1.page.PageText
import org.polyfrost.oneconfig.internal.ui.api.ConfigRegistry
import org.polyfrost.oneconfig.internal.ui.api.ConfigSource
import org.polyfrost.oneconfig.internal.ui.api.TreeConfigData
import org.polyfrost.oneconfig.internal.ui.screens.ConfigScreen
import org.polyfrost.oneconfig.internal.ui.screens.ModCard


/**
 * Bridges the legacy module system (me.alpha432.oxevy) into the OneConfig UI:
 * a "ClickGUI" page lists every module with the legacy categories as tabs, the
 * sidebar gets one page per category, and each module gets a card with a master
 * switch and a favorite star on the OneConfig Mods page.
 */
object OxevyModuleBridge {
    private val logger = LogManager.getLogger("Oxevy/ModuleBridge")

    // blank title: the box logo at the top of the sidebar is the group's identity
    private val GROUP = PageGroup.create("oxevy:modules", PageText.literal(" "), 50)
    const val PAGE_ID = "oxevy:clickgui"

    private var registered = false
    private var pageRef: OneConfigPage? = null

    /** Sidebar order the user asked for: client, hud, combat, movement, misc, player, render. */
    private val SIDEBAR_ORDER = listOf(
        Module.Category.CLIENT,
        Module.Category.HUD,
        Module.Category.BARITONE,
        Module.Category.COMBAT,
        Module.Category.MOVEMENT,
        Module.Category.MISC,
        Module.Category.PLAYER,
        Module.Category.RENDER,
    )

    private var cardsByCategory: Map<Module.Category, List<TreeConfigData>> = emptyMap()

    /** The ClickGUI overview page, or null when the bridge could not register. */
    @JvmStatic
    fun clickGuiPage(): OneConfigPage? = pageRef

    @JvmStatic
    fun register() {
        if (registered) return
        registered = true
        val manager = Oxevy.moduleManager
        if (manager == null) {
            logger.warn("Module manager not initialized; ClickGUI bridge skipped")
            return
        }
        val modules = manager.getModules().filter { !it.hidden }
        val cards = LinkedHashMap<Module.Category, MutableList<TreeConfigData>>()

        // one card per module; clicking it opens the module's own settings page
        // (hidden OneConfigPage) instead of a ConfigRegistry lookup
        val modulePages = HashMap<String, OneConfigPage>()
        for (module in modules) {
            val tree = moduleCardTree(module)
            val id = tree.id!!
            val page = object : OneConfigPage(
                "oxevy:module-" + slug(module.getName()),
                PageText.literal(module.getDisplayName()),
                "assets/oxevy/modicons/modules/" + slug(module.getName()) + ".svg",
                GROUP,
            ) {
                override val showInSidebar: Boolean get() = false

                @Composable
                override fun Content() = ModuleSettingsPage(tree)
            }
            modulePages[id] = page
            OneConfigPages.registerIfAbsent(page)
            ModToggles.register(
                id,
                ModToggle.of({ module.isEnabled }, { enabled -> setEnabled(module, enabled) }),
            )
            val data = TreeConfigData(tree, ConfigSource.OC, { OneConfigUI.open(modulePages[id]!!) })
            ConfigRegistry.register(data)
            cards.getOrPut(module.getCategory()) { ArrayList() } += data
        }
        cardsByCategory = cards

        // overview page: every module in one grid
        val overview = object : OneConfigPage(PAGE_ID, PageText.literal("ClickGUI"), "assets/oxevybundle/brand/oxevybundle.svg", GROUP) {
            @Composable
            override fun Content() = ModuleGridPage(list = cards.values.flatten())
        }
        pageRef = overview
        OneConfigPages.register(overview)

        // one sidebar page per category, each looking like the Mods grid
        for (category in SIDEBAR_ORDER) {
            val pageCards = cards[category].orEmpty()
            if (pageCards.isEmpty()) continue
            OneConfigPages.register(
                object : OneConfigPage(
                    "oxevy:category-" + slug(category.name),
                    PageText.literal(category.getName()),
                    categoryIcon(category),
                    GROUP,
                ) {
                    override val order: Int get() = SIDEBAR_ORDER.indexOf(category) * 10 + 10

                    @Composable
                    override fun Content() = ModuleGridPage(list = pageCards)
                },
            )
        }
        logger.info("Bridged {} client modules into Oxevy", cards.values.sumOf { it.size })
    }

    private fun setEnabled(module: Module, enabled: Boolean) {
        if (enabled && !module.isEnabled()) module.enable() else if (!enabled && module.isEnabled()) module.disable()
    }

    private fun moduleCardTree(module: Module): Tree {
        val tree = Tree.tree("oxevy:module:" + slug(module.getName()))
        tree.setTitle(module.getDisplayName())
        val description = module.getDescription()
        if (!description.isNullOrBlank()) tree.addMetadata("mod_card_description", description)
        tree.addMetadata("category", ocCategory(module.getCategory()))
        tree.addMetadata("icon_path", "assets/oxevy/modicons/modules/" + slug(module.getName()) + ".svg")
        // editable even while the module is switched off (classic ClickGUI behaviour)
        tree.addMetadata("lockExempt", true)
        tree.put(enabledProp(module))
        for (prop in moduleProps(module)) tree.put(prop)
        return tree
    }

    private fun enabledProp(module: Module): Property<Boolean> =
        Properties.functional<Boolean>(
            { module.isEnabled },
            { value -> setEnabled(module, value) },
            "enabled", "Enabled", "Turn this module on or off",
        ).apply { addMetadata("visualizer", Visualizer.SwitchVisualizer::class.java) }

    private fun moduleProps(module: Module): List<Property<*>> =
        module.settings.mapNotNull { settingProp(it) }

    @Suppress("UNCHECKED_CAST")
    private fun settingProp(setting: Setting<*>): Property<*>? {
        val value = setting.getValue() ?: return null
        val name = setting.getName()
        val description = setting.getDescription().takeIf { it.isNotBlank() }
        val typed = setting as Setting<Any>
        return when {
            setting.isButtonSetting() -> Properties.functional<Runnable>(
                { setting.getValue() as Runnable },
                { _: Runnable -> },
                "button", name, description, Runnable::class.java,
            ).apply {
                addMetadata("visualizer", Visualizer.ButtonVisualizer::class.java)
                addMetadata("runnable", setting.getValue() as Runnable)
            }

            value is Boolean -> Properties.functional<Boolean>(
                { setting.getValue() as Boolean },
                { v -> typed.setValue(v) },
                slug(name), name, description,
            ).apply { addMetadata("visualizer", Visualizer.SwitchVisualizer::class.java) }

            value is Number -> Properties.functional(
                { setting.getValue() as Number },
                { v -> typed.setValue(numberLike(setting.getValue(), v)) },
                slug(name), name, description, setting.getValue().javaClass as Class<Number>,
            ).apply {
                addMetadata(
                    "visualizer",
                    if (setting.hasRestriction()) Visualizer.SliderVisualizer::class.java else Visualizer.NumberVisualizer::class.java,
                )
                if (setting.hasRestriction()) {
                    (setting.getMin() as? Number)?.let { addMetadata("min", it.toFloat()) }
                    (setting.getMax() as? Number)?.let { addMetadata("max", it.toFloat()) }
                }
            }

            setting.isEnumSetting() -> Properties.functional(
                { setting.getValue() as Enum<*> },
                { v -> typed.setValue(v) },
                slug(name), name, description, setting.getValue().javaClass,
            ).apply {
                addMetadata("visualizer", Visualizer.DropdownVisualizer::class.java)
                addMetadata("options", (setting.getValue() as Enum<*>).javaClass.enumConstants.map { it.name })
            }

            value is String -> Properties.functional(
                { setting.getValue() as String },
                { v -> typed.setValue(v) },
                slug(name), name, description, String::class.java,
            ).apply { addMetadata("visualizer", Visualizer.TextVisualizer::class.java) }

            else -> null // Bind, Color and Vector2f keep their legacy editors for now
        }
    }

    private fun numberLike(current: Any, input: Number): Any = when (current) {
        is Int -> input.toInt()
        is Long -> input.toLong()
        is Double -> input.toDouble()
        else -> input.toFloat()
    }

    private fun ocCategory(category: Module.Category): Config.Category = when (category) {
        Module.Category.RENDER -> Config.Category.VISUALS
        Module.Category.HUD -> Config.Category.HUD
        Module.Category.COMBAT, Module.Category.MISC -> Config.Category.UTILITY
        Module.Category.MOVEMENT, Module.Category.PLAYER -> Config.Category.QOL
        Module.Category.CLIENT, Module.Category.BARITONE -> Config.Category.OTHER
    }

    private fun categoryIcon(category: Module.Category): String = when (category) {
        Module.Category.CLIENT -> "assets/oxevybundle/modicons/oxevybundle.svg"
        Module.Category.HUD -> "hud"
        Module.Category.COMBAT -> "assets/oxevybundle/modicons/crosshairtweaks.svg"
        Module.Category.MOVEMENT -> "assets/oxevybundle/modicons/scrolltweaks.svg"
        Module.Category.MISC -> "assets/oxevybundle/modicons/tipper.svg"
        Module.Category.PLAYER -> "assets/oxevybundle/mainmenu/user-01.svg"
        Module.Category.RENDER -> "paintbrush"
        Module.Category.BARITONE -> "assets/oxevybundle/modicons/scrolltweaks.svg"
    }

    // '+' is spelled out so names like "BaseFinder+" don't collide with "BaseFinder"
    private fun slug(input: String): String = input.trim().lowercase().replace("+", "plus").replace(Regex("[^a-z0-9]+"), "-").trim('-')
}

/** A module's settings page: the module tree rendered by OneConfig's config screen. */
@Composable
private fun ModuleSettingsPage(tree: Tree) {
    ProvidePopupSounds(false) {
        ConfigScreen(tree, pageKey = "oxevy/module/" + (tree.id ?: ""))
    }
}

/** A Mods-page-style grid of module cards: wide cards, corner toggle, favorite star. */
@Composable
private fun ModuleGridPage(list: List<TreeConfigData>) {
    ProvidePopupSounds(false) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            verticalArrangement = Arrangement.spacedBy(19.dp),
            horizontalArrangement = Arrangement.spacedBy(19.dp),
            // bottom padding keeps the last row above the shell dock so it can be scrolled into view
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 96.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(list, key = { it.id }) { mod ->
                ModCard(mod, hoverHint = true)
            }
        }
    }
}
