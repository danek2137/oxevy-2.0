package com.oxevy.bundle.client.social

import com.oxevy.bundle.libs.ktor.client.request.HttpRequestBuilder
import com.oxevy.bundle.libs.ktor.client.request.header
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import net.minecraft.client.Minecraft
import java.nio.charset.StandardCharsets
import java.util.Base64
import org.apache.logging.log4j.LogManager
import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.network.http.GroupsApi

object ChatIdentity {
    private val LOGGER = LogManager.getLogger()

    private val _actAs = MutableStateFlow<String?>(null)
    val actAs = _actAs.asStateFlow()

    private val _delegations = MutableStateFlow<List<String>>(emptyList())
    val delegations = _delegations.asStateFlow()

    @Volatile private var tokenUuid: String? = null

    fun localId(): String = runCatching { Minecraft.getInstance().user.profileId.toString() }.getOrDefault("")

    /** The backend signs tokens with {uuid,name,iat,exp}; use its uuid so optimistic
     * messages and confirmed messages get the same sender id. */
    fun observeToken(token: String) {
        tokenUuid = runCatching {
            val payload = token.substringBefore('.')
            val padded = payload.replace('-', '+').replace('_', '/').let { it + "=".repeat((4 - it.length % 4) % 4) }
            val json = String(Base64.getDecoder().decode(padded), StandardCharsets.UTF_8)
            Regex(""""uuid"\s*:\s*"([^"]+)"""").find(json)?.groupValues?.get(1)
        }.getOrNull()
    }

    fun selfId(): String = _actAs.value ?: tokenUuid ?: localId()

    fun refreshDelegations() = OxevyBundleClient.SCOPE.launch {
        GroupsApi.delegations()
            .onSuccess { owners ->
                _delegations.value = owners
                PlayerNamesRepository.resolve(owners)
                if (_actAs.value !in owners) switchTo(null)
            }
            .onFailure { LOGGER.error("Failed to load chat delegations", it) }
    }

    fun switchTo(owner: String?) {
        if (_actAs.value == owner) return
        _actAs.value = owner
        GroupsRepository.reset()
        SpecialChatRepository.refreshTargets()
    }

    fun HttpRequestBuilder.applyActAs() {
        _actAs.value?.let {
            header("x-oxevybundle-act-as", it)
            header("x-polyplus-act-as", it) // backend still reads the legacy name
        }
    }
}
