package com.mat.dev.socialrouter

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

class AppleMapsActivity : AppCompatActivity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val cache = AppleMapsCache()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val originalUrl = intent?.data?.toString()
        if (intent?.action != Intent.ACTION_VIEW || originalUrl.isNullOrBlank()) {
            finish()
            return
        }

        loadCache()

        // Long Apple Maps links contain the destination and need no network.
        AppleMapsParser.parse(originalUrl)?.let { target ->
            openTarget(target)
            finish()
            return
        }

        val token = AppleMapsParser.shortToken(originalUrl)
        if (token == null) {
            openFallback(originalUrl)
            finish()
            return
        }

        cache.get(token)?.let { entry ->
            saveCache()
            openTarget(
                AppleMapsTarget(
                    url = entry.targetUrl,
                    isDirections = entry.targetUrl.contains("/maps/dir/")
                )
            )
            finish()
            return
        }

        executor.execute {
            val resolvedUrl = AppleShortLinkResolver().resolve(originalUrl)
            val target = resolvedUrl?.let { AppleMapsParser.parse(it) }

            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                if (resolvedUrl != null && target != null) {
                    val now = System.currentTimeMillis()
                    cache.put(
                        AppleMapsCacheEntry(
                            token = token,
                            targetUrl = target.url,
                            resolvedUrl = resolvedUrl,
                            createdAtMillis = now,
                            lastUsedAtMillis = now
                        )
                    )
                    saveCache()
                    openTarget(target)
                } else {
                    openFallback(originalUrl)
                }
                finish()
            }
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun openTarget(target: AppleMapsTarget) {
        val intent = Intent(Intent.ACTION_VIEW, target.url.toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (isAppInstalled(GOOGLE_MAPS_PACKAGE)) {
            intent.setPackage(GOOGLE_MAPS_PACKAGE)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            // If Google Maps rejects the intent, let Android offer another maps app.
            val chooser = Intent.createChooser(
                Intent(Intent.ACTION_VIEW, target.url.toUri()),
                "Open in maps"
            )
            chooser.putExtra(
                Intent.EXTRA_EXCLUDE_COMPONENTS,
                arrayOf(ComponentName(packageName, AppleMapsActivity::class.java.name))
            )
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { startActivity(chooser) }
        }
    }

    private fun openFallback(originalUrl: String) {
        val intent = Intent(Intent.ACTION_VIEW, originalUrl.toUri())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            if (isAppInstalled(BRAVE_PACKAGE)) {
                intent.setPackage(BRAVE_PACKAGE)
                startActivity(intent)
            } else {
                val chooser = Intent.createChooser(intent, "Open Apple Maps link")
                chooser.putExtra(
                    Intent.EXTRA_EXCLUDE_COMPONENTS,
                    arrayOf(ComponentName(packageName, AppleMapsActivity::class.java.name))
                )
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                startActivity(chooser)
            }
        } catch (_: Exception) {
            // Nothing else can handle the link; finish without looping.
        }
    }

    private fun isAppInstalled(packageName: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    private fun loadCache() {
        val prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        if (prefs.getInt(KEY_CACHE_VERSION, 0) != CACHE_VERSION) return
        val raw = prefs.getString(KEY_CACHE_ENTRIES, null) ?: return
        val saved = mutableListOf<AppleMapsCacheEntry>()
        runCatching {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val item = array.getJSONObject(i)
                saved.add(
                    AppleMapsCacheEntry(
                        token = item.getString("token"),
                        targetUrl = item.getString("targetUrl"),
                        resolvedUrl = item.optString("resolvedUrl"),
                        createdAtMillis = item.getLong("createdAtMillis"),
                        lastUsedAtMillis = item.getLong("lastUsedAtMillis")
                    )
                )
            }
        }
        cache.load(saved)
    }

    private fun saveCache() {
        val array = JSONArray()
        cache.snapshot().forEach { entry ->
            array.put(
                JSONObject()
                    .put("token", entry.token)
                    .put("targetUrl", entry.targetUrl)
                    .put("resolvedUrl", entry.resolvedUrl)
                    .put("createdAtMillis", entry.createdAtMillis)
                    .put("lastUsedAtMillis", entry.lastUsedAtMillis)
            )
        }
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
            .edit()
            .putInt(KEY_CACHE_VERSION, CACHE_VERSION)
            .putString(KEY_CACHE_ENTRIES, array.toString())
            .apply()
    }

    private companion object {
        const val BRAVE_PACKAGE = "com.brave.browser"
        const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"
        const val PREFS_NAME = "apple_maps_cache"
        const val KEY_CACHE_VERSION = "cache_version"
        const val KEY_CACHE_ENTRIES = "cache_entries"
        const val CACHE_VERSION = 1
    }
}
