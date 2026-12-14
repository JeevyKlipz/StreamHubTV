# StreamHubTV — Implementation Plan

- **Stage 1:** Gradle project scaffold (`settings.gradle.kts`, `build.gradle.kts`, `app/build.gradle.kts`), `AndroidManifest.xml` (Leanback + Launcher), TV banner & app icon vector drawables, and `AGENTS.md`.
- **Stage 2:** Domain models (`MediaItem`, `EpisodeItem`, `WatchProgress`), `AppSettingsStore` (mirror URLs + watch history + My List), `AdBlocker` (62 blocked domains), `StreamSourceEngine` (CineJoy & AniKoto Jsoup scraper + resilient fallback), and `StreamSniffer` (hidden WebView `.m3u8`/`.mp4` extractor).
- **Stage 3:** Netflix-style Compose for TV UI (`StreamHubTvTheme`, collapsible `TvNavigationRail`, `HeroBillboard`, `PosterCarouselRow`, `HomeScreen`, `SearchScreen`, `DetailsScreen`, `SettingsScreen`).
- **Stage 4:** `NativeTvPlayerScreen` (Media3 ExoPlayer with D-pad HUD & progress saving) and `TvWebViewFallbackScreen` (ad-blocked WebView with D-pad controls).
- **Stage 5:** GitHub Actions `.apk` workflow (`.github/workflows/build-apk.yml`), static audit, XML/Gradle validation, and Git initialization.
