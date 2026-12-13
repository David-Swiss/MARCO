# BagelClient

A lightweight, client-side Fabric utility mod for Minecraft Java 26.3.

## Features currently implemented

- Right Control opens and closes the BagelClient menu.
- Dark menu with neon accents.
- Coordinates and waypoint HUD.
- Waypoint route planner for walkable areas in chunks currently loaded by the client, including one-block steps up and down.
- Optional auto-walk follows the calculated waypoint route using ordinary movement and jump input. It does not break blocks, cross gaps, swim, or navigate caves and is limited to a small loaded area.
- Smart Tool Manager selects the best tool already in the hotbar only while the player is actively mining a targeted block. It is disabled whenever an inventory or other screen is open and does **not** mine or attack automatically.
- Player and mob outlines for entities already known to the local client. It does not reveal entities outside client tracking or read hidden server data.
- Basic Litematica `.litematic` reader and schematic placement helper using ordinary game interactions.

## Important limitations

This is an early prototype, not a finished automation client. The waypoint auto-walk is experimental and only supports safe, loaded, walkable paths with one-block elevation changes; it does not mine through obstacles or handle caves, lava crossings, water routes, or complex terrain. Schematic placement requires the needed blocks in the hotbar and the player to be close enough to a valid support face. It does not bypass server permissions. Placement is subject to the server accepting normal interactions. Litematic rotation/mirror transforms and all schematic edge cases are not yet supported.

There is currently no server-specific AH integration or automatic selling. Market prices, GUI slot layouts, and server rules must be verified before those actions can be automated. The mod does not automatically detect, enter, or loot other players' bases.

The build pipeline confirms that the project compiles; it does not replace testing inside Minecraft. Back up worlds before testing experimental mods.

## Install

1. Use a Minecraft Java 26.3 Fabric instance.
2. Install Fabric Loader 0.20.1 or newer and Fabric API 0.169.0+26.3.
3. Download the latest successful BagelClient artifact from [GitHub Actions](https://github.com/David-Swiss/MARCO/actions/workflows/build.yml) or the published [Modrinth project](https://modrinth.com/project/BagelClient).
4. Extract the artifact ZIP and copy `BagelClient-<version>.jar` (not the sources JAR) into that instance's `mods` folder.
5. Start Minecraft and press **Right Control** to open BagelClient.

## Build from source

Requirements: JDK 25 and Gradle 9.8.0 or newer.

Run:

```bash
gradle build
```

The mod JAR is created in `build/libs/`.

## Compatibility

- Minecraft Java Edition 26.3
- Fabric Loader 0.20.1+
- Fabric API 0.169.0+26.3
- Java 25+

The internal Fabric mod ID remains `marco` for upgrade compatibility with existing installations and configuration.
