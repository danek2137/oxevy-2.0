package com.oxevy.bundle.client

import com.oxevy.bundle.client.lobby.StartupSounds
import com.oxevy.bundle.libs.ktor.client.HttpClient
import com.oxevy.bundle.libs.ktor.client.engine.cio.CIO
import com.oxevy.bundle.libs.ktor.client.plugins.ClientRequestException
import com.oxevy.bundle.libs.ktor.client.plugins.HttpRequestRetry
import com.oxevy.bundle.libs.ktor.client.plugins.HttpResponseValidator
import com.oxevy.bundle.libs.ktor.client.plugins.HttpTimeout
import com.oxevy.bundle.libs.ktor.client.plugins.ServerResponseException
import com.oxevy.bundle.libs.ktor.client.plugins.contentnegotiation.ContentNegotiation
import com.oxevy.bundle.libs.ktor.client.plugins.defaultRequest
import com.oxevy.bundle.libs.ktor.client.plugins.websocket.WebSockets
import com.oxevy.bundle.libs.ktor.client.statement.bodyAsText
import com.oxevy.bundle.libs.ktor.client.statement.request
import com.oxevy.bundle.libs.ktor.http.HttpMethod
import com.oxevy.bundle.libs.ktor.http.HttpStatusCode
import com.oxevy.bundle.libs.ktor.http.Url
import com.oxevy.bundle.libs.ktor.http.userAgent
import com.oxevy.bundle.libs.ktor.serialization.kotlinx.json.json
import net.minecraft.client.Minecraft
import org.apache.logging.log4j.LogManager
import com.oxevy.bundle.OxevyBundleConstants
import com.oxevy.bundle.client.cosmetics.CosmeticAssetCache
import com.oxevy.bundle.client.cosmetics.CosmeticCatalog
import com.oxevy.bundle.client.cosmetics.CosmeticLoadProgress
import com.oxevy.bundle.client.cosmetics.CosmeticService
import com.oxevy.bundle.client.cosmetics.CosmeticSync
import com.oxevy.bundle.client.featured.FeaturedServers
import com.oxevy.bundle.client.features.AdaptiveBlurDefaults
import com.oxevy.bundle.client.features.AdvancedModCards
import com.oxevy.bundle.client.features.BadMods
import com.oxevy.bundle.client.features.DefaultModOrder
import com.oxevy.bundle.client.features.PylonRawInput
import com.oxevy.bundle.client.features.DefaultSettings
import com.oxevy.bundle.client.features.GenericModNames
import com.oxevy.bundle.client.features.JvmAdvisor
import com.oxevy.bundle.client.features.StartupTimeNotice
import com.oxevy.bundle.client.features.ModpackDiff
import com.oxevy.bundle.client.features.OnboardingFeatures
import com.oxevy.bundle.client.gui.PauseMenuPanel
import com.oxevy.bundle.client.gui.VanillaMenuButton
import com.oxevy.bundle.client.gui.preview.PlayerPreviewRenderer
import com.oxevy.bundle.client.host.HostWorldManager
import com.oxevy.bundle.client.launcher.SessionAccounts
import com.oxevy.bundle.client.launcher.SessionRefresh
import com.oxevy.bundle.client.legal.LegalDocuments
import com.oxevy.bundle.client.network.http.MinecraftLoginGate
import com.oxevy.bundle.client.network.http.PolyAuthorization
import com.oxevy.bundle.client.network.p2p.P2PSessionManager
import com.oxevy.bundle.client.network.websocket.PolyConnection
import com.oxevy.bundle.client.network.websocket.ServerboundPacket
//? if > 1.8.9
import com.oxevy.bundle.client.pets.PetEntities
import com.oxevy.bundle.client.privacy.PrivacyEnforcement
import com.oxevy.bundle.client.privacy.PrivacyGate
import com.oxevy.bundle.client.privacy.RichTextPrivacy
import com.oxevy.bundle.client.social.DiscordLink
import com.oxevy.bundle.client.social.FriendsRepository
import com.oxevy.bundle.client.social.GroupsRepository
import com.oxevy.bundle.client.serverapi.OxevyBundleServerApi
import com.oxevy.bundle.client.social.SessionsRepository
import com.oxevy.bundle.client.party.Parties
import com.oxevy.bundle.client.party.PartyRepository
import com.oxevy.bundle.client.stats.PlaySessions
import com.oxevy.bundle.client.status.StatusPage
import com.oxevy.bundle.client.utils.ClientPlatform
import com.oxevy.bundle.client.utils.runSuspendCatching
import com.oxevy.bundle.privacy.PrivacyConsent
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import me.alpha432.oxevy.gui.OxevyUiIntegration
import com.oxevy.bundle.client.gui.OxevyHudBridge
import me.alpha432.oxevy.gui.OxevyModuleBridge
import com.oxevy.bundle.client.gui.registerOxevyBundlePixelIcons
import com.oxevy.bundle.client.gui.screens.settings.OxevyBundleSettingsPages
import com.oxevy.bundle.client.gui.screens.settings.ArgentumSettingsPages
import com.oxevy.bundle.client.gui.screens.settings.SodiumSettingsPages
import com.oxevy.bundle.client.gui.widgets.ShellWidgetRegistry

//? if wwaypoints
import com.oxevy.bundle.compat.WWaypointsCompat

//? if >= 1.21.11 {
import com.oxevy.bundle.client.gui.panorama.CustomPanorama
//?}

//? if < 1.21.4 && > 1.8.9
/*import com.oxevy.bundle.client.lobby.LobbyPipelines*/

object OxevyBundleClient {
    private val LOGGER = LogManager.getLogger(OxevyBundleConstants.NAME)
    private val cosmeticsRefreshInProgress = AtomicBoolean(false)
    private val cosmeticsRefreshQueued = AtomicBoolean(false)

    private val EXCEPTION_HANDLER = CoroutineExceptionHandler { _, throwable ->
        LOGGER.error("Uncaught exception in Oxevy bundle coroutine", throwable)
    }

    @JvmField val SCOPE = CoroutineScope(SupervisorJob() + Dispatchers.Default + EXCEPTION_HANDLER)

    @JvmField val JSON = Json {
        prettyPrint = true
        isLenient = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @JvmField val HTTP = HttpClient(CIO) {
        defaultRequest {
            userAgent("${OxevyBundleConstants.NAME}/${OxevyBundleConstants.VERSION}")
        }

        install(ContentNegotiation) {
            json(JSON)
        }

        install(HttpTimeout) {
            connectTimeoutMillis = 15_000
            socketTimeoutMillis = 30_000
        }

        install(HttpRequestRetry) {
            maxRetries = 2
            retryIf { _, _ -> false }
            retryOnExceptionIf { request, cause ->
                cause is IOException && (request.method == HttpMethod.Get || request.method == HttpMethod.Head)
            }
            constantDelay(millis = 250, randomizationMs = 250)
        }

        install(WebSockets) {
            pingIntervalMillis = 15_000
        }

        install(PrivacyGate)

        HttpResponseValidator {
            validateResponse { response ->
                val status = response.status
                // Only 4xx and 5xx are failures 1xx like the 101 WebSocket upgrade and 3xx are not
                if (status.value < HttpStatusCode.BadRequest.value) return@validateResponse
                if (status == HttpStatusCode.Unauthorized) return@validateResponse
                if (response.request.url.host != apiHost()) return@validateResponse

                val text = runSuspendCatching { response.bodyAsText() }.getOrDefault("")
                throw if (status.value >= 500) {
                    ServerResponseException(response, text)
                } else {
                    ClientRequestException(response, text)
                }
            }
        }
    }

    private fun apiHost(): String? =
        runCatching { Url(OxevyBundleConfig.apiUrl.url).host }.getOrNull()

    private inline fun step(name: String, block: () -> Unit) {
        runCatching(block).onFailure { error ->
            LOGGER.error("Oxevy bundle init step '{}' failed; continuing without it", name, error)
        }
    }

    fun initialize() {
        step("sentry") { OxevyBundleSentry.initialize() }
        step("crash outcome tracker") { CrashOutcomeTracker.installHeartbeat() }
        step("crash log upload") { SCOPE.launch(Dispatchers.IO) { OxevyBundleCrashLogUploader.uploadPending() } }
        step("pause screen config preload") { OxevyBundlePauseConfig.preload() }
        step("lobby config preload") { OxevyBundleLobbyConfig.preload() }
        step("party config preload") { OxevyBundlePartyConfig.preload() }
        step("config preload") { OxevyBundleConfig.preload() }
        step("main menu config preload") { OxevyBundleMainMenuConfig.preload() }
        step("screens config preload") { OxevyBundleScreensConfig.preload() }
        step("startup sounds") { StartupSounds.prepare() }
        step("cosmetics config preload") { OxevyBundleCosmeticsConfig.preload() }
        step("pylon raw input") { PylonRawInput.initialize() }
        step("privacy enforcement") { PrivacyEnforcement.syncConfig() }
        step("legal documents") {
            if (PrivacyConsent.state() == PrivacyConsent.State.ACCEPTED && !PrivacyConsent.managedByLauncher) {
                SCOPE.launch(Dispatchers.IO) { LegalDocuments.load() }
            }
        }
        step("rich text privacy") { RichTextPrivacy.warmUp() }
        step("default settings") { DefaultSettings.initialize() }
        step("pixel icons") { registerOxevyBundlePixelIcons() }
        step("oneconfig ui") { OxevyUiIntegration.register() }
        step("client modules") { OxevyModuleBridge.register() }
        step("client hud bridge") { OxevyHudBridge.register() }
        step("sodium settings") { SodiumSettingsPages.register() }
        step("argentum settings") { ArgentumSettingsPages.register() }
        step("oxevybundle settings") { OxevyBundleSettingsPages.register() }
        step("widgets") { ShellWidgetRegistry.registerBuiltIns() }
        step("default mod order") { DefaultModOrder.initialize() }
        step("advanced mod cards") { AdvancedModCards.initialize() }
        step("generic mod names") { GenericModNames.initialize() }
        step("onboarding") { OnboardingFeatures.initialize() }
        //? if < 1.21.4 && > 1.8.9
        /*step("lobby shaders") { LobbyPipelines.register() }*/
        step("adaptive blur") { AdaptiveBlurDefaults.initialize() }
        step("jvm advisor") { JvmAdvisor.initialize() }
        step("startup time notice") { StartupTimeNotice.register() }
        step("modpack diff") { ModpackDiff.logAsync() }
        step("bad mods") { BadMods.checkAsync() }
        step("login gate") { MinecraftLoginGate.register() }
        step("session refresh") { SessionRefresh.register() }
        step("featured servers") { FeaturedServers.warmUp() }
        step("status page") { StatusPage.start() }
        step("oxevybundle server api") { OxevyBundleServerApi.initialize() }
        //? if wwaypoints
        step("wwaypoints compat") { WWaypointsCompat.initialize() }

        //? if >= 1.21.1 || = 1.8.9
        step("early init CosmeticSync") { CosmeticSync.earlyInitialize() }
        step("early init FriendsRepository") { FriendsRepository.earlyInitialize() }
        step("early init GroupsRepository") { GroupsRepository.earlyInitialize() }
        // global chat is disabled for now
        // step("early init GlobalChatRepository") { GlobalChatRepository.earlyInitialize() }
        step("early init SessionsRepository") { SessionsRepository.earlyInitialize() }
        step("early init P2PSessionManager") { P2PSessionManager.earlyInitialize() }
        step("parties") { Parties.initialize() }

        //? if >= 1.21.1
        step("pet entities") { PetEntities.register() }
        //? if = 1.21.1 || >= 1.21.8
        step("player preview") { PlayerPreviewRenderer.initialize() }
        step("vanilla menu button") { VanillaMenuButton.register() }
        step("pause menu panel") { PauseMenuPanel.register() }

        step("websocket") {
            PolyConnection.initialize {
                LOGGER.info("Connected to Oxevy bundle WebSocket server.")

                SCOPE.launch {
                    PolyConnection.sendPacket(ServerboundPacket.GetActiveCosmetics(ClientPlatform.localPlayerUuid().toString()))
                    //? if >= 1.21.1 || = 1.8.9
                    CosmeticSync.resubscribeVisiblePlayers()
                    if (Minecraft.getInstance().player != null) {
                        refreshCosmetics()
                    }

                    FriendsRepository.refreshAll()
                    GroupsRepository.refreshGroups()
                    // GlobalChatRepository.refreshHistory() // Global chat is disabled for now.
                    SessionsRepository.refreshIncoming()
                    PartyRepository.refresh()
                    DiscordLink.refresh()
                }
            }
        }

        step("session accounts") { SessionAccounts.capture() }
        step("play sessions") { PlaySessions.initialize() }

        step("cosmetics prefetch") { refreshCosmetics() }
        step("commands") { OxevyBundleCommands.register() }
        step("host world") { HostWorldManager.registerLanPublishHook() }
        //? if >= 1.21.11
        step("panorama") { CustomPanorama.initialize() }
    }

    // Full reset of auth caches and API data
    fun refresh() {
        if (!PrivacyConsent.allowsOnlineServices()) return
        LOGGER.info("Refreshing Oxevy bundle Client...")

        SCOPE.launch {
            runSuspendCatching { PolyAuthorization.reset() }

            runCatching {
                CosmeticCatalog.reset()
                CosmeticAssetCache.reset()
            }

            runCatching { PolyConnection.reconnect() }
            runCatching { P2PSessionManager.reconnect() }
            runCatching { FeaturedServers.refresh(force = true) }

            refreshCosmeticsInternal()
        }
    }

    // Refetches cosmetics without wiping auth or caches
    fun refreshCosmetics() {
        if (!PrivacyConsent.allowsOnlineServices()) return
        if (!cosmeticsRefreshInProgress.compareAndSet(false, true)) {
            cosmeticsRefreshQueued.set(true)
            return
        }

        SCOPE.launch {
            try {
                do refreshCosmeticsInternal() while (cosmeticsRefreshQueued.getAndSet(false))
            } finally {
                cosmeticsRefreshInProgress.set(false)
            }
            if (cosmeticsRefreshQueued.get()) refreshCosmetics()
        }
    }

    // Covers a command running before the join refresh finishes
    fun refreshCosmeticsIfNeeded() {
        if (!PrivacyConsent.allowsOnlineServices()) return
        if (CosmeticCatalog.ownedIds().isNotEmpty() || CosmeticCatalog.allDefinitions().isNotEmpty()) {
            CosmeticLoadProgress.markLoaded()
            return
        }
        refreshCosmetics()
    }

    private suspend fun refreshCosmeticsInternal() {
        LOGGER.info("Refreshing cosmetics catalog and player data...")
        CosmeticLoadProgress.beginRefresh()

        try {
            runSuspendCatching { CosmeticCatalog.refreshCatalog() }
                .onFailure { LOGGER.error("Cosmetic catalog refresh failed", it) }
            runSuspendCatching { CosmeticCatalog.refreshPlayer() }
                .onFailure { LOGGER.error("Player cosmetics refresh failed", it) }
            //? if >= 1.21.1 {
            runSuspendCatching { CosmeticService.syncLocalActive() }
                .onFailure { LOGGER.error("Local active cosmetics sync failed", it) }
            //?} else {
            /*CosmeticCatalog.applyRemoteEquipped(ClientPlatform.localPlayerUuid(), CosmeticCatalog.localEquipped().equipped)
            runCatching { CosmeticSync.applyLocalActiveFromCatalog() }
                .onFailure { LOGGER.error("Local active cosmetics apply failed", it) }
            *///?}
        } finally {
            CosmeticLoadProgress.onMetadataComplete()
        }
    }
}
