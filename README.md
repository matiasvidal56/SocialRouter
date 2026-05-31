# SocialRouter

SocialRouter is an intelligent, headless deep-link interceptor for Android. It catches URLs from social media platforms, sanitizes them using the `UrlCleanerEngine` library, and routes them directly to their official native applications.

The app uses a dynamic, decoupled architecture that pulls routing rules directly from the cloud during compilation.

## Features

- **Headless UI**: Operates transparently with `Theme.NoDisplay`. No persistent interface.
- **Dynamic Routing**: Supported package visibility and intent-filters are synchronized in real-time.
- **Privacy Focused**: Strips tracking parameters before the final app receives the link.

---

## 🧭 Fallback Policy (Brave Browser)

If the target native app is not installed on the device, SocialRouter is currently hardcoded to fallback to **Brave Browser** (`com.brave.browser`). 

This choice was made because Brave is my personal browser of choice, and this project was initially tailored specifically to my daily workflow. 

> **Future Roadmap**: In future releases, I plan to introduce a configuration UI/browser picker to allow users to select their preferred fallback browser.

---

## 🌐 Contributing New Platforms & Filters

One of the main benefits of this architecture is that **you do not need to modify SocialRouter's source code to add new apps, links, or filters**. Everything is driven by a centralized database.

If you want to:
- Add support for a new social media platform.
- Register new domain variants (e.g., short URLs).
- Add new tracking parameters to be stripped.

Please contribute directly by submitting a Pull Request to the [UrlCleanerEngine Rules Database (rules.json)](https://github.com/matiasvidal56/UrlCleanerEngine/blob/main/cleaner-core/src/main/assets/rules.json). 

Once a new rule or host is added to that JSON, **SocialRouter will automatically update its compilation manifest and package queries** during the next Gradle Sync.

---

## ⚙️ Android System Configuration (Required)

For link interception to work properly on modern Android versions (Android 12+), you must manually configure the system's link associations:

1. **Unbind the Default Apps**:
   - Go to **Settings** -> **Apps** -> **All Apps**.
   - Select the target app you want to intercept (e.g., *Instagram*, *YouTube*, or *Spotify*).
   - Tap **Open by default** and disable **Open supported links** (or uncheck the verified domains).

2. **Bind to SocialRouter**:
   - Go back to **Settings** -> **Apps** -> **All Apps** -> **SocialRouter**.
   - Tap **Open by default** and enable **Open supported links**.
   - Tap **Add link** and check all the domains you wish to intercept (e.g., `instagram.com`, `youtu.be`, etc.).
   - Ensure *SocialRouter* is set as an allowed link handler.

---

## 🛠️ Build Process & Dynamic Rules (Manifest Template Pattern)

This project utilizes a **Manifest Template Pattern** to dynamically manage package visibility (`<queries>`) and intent filters based on the active rules of `UrlCleanerEngine`.

### How it works:
1. **The Source of Truth**: The main configuration file is `app/src/main/AndroidManifestTemplate.xml`. **Do not edit `AndroidManifest.xml` directly**, as it is automatically generated and overwritten.
2. **Automated Generation**: During Gradle Sync, the build script fetches the latest `rules.json` from the remote repository and injects the processed data into the `${dynamicQueries}` and `${dynamicHosts}` placeholders.
3. **IDE Integration**: The final merged file is written to `src/main/AndroidManifest.xml` locally. This ensures Android Studio recognizes the configuration natively and eliminates any "Generated files should not be edited" IDE warnings.

### Guide for Developers:
- If you need to add custom permissions, activities, or services, always add them to **`AndroidManifestTemplate.xml`**.
- The `AndroidManifest.xml` file is excluded from Git (`.gitignore`) to guarantee that every developer generates a fresh, updated copy upon compilation.

---

## Dependencies
- **UrlCleanerEngine**: v1.1.0 via JitPack.

## License
This project is licensed under the MIT License.