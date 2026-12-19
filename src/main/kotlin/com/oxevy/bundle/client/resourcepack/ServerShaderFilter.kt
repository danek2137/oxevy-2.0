package com.oxevy.bundle.client.resourcepack

//? if >= 1.21.11 {
import net.minecraft.resources.Identifier
import net.minecraft.server.packs.PackResources
import net.minecraft.server.packs.PackType
import net.minecraft.server.packs.resources.IoSupplier
import java.io.InputStream

/**
 * Hides shader overrides from server-forced resource packs. A shader cannot send
 * anything back to the server, but it can read the vertex colours of every text
 * background the client draws (mod names, resolved keybinds, ...) and re-render
 * them as hidden markers that a screenshot check can read back. Server packs keep
 * their models, sounds and textures; only their shaders are dropped, so the pack
 * still loads and the server still gets its usual "successfully loaded" status.
 */
class ServerShaderFilter(private val wrapped: PackResources) : PackResources by wrapped {
    override fun getResource(type: PackType, location: Identifier): IoSupplier<InputStream>? =
        if (isShader(location)) null else wrapped.getResource(type, location)

    override fun listResources(type: PackType, namespace: String, path: String, output: PackResources.ResourceOutput) {
        wrapped.listResources(type, namespace, path) { location, supplier ->
            if (!isShader(location)) output.accept(location, supplier)
        }
    }

    private fun isShader(location: Identifier) = location.path.startsWith("shaders/")
}
//?}
