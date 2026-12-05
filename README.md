# Ekxn

**Ekxn is an independent fork of [Conversations](https://conversations.im/), the Android XMPP (Jabber) messaging client.**

This repository contains a modified version of the Conversations codebase. It is maintained independently and is not an official project or release of the original Conversations team.

## Project status

Ekxn is a work in progress. The application is based on the upstream Conversations project, and changes in this repository may differ from upstream.

The Android application currently retains the original Conversations package namespace and build configuration. Project branding and technical changes are being handled separately and should not be assumed to be complete.

## Credits and upstream

Ekxn builds upon the work of the original Conversations developers and contributors.

- **Original project:** [Conversations](https://conversations.im/)
- **Upstream source repository:** [iNPUTmice/Conversations on Codeberg](https://codeberg.org/iNPUTmice/Conversations)
- **Original maintainer:** Daniel Gultsch, together with the upstream contributors
- **This fork:** [Breno2840/Ekxn-Fork](https://github.com/Breno2840/Ekxn-Fork)

All original copyright notices and attributions in the source code must be preserved. Changes made specifically for Ekxn do not replace or claim ownership of the original Conversations work.

## Building

This is an Android Gradle project. To build it locally:

1. Clone this repository.
2. Open the project root in Android Studio, or use the included Gradle wrapper.
3. Install the Android SDK components required by the project.
4. Allow Gradle to sync, then build the desired variant.

The project configuration currently specifies Android compile SDK 36 and Java 21 compatibility. A local Android SDK installation and a compatible Android Gradle Plugin toolchain are required.

For a command-line debug build, run:

```bash
./gradlew assembleDebug
```

Build availability may change while the fork is being modified. No prebuilt APK or release is implied by this repository description.

## License

This project is distributed under the **GNU General Public License, version 3 (GPL-3.0)**. See the [LICENSE](LICENSE) file for the complete license text.

Ekxn is a modified work based on Conversations. The original project’s license and copyright notices remain applicable. Contributions and modifications in this fork are subject to the terms of the GPL-3.0; consult the relevant source-file notices for authorship and copyright details.

## Disclaimer

Ekxn is an independent community fork. It is not affiliated with, endorsed by, or supported by the Conversations project or its maintainers. “Conversations” is referenced solely to identify the upstream project on which this fork is based.
