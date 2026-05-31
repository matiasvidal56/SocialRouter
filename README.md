# SocialRouter

SocialRouter is an intelligent deep-link interceptor for Android. It catches URLs from social media platforms, sanitizes them using the `UrlCleanerEngine`, and routes them directly to their official native applications.

## How it works

1. **Intercept**: The app registers for common social media hosts via Intent Filters.
2. **Sanitize**: Uses `UrlCleanerEngine` to remove tracking metadata (UTMs, click IDs, etc.).
3. **Route**: Identifies the correct package name for the platform and opens the official app.
4. **Fallback Policy**: If the official app is not installed, the app is currently hardcoded to fallback to **Brave Browser** (`com.brave.browser`). 

> **Note**: This is a project tailored to my personal workflow. In future versions, I plan to add a configuration screen to allow users to choose their preferred fallback browser.

## Features

- **Headless UI**: Operates transparently using `Theme.NoDisplay`.
- **Dynamic Routing**: Powered by a decoupled JSON ruleset from the core engine.
- **Privacy Focused**: Strips tracking parameters before the final app receives the link.

## Installation & Setup

SocialRouter depends on:
- **UrlCleanerEngine**: v1.1.0 (via JitPack)

### Currently Supported Platforms
- Instagram
- Spotify
- YouTube
- TikTok
- Twitter / X

## License
This project is licensed under the MIT License.