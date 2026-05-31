import java.net.URI
import groovy.json.JsonSlurper

plugins {
    alias(libs.plugins.android.application)
}

fun fetchManifestData(): Pair<String, String> {
    val url = "https://raw.githubusercontent.com/matiasvidal56/UrlCleanerEngine/main/cleaner-core/src/main/assets/rules.json"
    try {
        val connection = URI(url).toURL().openConnection()
        connection.connectTimeout = 8000
        connection.readTimeout = 8000
        val jsonText = connection.getInputStream().bufferedReader().use { it.readText() }
        val parser = JsonSlurper()
        val root = parser.parseText(jsonText) as Map<*, *>
        @Suppress("UNCHECKED_CAST")
        val platformRules = root["platform_rules"] as List<Map<*, *>>
        val queriesBuilder = StringBuilder()
        val hostsBuilder = StringBuilder()
        platformRules.forEach { rule ->
            val packages = rule["packages"] as? List<*>
            packages?.forEach { pkg ->
                if ((pkg is String) && pkg.isNotBlank()) {
                    queriesBuilder.append("<package android:name=\"$pkg\" />\n        ")
                }
            }
            val hosts = rule["hosts"] as? List<*>
            hosts?.forEach { host ->
                if ((host is String) && host.isNotBlank()) {
                    hostsBuilder.append("<data android:host=\"$host\" />\n        ")
                    if (!host.startsWith("www.")) {
                        hostsBuilder.append("<data android:host=\"www.$host\" />\n        ")
                    }
                }
            }
        }
        return Pair(queriesBuilder.toString().trimEnd(), hostsBuilder.toString().trimEnd())
    } catch (e: Exception) {
        throw IllegalStateException("BUILD CRITICAL ERROR: UrlCleanerEngine Rules Sync Failed! ${e.localizedMessage}")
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
        versionCode = 1
        versionName = "1.0"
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
        
        // Only write if the content has actually changed or the file is missing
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

// Execute immediately during Gradle Configuration phase (Sync)
syncManifestFromTemplate()

// Also register as a task for formal build requirements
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