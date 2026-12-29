<p align="center">
  <img src="TMessagesProj/src/main/res-appicons/mipmap-xxxhdpi/ic_launcher.webp" width="96" alt="Xaviergram">
</p>

<h1 align="center">Xaviergram</h1>

<p align="center">
  A community-developed Android Telegram client based on the ExteraGram and Telegram for Android codebases,
  with original Xaviergram branding and a roadmap for extensive customization.
</p>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-orange.svg" alt="License"></a>
</p>

## Project status

Xaviergram is under active development. The current working build is a branded baseline; planned
interface and feature work is being introduced incrementally. A feature should not be considered
available until it has been implemented and verified in a build.

Xaviergram is a modified version based on exteraGram. Original project:
https://github.com/exteraSquad/exteraGram.

## Development direction

The planned Xaviergram interface has five main destinations:

- Home
- Contacts
- Calls
- Profile
- Settings

The Settings area is planned around Appearance, Privacy and Plugins. The long-term direction
includes detailed interface customization, per-chat appearance, reusable presets, privacy
options and a redesigned plugin manager. Availability of individual features depends on
implementation and compatibility with Telegram's client and server behavior.

## Build from source

### Requirements

- JDK 17
- Android SDK platform 37
- Android Build Tools 36.0.0
- Android NDK 29.0.14206865
- CMake 4.0.0
- Python 3.11 (required for the full flavor)
- Git with submodule support

### Clone

```bash
git clone --recurse-submodules https://github.com/hayzema05-tech/xxxueu.git
cd xxxueu
```

If the submodules were not initialized during cloning:

```bash
git submodule update --init --recursive
```

### API configuration

Create an `API_KEYS` file in the repository root:

```
APP_ID = 123456
APP_HASH = "your_api_hash"
MAPS_V2_API = ""

SIGNING_KEY_PASSWORD = key-password
SIGNING_KEY_ALIAS = key-alias
SIGNING_KEY_STORE_PASSWORD = keystore-password
```

Use your own Telegram API credentials. Do not commit API credentials, signing keys or
other secrets to the repository. The GitHub Actions build reads `TELEGRAM_API_ID` and
`TELEGRAM_API_HASH` from repository Actions secrets.

### Build

```bash
./gradlew :TMessagesProj:assembleFullArm64Debug
```

The APK is generated under:

```
TMessagesProj/build/outputs/apk/
```

## Credits and licensing

Xaviergram is based on the Telegram for Android codebase and incorporates third-party
open-source components. Their copyright notices and license obligations remain applicable.
See [LICENSE](LICENSE) and [ADDITIONAL_TERMS.md](ADDITIONAL_TERMS.md) for the governing
license and required attribution terms.
