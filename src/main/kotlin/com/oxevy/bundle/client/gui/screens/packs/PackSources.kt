package com.oxevy.bundle.client.gui.screens.packs

import java.nio.file.Path
//? if > 1.8.9 {
import net.minecraft.server.packs.FilePackResources
import net.minecraft.server.packs.PathPackResources
import net.minecraft.server.packs.repository.Pack
import com.oxevy.bundle.mixin.client.access.PackFileSupplierAccessor
import com.oxevy.bundle.mixin.client.access.PackPathSupplierAccessor
import com.oxevy.bundle.mixin.client.access.PackResourcesAccessor

internal object PackSources {
    fun pathOf(pack: Pack): Path? = runCatching {
        when (val supplier = (pack as Any as PackResourcesAccessor).`oxevybundle$resources`()) {
            is PathPackResources.PathResourcesSupplier -> (supplier as Any as PackPathSupplierAccessor).`oxevybundle$content`()
            is FilePackResources.FileResourcesSupplier -> (supplier as Any as PackFileSupplierAccessor).`oxevybundle$content`()?.toPath()
            else -> null
        }
    }.getOrNull()
}
//?}
