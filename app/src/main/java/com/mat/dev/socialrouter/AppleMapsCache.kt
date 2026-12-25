package com.mat.dev.socialrouter

data class AppleMapsCacheEntry(
    val token: String,
    val targetUrl: String,
    val resolvedUrl: String,
    val createdAtMillis: Long,
    var lastUsedAtMillis: Long
)

/**
 * Pure LRU logic for resolved Apple Maps short links.
 * Persistence is handled by AppleMapsActivity with SharedPreferences.
 */
class AppleMapsCache(
    private val maxEntries: Int = 50,
    private val ttlMillis: Long = 90L * 24L * 60L * 60L * 1000L
) {
    private val entries = LinkedHashMap<String, AppleMapsCacheEntry>(16, 0.75f, true)

    @Synchronized
    fun get(token: String, nowMillis: Long = System.currentTimeMillis()): AppleMapsCacheEntry? {
        pruneExpired(nowMillis)
        val entry = entries[token] ?: return null
        entry.lastUsedAtMillis = nowMillis
        return entry
    }

    @Synchronized
    fun put(entry: AppleMapsCacheEntry) {
        entries[entry.token] = entry
        pruneExpired(entry.lastUsedAtMillis)
        while (entries.size > maxEntries) {
            val eldest = entries.keys.firstOrNull() ?: break
            entries.remove(eldest)
        }
    }

    @Synchronized
    fun load(savedEntries: List<AppleMapsCacheEntry>, nowMillis: Long = System.currentTimeMillis()) {
        entries.clear()
        savedEntries.sortedBy { it.lastUsedAtMillis }.forEach { entries[it.token] = it }
        pruneExpired(nowMillis)
        while (entries.size > maxEntries) {
            val eldest = entries.keys.firstOrNull() ?: break
            entries.remove(eldest)
        }
    }

    @Synchronized
    fun snapshot(): List<AppleMapsCacheEntry> = entries.values.toList()

    @Synchronized
    fun size(): Int = entries.size

    private fun pruneExpired(nowMillis: Long) {
        val expired = entries.values
            .filter { nowMillis - it.createdAtMillis > ttlMillis }
            .map { it.token }
        expired.forEach { entries.remove(it) }
    }
}
