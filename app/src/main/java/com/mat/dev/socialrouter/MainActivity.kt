package com.mat.dev.socialrouter

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import com.mat.dev.urlcleaner.core.CleanResult
import com.mat.dev.urlcleaner.core.UrlCleaner

class MainActivity : AppCompatActivity() {

    private val isDebugMode: Boolean
        get() = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        UrlCleaner.init(this)

        if ((intent?.action == Intent.ACTION_VIEW) && (intent?.data != null)) {
            showToast("Intercepted by SocialRouter")
            val result = UrlCleaner.clean(intent.data.toString())
            routeToNativeApp(result)
        } else {
            finish()
        }
    }

    private fun showToast(message: String) {
        if (isDebugMode) {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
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

    /**
     * Routes the sanitized URL using the data provided by the engine.
     * Explicit packages and a self-excluding chooser prevent routing loops.
     */
    private fun routeToNativeApp(result: CleanResult) {
        val uri = result.url.toUri()
        val routeIntent = Intent(Intent.ACTION_VIEW, uri)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        val nativeAppPackage = result.preferredPackages.firstOrNull { isAppInstalled(it) }

        try {
            when {
                nativeAppPackage != null -> {
                    showToast("Routing to official app...")
                    routeIntent.setPackage(nativeAppPackage)
                    startActivity(routeIntent)
                }
                isAppInstalled(BRAVE_PACKAGE) -> {
                    showToast("App not found, routing to Brave Browser...")
                    routeIntent.setPackage(BRAVE_PACKAGE)
                    startActivity(routeIntent)
                }
                else -> {
                    val chooser = Intent.createChooser(routeIntent, "Open link")
                    chooser.putExtra(
                        Intent.EXTRA_EXCLUDE_COMPONENTS,
                        arrayOf(ComponentName(packageName, MainActivity::class.java.name))
                    )
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    startActivity(chooser)
                }
            }
        } catch (_: Exception) {
            showToast("Error during intent routing")
        } finally {
            finish()
        }
    }

    private companion object {
        const val BRAVE_PACKAGE = "com.brave.browser"
    }
}
