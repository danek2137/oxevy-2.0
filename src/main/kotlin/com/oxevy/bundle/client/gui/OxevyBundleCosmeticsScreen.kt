package com.oxevy.bundle.client.gui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.oxevy.bundle.client.OxevyBundleClient
import com.oxevy.bundle.client.cosmetics.BillingService
import com.oxevy.bundle.client.cosmetics.CosmeticCatalog
import com.oxevy.bundle.client.cosmetics.CosmeticLoadProgress
import com.oxevy.bundle.client.cosmetics.CosmeticStore
import com.oxevy.bundle.client.cosmetics.MojangCapeService
import com.oxevy.bundle.client.gui.wardrobe.CartEntry
import com.oxevy.bundle.client.gui.wardrobe.CosmeticsLoadingScreen
import com.oxevy.bundle.client.gui.lobbyshell.rememberOnlineConsent
import com.oxevy.bundle.client.gui.wardrobe.MinecraftCapesOnlyScreen
import com.oxevy.bundle.client.gui.wardrobe.WardrobeShell
import com.oxevy.bundle.client.gui.wardrobe.cartName
import com.oxevy.bundle.client.gui.wardrobe.checkoutFailureMessage
import com.oxevy.bundle.client.gui.wardrobe.checkoutSuccessMessage
import com.oxevy.bundle.client.gui.wardrobe.cosmeticCartKey
import com.oxevy.bundle.client.gui.wardrobe.equip
import com.oxevy.bundle.client.gui.wardrobe.rememberCosmeticItems
import com.oxevy.bundle.client.gui.wardrobe.selectAuraColor
import com.oxevy.bundle.client.gui.wardrobe.selectedVariantId
import com.oxevy.bundle.client.gui.wardrobe.toCartEntry
import com.oxevy.bundle.client.gui.wardrobe.unequip
import com.oxevy.bundle.client.utils.ClientPlatform

@Composable
internal fun OxevyBundleCosmeticsScreen() {
    var consent by rememberOnlineConsent()
    if (!consent) {
        MinecraftCapesOnlyScreen { consent = true }
        return
    }
    var loadState by remember { mutableStateOf(CosmeticLoadProgress.snapshot()) }
    LaunchedEffect(Unit) {
        OxevyBundleClient.refreshCosmeticsIfNeeded()
        while (true) {
            loadState = CosmeticLoadProgress.snapshot()
            if (loadState.ready) break
            delay(100L)
        }
    }
    if (!loadState.ready) {
        CosmeticsLoadingScreen(
            state = loadState,
            onRetry = {
                OxevyBundleClient.refreshCosmetics()
                loadState = CosmeticLoadProgress.snapshot()
            },
        )
        return
    }
    var refreshKey by remember { mutableIntStateOf(0) }
    var manualRefreshKey by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf<String?>(null) }
    val cart = remember { mutableStateListOf<CartEntry>() }
    val allItems = rememberCosmeticItems(refreshKey)
    val ownedIds = remember(refreshKey) { CosmeticCatalog.ownedIds() }
    val variantPicks = remember { mutableStateMapOf<Int, Int>() }
    var auraColor by remember { mutableStateOf(CosmeticCatalog.getParticleColor(ClientPlatform.localPlayerUuid())) }
    LaunchedEffect(refreshKey) {
        auraColor = CosmeticCatalog.getParticleColor(ClientPlatform.localPlayerUuid())
    }

    LaunchedEffect(Unit) {
        OxevyBundleClient.refreshCosmeticsIfNeeded()
        while (true) {
            delay(1_500L)
            refreshKey++
        }
    }

    var checkoutPending by remember { mutableStateOf(false) }

    fun checkout(productIds: List<String>, claimed: Boolean = false) {
        if (checkoutPending && !claimed) return
        if (productIds.isEmpty()) {
            checkoutPending = false
            status = "Nothing purchasable in your cart yet."
            return
        }
        checkoutPending = true
        status = "Opening checkout..."
        OxevyBundleClient.SCOPE.launch {
            val result = BillingService.checkoutAndOpen(productIds)
            ClientPlatform.runOnMain {
                checkoutPending = false
                status = result.fold(
                    onSuccess = ::checkoutSuccessMessage,
                    onFailure = ::checkoutFailureMessage,
                )
                if (result.getOrNull() == BillingService.CheckoutOutcome.Completed) cart.removeAll { it.storeProductId in productIds }
            }
        }
    }

    WardrobeShell(
        items = allItems,
        ownedIds = ownedIds,
        cart = cart,
        status = status,
        variantPicks = variantPicks,
        auraColor = auraColor,
        historyReloadKey = manualRefreshKey,
        onStatus = { status = it },
        onRefresh = {
            OxevyBundleClient.refreshCosmetics()
            OxevyBundleClient.SCOPE.launch { MojangCapeService.refresh() }
            refreshKey++
            manualRefreshKey++
            status = "Refreshing cosmetic data..."
        },
        onPreviewAuraColor = { color ->
            auraColor = color
            CosmeticCatalog.setParticleColor(ClientPlatform.localPlayerUuid(), color)
        },
        onSelectAuraColor = { color ->
            auraColor = color
            selectAuraColor(color) { status = it }
        },
        onSelectVariant = { groupId, variantId ->
            variantPicks[groupId] = variantId
            val item = allItems.firstOrNull { it.groupId == groupId && it.variants.any { variant -> variant.id == variantId } }
            if (item != null && item.equipped && item.equippedVariantId != variantId) {
                status = "Equipping ${item.name}..."
                equip(item, variantId) {
                    refreshKey++
                    status = it
                }
            }
        },
        onEquip = { item ->
            val variantId = selectedVariantId(item, variantPicks)
            if (item.equipped && variantId == item.equippedVariantId) {
                status = "Unequipping ${item.name}..."
                unequip(item, variantId) {
                    refreshKey++
                    status = it
                }
            } else if (variantId == null) {
                status = "${item.name} has no variant to equip."
            } else {
                status = "Equipping ${item.name}..."
                equip(item, variantId) {
                    refreshKey++
                    status = it
                }
            }
        },
        onAddToCart = { info, variant ->
            val key = cosmeticCartKey(variant.id)
            val label = info.cartName(variant)
            if (variant.id in ownedIds) {
                status = "You already own $label."
            } else if (cart.any { it.key == key }) {
                status = "$label is already in your cart."
            } else {
                status = "Adding $label to cart..."
                OxevyBundleClient.SCOPE.launch {
                    val view = CosmeticStore.view(variant.id).getOrNull()
                    ClientPlatform.runOnMain {
                        val priceId = view?.storeProductId
                        if (priceId.isNullOrBlank()) {
                            status = "$label isn't purchasable yet."
                        } else if (cart.none { it.key == key }) {
                            cart += info.toCartEntry(variant, priceId)
                            status = "$label added to cart."
                        }
                    }
                }
            }
        },
        onBuyNow = { info, variant ->
            val label = info.cartName(variant)
            if (variant.id in ownedIds) {
                status = "You already own $label."
            } else if (!checkoutPending) {
                checkoutPending = true
                status = "Opening checkout..."
                OxevyBundleClient.SCOPE.launch {
                    val priceId = CosmeticStore.view(variant.id).getOrNull()?.storeProductId
                    if (priceId.isNullOrBlank()) {
                        ClientPlatform.runOnMain {
                            checkoutPending = false
                            status = "$label isn't purchasable yet."
                        }
                    } else {
                        ClientPlatform.runOnMain { checkout(listOf(priceId), claimed = true) }
                    }
                }
            }
        },
        onBuyBundle = { bundle ->
            val priceId = bundle.storeProductId
            if (priceId.isNullOrBlank()) status = "${bundle.name} isn't purchasable yet." else checkout(listOf(priceId))
        },
        onRemoveFromCart = { key -> cart.removeAll { it.key == key } },
        onCheckout = { checkout(cart.mapNotNull { it.storeProductId }) },
    )
}
