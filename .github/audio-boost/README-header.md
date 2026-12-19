<!-- AUDIO-BOOST-README:START -->
> [!IMPORTANT]
> **What is this repository?** This is a personal fork of [Jellyfin for Android TV](https://github.com/jellyfin/jellyfin-androidtv) with **Audio Boost**: a **0 to +20 dB** volume amplification control during movie and series playback that persists across episodes and app restarts.
>
> **How to use:** while a video is playing, open the player controls and select the speaker-with-plus icon; the slider is also available in **Settings → Playback → Advanced**. At **0 dB** the original behavior is kept; above that, audio is decoded locally to PCM and amplified (Dolby/Atmos passthrough is suspended while boost is active).
>
> **Updates:** for every upstream release, a GitHub Actions workflow ([`.github/workflows/volume-boost-release.yml`](.github/workflows/volume-boost-release.yml)) reapplies this fork's changes on top of the new version and publishes a signed APK under [Releases](https://github.com/otomay/jellyfin-androidtv-audioboost/releases). To install/update automatically, use [Obtainium](https://github.com/ImranR98/Obtainium) with the URL `https://github.com/otomay/jellyfin-androidtv-audioboost`.
>
> **Signing:** the APK is signed with a key unique to this fork, different from the official app. If you already have the official Jellyfin app installed, uninstall it before installing this fork for the first time.
>
> **Disclaimer:** this fork is not affiliated with or endorsed by the Jellyfin project.

![Jellyfin Android TV player with the Audio Boost popup open](docs/audio-boost/player-popup.jpg)

---
<!-- AUDIO-BOOST-README:END -->
