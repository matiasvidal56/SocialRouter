package com.mat.dev.socialrouter

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import com.mat.dev.urlcleaner.core.UrlCleaner
import com.mat.dev.urlcleaner.core.CleanResult

class MainActivity : AppCompatActivity() {

    private val isDebugMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        UrlCleaner.init(this)

        if ((intent?.action == Intent.ACTION_VIEW) && (intent?.data != null)) {
            showToast("Intercepted by SocialRouter")

            // The engine now returns a CleanResult object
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
     */
    private fun routeToNativeApp(result: CleanResult) {
        val uri = result.url.toUri()
        val routeIntent = Intent(Intent.ACTION_VIEW, uri)

        // Use the package provided by the engine
        val nativeAppPackage = result.preferredPackages.firstOrNull()

        if ((nativeAppPackage != null) && isAppInstalled(nativeAppPackage)) {
            showToast("Routing to official app...")
            routeIntent.setPackage(nativeAppPackage)
        } else {
            showToast("App not found, checking for Brave Browser...")
            if (isAppInstalled("com.brave.browser")) {
                routeIntent.setPackage("com.brave.browser")
            }
        }

        routeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        try {
            startActivity(routeIntent)
        } catch (_: Exception) {
            showToast("Error during intent routing")
        } finally {
            finish()
        }
    }
}