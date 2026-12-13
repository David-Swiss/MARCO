# MARCO Client

A lightweight Fabric client-side mod for Minecraft Java 26.3.

## Current prototype (0.1.0)

- Right Shift opens/closes the MARCO menu.
- Dark interface with neon-green accents.
- Clickable module toggles (prototype UI only).
- Client-side only; no server plugin required.

The current toggles are interface placeholders. They do not yet automate farming, mining, movement, or reveal hidden server-side information. Later features will be implemented only for legitimate client-visible data and permitted server activity.

## Build

Requirements: JDK 25 and Gradle 9.6 or newer.

Run:

```bash
gradle build
```

The mod jar will be created in `build/libs/`.

## Install

Put the built `marco-0.1.0.jar` into the Minecraft instance's `mods` folder. Install Fabric Loader 0.20.1+ and Fabric API 0.169.0+26.3.

## Compatibility

Target: Minecraft Java 26.3, Fabric, Java 25+.
