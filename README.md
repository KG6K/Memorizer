# 🎵 Memorizer — Local Audio & Memorization Loop Player

[![Build & Release Signed Debug APK](https://github.com/KG6K/Memorizer/actions/workflows/android-debug-release.yml/badge.svg)](https://github.com/KG6K/Memorizer/actions/workflows/android-debug-release.yml)
[![Latest Release](https://img.shields.io/github/v/release/KG6K/Memorizer?include_prereleases&label=Latest%20Release)](https://github.com/KG6K/Memorizer/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-API%2023%2B-green.svg)](https://developer.android.com)

**Memorizer** is a modern, high-performance offline Android audio player built specifically for **rote memorization, rehearsal, language learning, and precision listening**. Whether you are memorizing religious scriptures (Qur'an, Bible verses, hymns), poetry, dramatic monologues, vocabulary audiobooks, or musical sections, Memorizer gives you granular control over repetitions, intervals, and playback queues.

Built with **Jetpack Compose** and **Material Design 3**, Memorizer offers an intuitive, responsive interface tailored for effortless focus.

---

## ✨ Key Features

### 🔁 Advanced Memorization Looper
- **Repetition Multipliers**: Repeat any track or section 1x, 2x, 3x, 5x, 10x, or infinitely.
- **Inter-Loop Delay (Pause Countdown)**: Insert a customizable silent pause (e.g., 3s, 5s, 10s) between each repetition to recite or recall before hearing it again.
- **Echo Mode (Match Duration)**: Automatically matches the silent delay to the exact duration of the track or selected section, giving you a 1:1 window to repeat the audio back out loud.
- **A–B Section Looping**: Pinpoint exact timestamps within a track to practice difficult phrases without replaying the entire file.
- **Speed Pitch & Tempo Control**: Slow down complex phrases to 0.5x–0.8x or speed up review to 1.25x–2.0x.

### 📑 Multi-Select & Range Selection
- **Intuitive Long-Press Range Gestures**: Long-press a song to start selection mode, then long-press any second song in **Folders**, **Playlists**, or **Albums** to automatically select every song in between.
- **Floating Selection Bar**: View live selection count, tap **Select All**, clear selection, or tap **Play** to immediately spin up a dedicated playback queue for the selected tracks.
- **Clean Badging**: Selected items highlight with distinct Material 3 check badges and elevation.

### 📁 Library & File Management
- **Folder Scanner & Hierarchical Explorer**: Organize your local audio files by directory structure.
- **Playlists & Albums**: Create and edit custom playlists, or browse by album and artist metadata.
- **Recent Playback Tracking**: Pick up right where you left off with full playback history.
- **Large Artwork / High-Contrast Thumbnails**: Modern dark-themed music artwork with dynamic fallbacks when embedded album art is unavailable.

### 💖 Creator Support & Open Source
- Support the independent development of Memorizer directly within the app via **UPI**:
  - **UPI ID**: `ansariusman@ptyes`
  - Integrated copy button and one-tap launch into installed UPI payment apps (GPay, PhonePe, Paytm, etc.).

---

## 📱 Screenshots & UI Highlights

- **Studio Player**: Focused playback controls, repetition pills, countdown timer badge, A-B scrubber, and volume/seek controls.
- **Library Tabs**: Tabs for *Songs*, *Playlists*, *Folders*, and *Artists/Albums*.
- **Multi-Selection Mode**: Contextual top bar with counter, Select All, and instantaneous queue play.

---

## 🛠️ Tech Stack & Architecture

- **Language**: Kotlin 2.1
- **UI Toolkit**: Jetpack Compose with Material Design 3 (M3)
- **Audio Engine**: Android `MediaPlayer` / Media3 architecture
- **Architecture**: MVVM with Kotlin Coroutines (`StateFlow`, `SharedFlow`)
- **Compatibility**:
  - `minSdk`: **23** (Android 6.0 Marshmallow)
  - `targetSdk`: **36** (Android 16 Baklava)
  - `compileSdk`: **36.1**

---

## 📥 Download & Install

Download the latest pre-built APK directly from the [Releases](https://github.com/KG6K/Memorizer/releases) page:

1. Go to [Releases](https://github.com/KG6K/Memorizer/releases).
2. Download `Memorizer-v<version>-debug-signed.apk` (or `Memorizer-v<version>-debug.apk`).
3. Tap the downloaded file on your Android device and confirm installation (allow installation from unknown sources if prompted).

---

## 🔨 Building from Source

Memorizer uses **Gradle 9.3.1** (system `gradle`, no `./gradlew` wrapper), **Android Gradle Plugin 9.1.1**, **JDK 21**, and **Android SDK 36.1**.

### Shared Requirements

| Component | Required Version |
| :--- | :--- |
| **JDK** | Java 21 (Eclipse Temurin / OpenJDK 21) |
| **Gradle** | `9.3.1` or newer (required by AGP `9.1.1`) |
| **Android SDK Platform** | API `36` / `36.1` (`compileSdk = 36.1`, `targetSdk = 36`, `minSdk = 23`) |
| **Android Build-Tools** | `36.0.0` or newer |
| **Git** | Any recent version |

### Common First Steps (All Local Environments)

1. Clone the repository:
   ```bash
   git clone https://github.com/KG6K/Memorizer.git
   cd Memorizer
   ```
2. Restore the debug signing keystore (required before running `:app:assembleDebug`):
   - **Linux / Termux:**
     ```bash
     base64 -d debug.keystore.base64 > debug.keystore
     ```
   - **macOS:**
     ```bash
     base64 --decode < debug.keystore.base64 > debug.keystore
     ```
   - **Windows (PowerShell):**
     ```powershell
     [IO.File]::WriteAllBytes("debug.keystore", [Convert]::FromBase64String((Get-Content -Raw debug.keystore.base64)))
     ```

---

<details>
<summary><strong>📱 Build in Termux (On-Device Android ARM64)</strong></summary>

You can compile Memorizer directly on an Android phone (ARM64 / `aarch64`) using [Termux from F-Droid](https://f-droid.org/packages/com.termux/).

> **Note:** Official Android Gradle Plugin releases bundle an `x86_64` `aapt2` binary that cannot run on ARM64 Android devices. The steps below override `aapt2` with Termux's native ARM64 `aapt2` and tune Gradle's JVM heap for mobile RAM.

#### 1. Install Base Packages & Native ARM64 `aapt2`
```bash
pkg update && pkg upgrade -y
pkg install -y git openjdk-21 aapt2 wget unzip curl coreutils
```

#### 2. Configure `JAVA_HOME`
```bash
export JAVA_HOME="$PREFIX/lib/jvm/java-21-openjdk"
export PATH="$JAVA_HOME/bin:$PATH"
java -version
```

#### 3. Install Gradle 9.3.1
Termux's default `gradle` package may be older than what AGP 9.1.1 requires, so install Gradle 9.3.1 directly:
```bash
mkdir -p "$HOME/tools"
wget -O "$HOME/tools/gradle-9.3.1-bin.zip" \
  https://services.gradle.org/distributions/gradle-9.3.1-bin.zip
unzip -q "$HOME/tools/gradle-9.3.1-bin.zip" -d "$HOME/tools"
rm "$HOME/tools/gradle-9.3.1-bin.zip"

export GRADLE_HOME="$HOME/tools/gradle-9.3.1"
export PATH="$GRADLE_HOME/bin:$PATH"
gradle -v
```

#### 4. Install Android SDK Command-Line Tools
```bash
export ANDROID_HOME="$HOME/android-sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
mkdir -p "$ANDROID_HOME/cmdline-tools"

wget -O "$HOME/tools/cmdline-tools.zip" \
  https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
unzip -q "$HOME/tools/cmdline-tools.zip" -d "$ANDROID_HOME/cmdline-tools"
mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
rm "$HOME/tools/cmdline-tools.zip"

export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"

yes | sdkmanager --licenses
sdkmanager "platforms;android-36" "platforms;android-36.1" "build-tools;36.0.0" "platform-tools"
```
*(Optional: Add the `export` lines above to `~/.bashrc` so they persist in future Termux sessions.)*

#### 5. Clone, Restore Keystore & Build the Debug APK
```bash
git clone https://github.com/KG6K/Memorizer.git
cd Memorizer
base64 -d debug.keystore.base64 > debug.keystore

gradle :app:assembleDebug --no-daemon \
  -Pandroid.aapt2FromMavenOverride="$PREFIX/bin/aapt2" \
  -Dorg.gradle.jvmargs="-Xmx1536m -Dfile.encoding=UTF-8" \
  -Dorg.gradle.workers.max=2
```
*(On devices with 8 GB+ RAM, you can raise `-Xmx1536m` to `-Xmx2g` for faster builds.)*

#### 6. Export the APK to Your Downloads Folder
```bash
termux-setup-storage
cp app/build/outputs/apk/debug/app-debug.apk ~/storage/downloads/Memorizer-debug.apk
```
Open your Android file manager, navigate to **Downloads**, and tap `Memorizer-debug.apk` to install.

</details>

<details>
<summary><strong>🖥️ Build in Android Studio (Windows / macOS / Linux)</strong></summary>

1. Install **Android Studio Meerkat / Narwhal** or newer.
2. Clone the repository and restore `debug.keystore` using the **Common First Steps** above.
3. Open the `Memorizer` folder in Android Studio.
4. Open **Settings / Preferences → Languages & Frameworks → Android SDK**:
   - Under **SDK Platforms**, install **Android 16 (API 36 / 36.1)**.
   - Under **SDK Tools**, install **Android SDK Build-Tools 36.x**.
5. Open **Settings / Preferences → Build, Execution, Deployment → Build Tools → Gradle**:
   - Set **Gradle JDK** to **JDK 21** (JetBrains Runtime 21 or Temurin 21).
   - Ensure Gradle version **9.3.1+** is configured if prompted.
6. Wait for Gradle sync to finish, then click **Run ▶** to install directly on a connected device/emulator, or choose **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
7. The built APK is saved at:
   ```text
   app/build/outputs/apk/debug/app-debug.apk
   ```

</details>

<details>
<summary><strong>🐧 Build on Linux (Command Line)</strong></summary>

#### 1. Install JDK 21 & Tools (Debian / Ubuntu)
```bash
sudo apt update
sudo apt install -y git openjdk-21-jdk wget unzip
```

#### 2. Install Gradle 9.3.1
```bash
wget -O /tmp/gradle-9.3.1-bin.zip \
  https://services.gradle.org/distributions/gradle-9.3.1-bin.zip
sudo unzip -q /tmp/gradle-9.3.1-bin.zip -d /opt
rm /tmp/gradle-9.3.1-bin.zip
export PATH="/opt/gradle-9.3.1/bin:$PATH"
```

#### 3. Install Android SDK Command-Line Tools
```bash
export ANDROID_HOME="$HOME/Android/Sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
mkdir -p "$ANDROID_HOME/cmdline-tools"

wget -O /tmp/cmdline-tools.zip \
  https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
unzip -q /tmp/cmdline-tools.zip -d "$ANDROID_HOME/cmdline-tools"
mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
rm /tmp/cmdline-tools.zip

export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
yes | sdkmanager --licenses
sdkmanager "platforms;android-36" "platforms;android-36.1" "build-tools;36.0.0" "platform-tools"
```

#### 4. Clone, Restore Keystore & Build
```bash
git clone https://github.com/KG6K/Memorizer.git
cd Memorizer
base64 -d debug.keystore.base64 > debug.keystore

gradle :app:assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

</details>

<details>
<summary><strong>🍎 Build on macOS (Command Line — Apple Silicon & Intel)</strong></summary>

#### 1. Install JDK 21 & Android Command-Line Tools via Homebrew
```bash
brew install openjdk@21 git
brew install --cask android-commandlinetools

export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
export ANDROID_HOME="$HOME/Library/Android/sdk"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
```

#### 2. Install Gradle 9.3.1
```bash
curl -L -o /tmp/gradle-9.3.1-bin.zip \
  https://services.gradle.org/distributions/gradle-9.3.1-bin.zip
mkdir -p "$HOME/tools"
unzip -q /tmp/gradle-9.3.1-bin.zip -d "$HOME/tools"
rm /tmp/gradle-9.3.1-bin.zip
export PATH="$HOME/tools/gradle-9.3.1/bin:$PATH"
```

#### 3. Install Required Android SDK Packages
```bash
yes | sdkmanager --licenses
sdkmanager "platforms;android-36" "platforms;android-36.1" "build-tools;36.0.0" "platform-tools"
```

#### 4. Clone, Restore Keystore & Build
```bash
git clone https://github.com/KG6K/Memorizer.git
cd Memorizer
base64 --decode < debug.keystore.base64 > debug.keystore

gradle :app:assembleDebug
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

</details>

<details>
<summary><strong>🪟 Build on Windows (PowerShell / Command Prompt)</strong></summary>

#### 1. Install JDK 21 & Git (PowerShell)
```powershell
winget install EclipseAdoptium.Temurin.21.JDK
winget install Git.Git
```
Restart PowerShell and verify `java -version` shows Java 21.

#### 2. Install Gradle 9.3.1
Download [Gradle 9.3.1](https://services.gradle.org/distributions/gradle-9.3.1-bin.zip), extract it to `C:\Tools\gradle-9.3.1`, and add `C:\Tools\gradle-9.3.1\bin` to your `Path`:
```powershell
$env:PATH = "C:\Tools\gradle-9.3.1\bin;$env:PATH"
gradle -v
```

#### 3. Configure Android SDK
If you already installed Android Studio, point `ANDROID_HOME` to its SDK folder; otherwise download the Windows Android Command-Line Tools zip and extract it to `%LOCALAPPDATA%\Android\Sdk\cmdline-tools\latest`:
```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:ANDROID_SDK_ROOT = $env:ANDROID_HOME
$env:PATH = "$env:ANDROID_HOME\cmdline-tools\latest\bin;$env:ANDROID_HOME\platform-tools;$env:PATH"

sdkmanager --licenses
sdkmanager "platforms;android-36" "platforms;android-36.1" "build-tools;36.0.0" "platform-tools"
```

#### 4. Clone, Restore Keystore & Build
```powershell
git clone https://github.com/KG6K/Memorizer.git
cd Memorizer
[IO.File]::WriteAllBytes("debug.keystore", [Convert]::FromBase64String((Get-Content -Raw debug.keystore.base64)))

gradle :app:assembleDebug
```
Output APK: `app\build\outputs\apk\debug\app-debug.apk`

</details>

<details>
<summary><strong>⚙️ Build with GitHub Actions (Cloud CI)</strong></summary>

This repository includes an automated workflow at `.github/workflows/android-debug-release.yml` that sets up JDK 21, Gradle 9.3.1, Android SDK licenses, keystores, and builds & signs the APK automatically.

1. Fork this repository on GitHub.
2. Push changes to `main` (or open the **Actions** tab → **Build & Release Signed Debug APK** → **Run workflow**).
3. Download the compiled APK and `SHA256SUMS.txt` from the workflow **Artifacts** section or your fork's **Releases** page.

</details>

<details>
<summary><strong>🔐 Building a Signed Release APK</strong></summary>

Release builds read signing credentials from environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD`) with key alias `upload`.

#### 1. Generate Your Own Upload Keystore (First Time Only)
```bash
keytool -genkeypair -v \
  -keystore my-release-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias upload
```

#### 2. Export Signing Environment Variables & Build
- **Linux / macOS / Termux:**
  ```bash
  export KEYSTORE_PATH="$PWD/my-release-key.jks"
  export STORE_PASSWORD="your-store-password"
  export KEY_PASSWORD="your-key-password"

  gradle :app:assembleRelease
  ```
  *(On Termux, append `--no-daemon -Pandroid.aapt2FromMavenOverride="$PREFIX/bin/aapt2" -Dorg.gradle.jvmargs="-Xmx1536m -Dfile.encoding=UTF-8"`.)*

- **Windows (PowerShell):**
  ```powershell
  $env:KEYSTORE_PATH = "$PWD\my-release-key.jks"
  $env:STORE_PASSWORD = "your-store-password"
  $env:KEY_PASSWORD = "your-key-password"

  gradle :app:assembleRelease
  ```

#### 3. Verify the Signed Release APK
```bash
apksigner verify -v --print-certs app/build/outputs/apk/release/app-release.apk
```
Output APK: `app/build/outputs/apk/release/app-release.apk`

</details>

<details>
<summary><strong>🧪 Running Unit & Robolectric Tests</strong></summary>

Memorizer includes local JVM unit and Robolectric tests that run without an Android emulator:

```bash
# Desktop (Linux / macOS / Windows)
gradle :app:testDebugUnitTest

# Termux / low-RAM devices
gradle :app:testDebugUnitTest --no-daemon \
  -Pandroid.aapt2FromMavenOverride="$PREFIX/bin/aapt2" \
  -Dorg.gradle.jvmargs="-Xmx1536m -Dfile.encoding=UTF-8"
```

</details>

<details>
<summary><strong>🛠️ Troubleshooting Common Build Errors</strong></summary>

| Error / Symptom | Cause | Fix |
| :--- | :--- | :--- |
| `AAPT2 aapt2-... Daemon startup failed` or `Exec format error` (Termux) | AGP tries to run an `x86_64` `aapt2` binary on ARM64 Android | Run `pkg install aapt2` and pass `-Pandroid.aapt2FromMavenOverride="$PREFIX/bin/aapt2"` |
| `java.lang.OutOfMemoryError` or Gradle process killed (Termux / low-RAM PC) | `gradle.properties` defaults to `-Xmx4g` | Override heap and workers: `--no-daemon -Dorg.gradle.jvmargs="-Xmx1536m -Dfile.encoding=UTF-8" -Dorg.gradle.workers.max=2` |
| `Keystore file '.../debug.keystore' not found for signing config 'debugConfig'` | Base64 keystore has not been decoded yet | Run `base64 -d debug.keystore.base64 > debug.keystore` (or PowerShell equivalent on Windows) |
| `./gradlew: No such file or directory` | This repository uses system `gradle` instead of the Gradle wrapper | Install Gradle `9.3.1` and run `gradle :app:assembleDebug` |
| `Minimum supported Gradle version is 9.x` or `Unsupported class file major version` | Outdated Gradle or JDK | Verify `java -version` is **JDK 21** and `gradle -v` is **9.3.1+** |
| `Failed to install the following Android SDK packages as some licences have not been accepted` | Android SDK licenses not accepted | Run `yes \| sdkmanager --licenses` and ensure `ANDROID_HOME` points to your SDK directory |

</details>

---

## ☕ Support the Project

If you find Memorizer helpful for your memorization or studies, consider supporting its development:

- **UPI ID**: `ansariusman@ptyes`
- **Star this repository** on GitHub ⭐ to help others discover it!

---

## 📄 License

```
Copyright (c) 2026 KG6K

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

    http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License.
```
