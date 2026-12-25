# SocialRouter

SocialRouter is an intelligent, headless deep-link interceptor for Android. It catches URLs from social media platforms, sanitizes them using the `UrlCleanerEngine` library, and routes them directly to their official native applications.

It also transforms Apple Maps links into Google Maps / `geo:` intents, including opaque `maps.apple/p/...` short links.

## Features

- **Headless UI**: Operates transparently with no persistent interface.
- **Dynamic Routing**: Supported package visibility and intent filters are generated from the pinned UrlCleanerEngine rules revision.
- **Privacy Focused**: Strips tracking parameters before the final app receives the link.
- **Apple Maps Redirect**: Long Apple Maps links are converted locally. Short links are resolved with one redirect request and then cached locally.
- **Local Cache**: The last 50 resolved Apple Maps short links are cached on-device with LRU eviction and 90-day expiry. Backup is disabled so cached places are not backed up.

---

## Apple Maps behaviour

1. `maps.apple.com` place/search/directions links are parsed locally and opened in Google Maps or another `geo:` handler.
2. `maps.apple/p/<token>` short links do not contain the destination, so SocialRouter sends one `GET` request, reads Apple’s redirect `Location`, converts it, caches it and opens Google Maps.
3. Opening the same short link again uses the local cache and does not contact Apple.
4. If resolution fails, SocialRouter falls back to Brave Browser or a chooser excluding itself.

Android requires manual link approval because SocialRouter cannot verify ownership of Apple’s domains:

1. Go to **Settings -> Apps -> SocialRouter -> Open by default**.
2. Enable **Open supported links**.
3. Add/allow `maps.apple` and `maps.apple.com` if Android asks.

---

## Fallback Policy (Brave Browser)

If the target native app is not installed on the device, SocialRouter falls back to **Brave Browser** (`com.brave.browser`) when available. Otherwise it shows a chooser excluding SocialRouter itself to avoid loops.

---

## Contributing New Platforms & Filters

SocialRouter routing rules come from UrlCleanerEngine. To add a platform, host or tracking parameter, contribute to the [UrlCleanerEngine rules database](https://github.com/matiasvidal56/UrlCleanerEngine/blob/main/cleaner-core/src/main/assets/rules.json).

The manifest generator is pinned to the same UrlCleanerEngine revision as the runtime dependency. Update both together:

- `gradle/libs.versions.toml`
- `urlCleanerRulesRevision` in `app/build.gradle.kts`

Do not point the generator at `main` while the app depends on an older release.

---

## Android System Configuration (Required)

For link interception to work properly on modern Android versions (Android 12+), configure link associations:

1. **Unbind the Default Apps**:
   - Go to **Settings -> Apps -> All Apps**.
   - Select the target app you want to intercept, such as Instagram, YouTube or Spotify.
   - Tap **Open by default** and disable **Open supported links** or uncheck verified domains.

2. **Bind to SocialRouter**:
   - Go to **Settings -> Apps -> All Apps -> SocialRouter**.
   - Tap **Open by default** and enable **Open supported links**.
   - Tap **Add link** and check the domains you wish to intercept.

---

## Build Process & Dynamic Rules (Manifest Template Pattern)

`app/src/main/AndroidManifestTemplate.xml` is the source of truth. Do not edit the generated `AndroidManifest.xml` directly.

During Gradle sync, the build script fetches `rules.json` from the pinned UrlCleanerEngine revision and injects package queries and hosts into the template.

---

## Manual test checklist

- Apple Maps short link first open.
- Same Apple Maps short link second open from cache.
- Long Apple Maps place link.
- Apple Maps search link.
- Apple Maps directions link.
- Airplane mode / no network fallback.
- Instagram, Threads, Facebook and Messenger links.
- No routing loop.
- No debug toasts in a release build.

## Dependencies

- **UrlCleanerEngine**: temporary PR #1 commit `b096978c7998a33a2f3dca08df17634b28c220b1` via JitPack for pre-release testing. Change to `v1.2.0` after the engine release is tagged.

## License

This project is licensed under the MIT License.
