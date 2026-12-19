package com.oxevy.bundle.client.utils

import com.oxevy.bundle.client.OxevyBundleClient
import java.io.File
import java.util.concurrent.ConcurrentHashMap

class HashManager(private val file: File) {
    // loaded on first use, which always happens off the main thread
    private val hashes: ConcurrentHashMap<String, String> by lazy {
        ConcurrentHashMap<String, String>().apply {
            runCatching {
                val json = file.takeIf { it.exists() }?.readText().orEmpty()
                if (json.isNotBlank()) {
                    putAll(OxevyBundleClient.JSON.decodeFromString<HashMap<String, String>>(json))
                }
            }
        }
    }

    @Volatile
    private var dirty = false

    fun isCurrent(key: String, hash: String): Boolean = hashes[key] == hash

    fun updateHash(key: String, hash: String): Boolean {
        if (hashes.put(key, hash) == hash) {
            return false
        }

        dirty = true
        return true
    }

    @Synchronized
    fun save() {
        if (!dirty) {
            return
        }

        // cleared before the snapshot so a hash updated mid-write marks the file dirty again
        dirty = false
        runCatching {
            file.parentFile?.mkdirs()
            file.writeText(OxevyBundleClient.JSON.encodeToString(HashMap(hashes)))
        }.onFailure { dirty = true }
    }
}
