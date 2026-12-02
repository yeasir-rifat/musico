<p align="center">
  <img src="branding/remixia_logo.svg" alt="Remixia logo" width="112" height="112">
</p>

<h1 align="center">Remixia</h1>

<p align="center">
  Music and videos from YouTube, plus your own library. One open-source app for Android and iOS.
</p>

<p align="center">
  <a href="https://github.com/yeasir-rifat/musico/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/yeasir-rifat/MusicoV4"></a>
  <a href="LICENSE"><img alt="License: GPL-3.0" src="https://img.shields.io/badge/license-GPL--3.0-2c7a2c"></a>
  <img alt="Platforms: Android, Android TV, iOS" src="https://img.shields.io/badge/platforms-Android%20%C2%B7%20TV%20%C2%B7%20iOS-6a3fb5">
  <img alt="Built with Kotlin Multiplatform" src="https://img.shields.io/badge/built%20with-Kotlin%20Multiplatform-b35900">
</p>

<p align="center">
  <b><a href="https://github.com/yeasir-rifat/musico/releases/latest">Download</a></b> ·
  <b><a href="https://yeasir-rifat.github.io/musico">Website</a></b> ·
  <b><a href="CHANGELOG.md">Changelog</a></b> ·
  <b><a href="https://github.com/yeasir-rifat/musico/issues">Report a bug</a></b>
</p>

> [!CAUTION]
> **Only install Remixia from [yeasir-rifat.github.io/musico](https://yeasir-rifat.github.io/musico) or [GitHub Releases](https://github.com/yeasir-rifat/musico/releases).** Anyone can build a modified copy, and a fake app can steal your Google account when you sign in.
>
> The authors are not responsible for any misuse of the application.

## Features

Just another YouTube client, try it out yourself.
Missing something? [Open a new issue](https://github.com/yeasir-rifat/musico/issues/new).

## Download

Get the latest version from the **[Releases page](https://github.com/yeasir-rifat/musico/releases/latest)**.

| Platform                                  | Requires | File |
|-------------------------------------------|---|---|
| Android (phone, tablet, TV, Android Auto) | Android 7.0 | `.apk` |
| iOS, iPadOS                               | iOS 15 | build from source |

## Building

Both platforms need **JDK 17+** (CI uses 21), **Node.js** (CI uses 22) and **CMake 3.20+**, plus FFmpeg from
[ffmpeg-build](https://github.com/ymusic-io/ffmpeg-build) checked out next to this repository.

```sh
./gradlew :androidApp:installDebug   # Android, on a connected device
```

<details>
<summary><b>FFmpeg</b></summary>

FFmpeg comes from [ffmpeg-build](https://github.com/ymusic-io/ffmpeg-build), checked out next to this
repository (`../ffmpeg-build`) and built locally — nothing is downloaded. Check out the commit CI builds
against (`FFMPEG_BUILD_REF` in [`release.yml`](.github/workflows/release.yml)), then build the targets
you need (its README has the details). A missing build fails with the command that produces it.

```sh
git clone --recursive --shallow-submodules https://github.com/ymusic-io/ffmpeg-build ../ffmpeg-build
git -C ../ffmpeg-build checkout "$(sed -n 's/^ *FFMPEG_BUILD_REF: //p' .github/workflows/release.yml)"

cd ../ffmpeg-build
scripts/build-android.sh arm64-v8a  # Android, once per ABI: armeabi-v7a, arm64-v8a, x86, x86_64
scripts/build-ios.sh                # iOS
```

</details>

<details>
<summary><b>macOS and Android prerequisites</b></summary>

- **macOS** — Xcode (the iOS app and its natives). ffmpeg-build:
  `brew install nasm automake autoconf libtool pkg-config meson ninja`.
- **Android** — the Android SDK with NDK r28 (`28.2.13676358`). ffmpeg-build needs `ANDROID_NDK_ROOT`
  pointing at it, `nasm`, the autotools and `patchelf`.

</details>

<details>
<summary><b>iOS</b></summary>

The iOS app builds from `iosApp/iosApp.xcodeproj` in Xcode; its Kotlin framework comes from
`:iosAppKotlin` automatically.

</details>

## License

Remixia is open source under the [GNU General Public License v3.0](LICENSE), except the
foundation libraries below, which are Apache-2.0 so any project can reuse them:

| Directory | License |
|---|---|
| `kmpCommon/` | [Apache-2.0](kmpCommon/LICENSE) |
| `kmpHttp/` | [Apache-2.0](kmpHttp/LICENSE) |
| everything else | [GPL-3.0](LICENSE) |

Nothing under `kmpCommon/` or `kmpHttp/` may depend on a GPL module.

By contributing, you agree that your contribution is licensed under the same license as the
directory it modifies.
