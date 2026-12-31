# OpenFlickbase

An Android movie library built on [Just (Video) Player](https://github.com/moneytoo/Player). Add a video from your device, find its artwork, and come back to it later without moving the file.

Playback uses the original Media3/ExoPlayer engine. The library and player controls are the parts we're changing.

## Features

- Add MP4, MKV and other supported videos through Android's document picker.
- Browse films by their posters; edit titles and cut/edition labels.
- Match a title with TMDB to retrieve its poster, backdrop, logo and synopsis. A TMDB key or read-access token is required; local posters work without one.
- Resume a film where you left off, or start again. Add an external SRT file from the film's page.
- Hardware-decoded playback where supported, with the original audio tracks, subtitles, seek gestures, rotation, picture-in-picture and speed controls.

## Install

Get the test APK from [GitHub Releases](https://github.com/Star1xr/OpenFlickbase/releases), or download the build from [Actions](https://github.com/Star1xr/OpenFlickbase/actions). The first builds use a temporary debug signing key; Android may require reinstalling between builds signed with different keys. Back up any library data before uninstalling.

Artwork is optional. Set your TMDB key in Settings → TMDB artwork access. The key stays on your device; only the search title is sent to TMDB. No video is uploaded. Without a key you can use local artwork or a still from the video.

This product uses the TMDB API but is not endorsed or certified by TMDB.

## Build

Install the Android SDK and the NDK version specified in `gradle/libs.versions.toml`. Clone with submodules because the original decoder extensions compile against the bundled Media3 source.

```sh
git clone --recurse-submodules https://github.com/Star1xr/OpenFlickbase.git
cd OpenFlickbase
./gradlew :app:assembleLatestUniversalDebug -PabiFilter=arm64-v8a
```

The GitHub Actions workflow builds the ARM64 test APK on pushes to master and on manual runs. Device-specific decoding support and performance depend on the hardware.

## Credits and license

OpenFlickbase is a fork of Just (Video) Player by [moneytoo](https://github.com/moneytoo) and its contributors. Read the original [LICENSE](LICENSE). Media3, FFmpeg and the other bundled dependencies retain their own licenses.
