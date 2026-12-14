# StreamHubTV — Engineering & Governance Rules

1. **Stack:** Kotlin 2.0+, Jetpack Compose for TV (`androidx.tv:tv-material`), AndroidX Media3 (ExoPlayer + HLS), OkHttp, Jsoup, Coil. Min SDK 24 (Android 7.0+ TV), Target/Compile SDK 35.
2. **D-Pad First Netflix UI:** Every interactive element must be reachable and clearly highlighted via Android TV D-pad (Up/Down/Left/Right/Center/Back). Use a collapsible left navigation rail, full-bleed Hero Billboard, horizontal poster carousels with focus scaling/borders, and Continue Watching progress bars.
3. **Configurable Mirror URLs:** Persist default target URLs in `SharedPreferences` so users can update mirrors in-app:
   - Movies (CineJoy): `https://cinejoy.pk/`
   - Anime (AniKoto): `https://anikototv.bz/home`
4. **Ad, Pop-up & Scheme Blocking:** Block major ad/tracker/pop-under domains in `WebViewClient.shouldInterceptRequest`, disable `setSupportMultipleWindows`, return `false` on `onCreateWindow`, and block non-`http`/`https` schemes in `shouldOverrideUrlLoading`.
5. **Hybrid Playback:** Prefer native Media3/ExoPlayer for extracted `.m3u8`/`.mp4` streams (with automatic watch-progress persistence and D-pad seek/pause controls), with one-click fallback to the hardened ad-blocked TV WebView.
6. **Build Target:** Signed sideloadable `StreamHubTV.apk` built automatically via GitHub Actions on `ubuntu-latest`.
