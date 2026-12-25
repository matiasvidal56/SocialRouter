import java.net.URI
import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.android.application)
}

// Keep manifest generation pinned to the same UrlCleanerEngine revision as the
// runtime dependency in gradle/libs.versions.toml. Do not use main here: the
// manifest and runtime rules must never drift apart.
// Temporary pre-release test revision: UrlCleanerEngine PR #1 commit.
// Change to v1.2.0 together with libs.versions.toml after the release is tagged.
val urlCleanerRulesRevision = "b096978c7998a33a2f3dca08df17634b28c220b1"

fun fetchManifestData(): Pair<String, String> {
    val url = "https://raw.githubusercontent.com/matiasvidal56/UrlCleanerEngine/" +
        "$urlCleanerRulesRevision/cleaner-core/src/main/assets/rules.json"
    try {
        val connection = URI(url).toURL().openConnection()
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        val jsonText = connection.getInputStream().bufferedReader().use { it.readText() }
        val parser = JsonSlurper()
        val root = parser.parseText(jsonText) as Map<*, *>
        @Suppress("UNCHECKED_CAST")
        val platformRules = root["platform_rules"] as List<Map<*, *>>

        val packages = linkedSetOf<String>()
        val hosts = linkedSetOf<String>()
        val noWwwHosts = setOf("m.me", "t.co", "youtu.be", "instagr.am", "fb.com")

        platformRules.forEach { rule ->
            (rule["packages"] as? List<*>)?.forEach { pkg ->
                if ((pkg is String) && pkg.isNotBlank()) packages.add(pkg)
            }
            (rule["hosts"] as? List<*>)?.forEach { host ->
                if ((host is String) && host.isNotBlank()) {
                    val normalizedHost = host.lowercase()
                    hosts.add(normalizedHost)
                    // Only add www for base domains, never for existing subdomains
                    // such as m.facebook.com or open.spotify.com.
                    if (
                        normalizedHost.count { it == '.' } == 1 &&
                        normalizedHost !in noWwwHosts
                    ) {
                        hosts.add("www.$normalizedHost")
                    }
                }
            }
        }

        val queries = packages.joinToString("\n        ") {
            "<package android:name=\"$it\" />"
        }
        val hostData = hosts.joinToString("\n        ") {
            "<data android:host=\"$it\" />"
        }
        return Pair(queries, hostData)
    } catch (e: Exception) {
        throw IllegalStateException(
            "BUILD CRITICAL ERROR: UrlCleanerEngine Rules Sync Failed! ${e.localizedMessage}"
        )
    }
}

val (dynamicQueries, dynamicHosts) = fetchManifestData()

android {
    namespace = "com.mat.dev.socialrouter"
    compileSdk {
        version = release(36) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.mat.dev.socialrouter"
        minSdk = 24
        targetSdk = 36
        versionCode = 2
        versionName = "1.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

// --- Template Pattern Logic (Immediate Execution) ---
fun syncManifestFromTemplate() {
    val templateFile = file("src/main/AndroidManifestTemplate.xml")
    val outputFile = file("src/main/AndroidManifest.xml")

    if (templateFile.exists()) {
        println("Syncing AndroidManifest.xml from template...")
        var content = templateFile.readText()
        content = content.replace("${'$'}dynamicQueries", dynamicQueries)
        content = content.replace("${'$'}dynamicHosts", dynamicHosts)

        if (!outputFile.exists() || (outputFile.readText() != content)) {
            outputFile.writeText(content)
            println("AndroidManifest.xml regenerated successfully.")
        } else {
            println("AndroidManifest.xml is already up-to-date.")
        }
    } else {
        println("WARNING: AndroidManifestTemplate.xml not found!")
    }
}

syncManifestFromTemplate()

tasks.register("generateManifestFromTemplate") {
    doLast { syncManifestFromTemplate() }
}
// ----------------------------------------------------

dependencies {
    implementation(libs.url.cleaner.engine)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.material)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
}
