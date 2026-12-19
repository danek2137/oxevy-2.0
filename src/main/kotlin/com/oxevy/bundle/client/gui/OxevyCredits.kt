package com.oxevy.bundle.client.gui

/**
 * Credits page content for the OneConfig UI, matching the Oxevy mod's authors.
 * Constructed reflectively because Person/RoleText are package-private OneConfig classes.
 */
object OxevyCredits {
    private var cached: List<Any>? = null

    @JvmStatic
    fun people(): List<Any> {
        cached?.let { return it }
        val out = mutableListOf<Any>()
        runCatching {
            val personCls = Class.forName("org.polyfrost.oneconfig.internal.ui.screens.Person")
            val roleCls = Class.forName("org.polyfrost.oneconfig.internal.ui.screens.RoleText")
            val personCtor = personCls.constructors.firstOrNull { it.parameterTypes.size == 3 }
                ?: error("Person constructor not found")
            val roleCtor = roleCls.constructors.firstOrNull { it.parameterTypes.size == 2 }
                ?: error("RoleText constructor not found")
            personCtor.isAccessible = true
            roleCtor.isAccessible = true

            fun person(name: String, roleFallback: String, uuid: String? = null): Any {
                val role = roleCtor.newInstance("oxevy.credits.role.${name.lowercase()}", roleFallback)
                return personCtor.newInstance(name, role, uuid)
            }

            // real UUIDs so the cards render the actual skins
            out += person("like_bakmc", "Owner & Developer", "2073b173a33c490b9feba595a631fade")
            out += person("kubix_2468", "Tester", "25fdf65a692f498784c08033cac1f395")
            // OneConfig's UI is used with permission; keep the credit even after rebranding.
            out += person("Polyfrost", "Special thanks for sharing the code :>")
        }.onFailure {
            org.apache.logging.log4j.LogManager.getLogger("Oxevy/Credits")
                .warn("Couldn't build Oxevy credits", it)
        }
        return out
    }
}
