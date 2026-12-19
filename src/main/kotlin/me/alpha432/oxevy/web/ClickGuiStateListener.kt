package me.alpha432.oxevy.web


import me.alpha432.oxevy.event.impl.ClientEvent
import me.alpha432.oxevy.event.system.Subscribe
import me.alpha432.oxevy.util.traits.Util
import java.util.concurrent.atomic.AtomicLong

/**
 * Counts module toggles and setting changes so the WebGui /api/state poll can
 * short-circuit with 304 Not Modified when nothing changed.
 */
object ClickGuiStateListener {
    private val revisionCounter = AtomicLong(0)
    private var registered = false

    @JvmStatic
    fun revision(): Long = revisionCounter.get()

    @JvmStatic
    @Synchronized
    fun ensureRegistered() {
        if (registered) return
        Util.EVENT_BUS.register(this)
        registered = true
    }

    @Subscribe
    private fun onClientEvent(event: ClientEvent) {
        revisionCounter.incrementAndGet()
    }
}
