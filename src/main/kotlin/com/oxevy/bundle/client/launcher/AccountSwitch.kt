package com.oxevy.bundle.client.launcher

//? if > 1.8.9 {
import com.mojang.authlib.minecraft.UserApiService
//? if >= 26.3 {
/*import com.mojang.authlib.services.MinecraftServicesDiscoveryService
import com.mojang.authlib.services.ProfileResult
*///?} else {
import com.mojang.authlib.yggdrasil.ProfileResult
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService
//?}
import net.minecraft.client.Minecraft
import net.minecraft.client.User
import net.minecraft.client.multiplayer.ProfileKeyPairManager
//?} else {
/*import com.mojang.authlib.GameProfile
import com.mojang.util.UUIDTypeAdapter
import net.minecraft.client.Minecraft
import net.minecraft.client.Session
*///?}
import org.apache.logging.log4j.LogManager
import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.cosmetics.LocalAccountSkin
import com.oxevy.bundle.client.cosmetics.MojangSkinService
import com.oxevy.bundle.client.gui.lobbyshell.LobbyRealms
import com.oxevy.bundle.client.utils.ClientPlatform
//? if > 1.8.9
import com.oxevy.bundle.compat.AccountSwitchCompat
import com.oxevy.bundle.mixin.client.access.MinecraftAccessor
//? if > 1.8.9
import com.oxevy.bundle.mixin.client.access.UserAccessor
import java.util.UUID
import java.util.concurrent.CompletableFuture

object AccountSwitch {
    private val LOGGER = LogManager.getLogger("Oxevy bundle/Accounts")

    fun apply(account: LauncherAccountStore.StoredAccount): Boolean = runCatching {
        val newId = LauncherAccountStore.parseUuid(account.id) ?: error("bad account id ${account.id}")
        val microsoft = account.kind.equals("microsoft", ignoreCase = true)
        //? if > 1.8.9 {
        val profile = fetchProfile(newId)
        val userApiService = createUserApiService(account.accessToken, microsoft)
        val userProperties = fetchUserProperties(userApiService)

        val switched = ClientPlatform.runOnMainSync {
            val mc = Minecraft.getInstance()
            val user = mc.user
            val previousId = user.profileId
            mutateUser(user, account.username, newId, account.accessToken)

            val accessor = mc as MinecraftAccessor
            accessor.`oxevybundle$setUser`(user)
            //? if >= 26.3 {
            /*// profileFuture now holds services.ProfileResult; the mixin accessor still
            // names the removed yggdrasil type, so invoke the erased method reflectively.
            MinecraftAccessor::class.java
                .getMethod("oxevybundle\$setProfileFuture", CompletableFuture::class.java)
                .invoke(accessor, CompletableFuture.completedFuture(profile))
            *///?} else {
            accessor.`oxevybundle$setProfileFuture`(CompletableFuture.completedFuture(profile))
            //?}
            accessor.`oxevybundle$setUserApiService`(userApiService)
            userProperties?.let { accessor.`oxevybundle$setUserPropertiesFuture`(CompletableFuture.completedFuture(it)) }
            accessor.`oxevybundle$setProfileKeyPairManager`(keyPairManager(mc, user, userApiService, microsoft))
            LocalAccountSkin.onAccountSwitched(newId, profile?.profile())
            AccountSwitchCompat.notifySwitch(user.profileId, user.name, user.accessToken)
            previousId != newId
        }
        //?} else {
        /*val profile = fetchProfile(GameProfile(newId, account.username))
        val switched = ClientPlatform.runOnMainSync {
            val mc = Minecraft.getInstance()
            val previousId = mc.session.profile.id
            val accessor = mc as MinecraftAccessor
            accessor.`oxevybundle$setSession`(
                Session(account.username, UUIDTypeAdapter.fromUUID(newId), account.accessToken, if (microsoft) "mojang" else "legacy"),
            )
            accessor.`oxevybundle$getProfileProperties`().apply {
                clear()
                profile?.let { putAll(it.properties) }
            }
            LocalAccountSkin.onAccountSwitched(newId, profile)
            previousId != newId
        }
        *///?}
        if (switched) {
            MojangSkinService.clearLocalOverride()
            OxevyBundleClient.refresh()
        }
        LobbyRealms.onAccountSwitched()
        true
    }.getOrElse {
        LOGGER.error("Failed to switch account in-session", it)
        false
    }

    //? if > 1.8.9 {
    private fun mutateUser(user: User, name: String, uuid: UUID, accessToken: String) {
        val accessor = user as UserAccessor
        accessor.setName(name)
        accessor.setUuid(uuid)
        accessor.setAccessToken(accessToken)
    }

    private fun createUserApiService(accessToken: String, microsoft: Boolean): UserApiService {
        if (!microsoft) return UserApiService.OFFLINE
        return runCatching {
            //? if >= 26.3 {
            /*MinecraftServicesDiscoveryService.create(Minecraft.getInstance().proxy, true).createUserApiService(accessToken)
            *///?} else {
            YggdrasilAuthenticationService(Minecraft.getInstance().proxy).createUserApiService(accessToken)
            //?}
        }.onFailure {
            LOGGER.warn("Could not create the user API service for the switched account", it)
        }.getOrDefault(UserApiService.OFFLINE)
    }

    private fun fetchUserProperties(service: UserApiService): UserApiService.UserProperties? = runCatching {
        service.fetchProperties()
    }.onFailure {
        LOGGER.warn("Could not fetch the user properties for the switched account", it)
    }.getOrNull()

    private fun keyPairManager(
        mc: Minecraft,
        user: User,
        userApiService: UserApiService,
        microsoft: Boolean,
    ): ProfileKeyPairManager = if (microsoft) {
        ProfileKeyPairManager.create(userApiService, user, mc.gameDirectory.toPath())
    } else {
        ProfileKeyPairManager.EMPTY_KEY_MANAGER
    }

    private fun fetchProfile(id: UUID): ProfileResult? = runCatching {
        Minecraft.getInstance().
            //? if >= 1.21.10 {
            services().sessionService()
            //?} else {
            /*minecraftSessionService
            *///?}
            .fetchProfile(id, true)
    }.onFailure {
        LOGGER.warn("Could not fetch the game profile for {}", id, it)
    }.getOrNull()
    //?} else {
    /*private fun fetchProfile(profile: GameProfile): GameProfile? = runCatching {
        Minecraft.getInstance().sessionService.fillProfileProperties(profile, true)
    }.onFailure {
        LOGGER.warn("Could not fetch the game profile for {}", profile.id, it)
    }.getOrNull()
    *///?}
}
