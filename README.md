# OpenFlickbase

An Android movie library built on [Just (Video) Player](https://github.com/moneytoo/Player). Add a video from your device, find its artwork, and come back to it later without moving the file.

Playback uses the original Media3/ExoPlayer engine. The library and player use Material 3. Change the color palette, light or dark mode, and menu transitions from the Appearance panel.

## Features

- Add MP4, MKV and other supported videos through Android's document picker.
- Browse by poster or genre. Sort by title, release year or date added, and edit a film’s title or edition.
- OpenFlickbase cleans up release-style filenames and searches Cinemeta for a likely match. Posters, backdrops and logos are applied automatically when the match is clear. If the names are ambiguous, pick the right film from the search results. No API key or account needed.
- Resume from a film’s page, or start again. Add an external SRT file and adjust its size, position, color and outline from the subtitles panel.
- Hardware-decoded playback where supported, with the original audio tracks, subtitles, seek gestures, rotation, picture-in-picture and speed controls.

## Install

Get the test APK from [GitHub Releases](https://github.com/Star1xr/OpenFlickbase/releases), or download the build from [Actions](https://github.com/Star1xr/OpenFlickbase/actions). CI builds from 0.4 onward use the same signing certificate. If you installed 0.3.0 or earlier, Android may require one final reinstall. Back up library data before uninstalling. Future CI builds must pass a certificate check before upload.

Movie information comes from [Cinemeta](https://github.com/Stremio/stremio-addon-sdk/blob/master/docs/advanced.md), with artwork delivered by MetaHub and its image sources. The service receives only a cleaned search title or movie ID. Video files never leave your device, and their filenames are not modified. If internet access is unavailable, you can still add your own poster or use a still from the film.

## Build

Install the Android SDK and the NDK version specified in `gradle/libs.versions.toml`. Clone with submodules because the original decoder extensions compile against the bundled Media3 source.

```sh
git clone --recurse-submodules https://github.com/Star1xr/OpenFlickbase.git
cd OpenFlickbase
./gradlew :app:assembleLatestUniversalDebug -PabiFilter=arm64-v8a
```

The GitHub Actions workflow builds the ARM64 test APK on pushes to master and on manual runs. Device-specific decoding support and performance depend on the hardware.

## Credits and license

OpenFlickbase is a fork of Just (Video) Player by [moneytoo](https://github.com/moneytoo) and its contributors. Read the original [LICENSE](LICENSE). Media3, FFmpeg and the other bundled dependencies retain their own licenses. The color families and menu transitions are inspired by [ZalithLauncher2](https://github.com/ZalithLauncher/ZalithLauncher2). [Next Player](https://github.com/anilbeesetti/nextplayer) informed the player’s control layout.
