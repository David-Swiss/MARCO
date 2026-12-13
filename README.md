# MARCO Client

A lightweight, client-side Fabric utility mod for Minecraft Java 26.3.

## Features currently implemented

- Right Shift opens and closes the MARCO menu.
- Dark menu with neon-green accents.
- Coordinates and waypoint HUD.
- Waypoint route planner for walkable areas in chunks currently loaded by the client, including one-block steps up and down.
- Optional auto-walk follows the calculated waypoint route using ordinary movement and jump input. It does not break blocks, cross gaps, swim, or navigate caves and is limited to a small loaded area.
- Smart Tool Manager selects the best matching tool already in the hotbar while the player is mining. It does **not** mine or attack automatically.
- Player and mob outlines for entities already known to the local client. It does not reveal entities outside client tracking or read hidden server data.
- Basic Litematica `.litematic` reader and schematic placement helper using ordinary game interactions.

## Important limitations

This is an early prototype, not a finished automation client. The waypoint auto-walk is experimental and only supports safe, loaded, walkable paths with one-block elevation changes; it does not mine through obstacles or handle caves, lava crossings, water routes, or complex terrain. Schematic placement requires the needed blocks in the hotbar and the player to be close enough to a valid support face. It does not bypass server permissions. Placement is subject to the server accepting normal interactions. Litematic rotation/mirror transforms and all schematic edge cases are not yet supported.

There is currently no BagelSMP-specific AH integration or automatic selling. Market prices, GUI slot layouts, and server rules must be verified before those actions can be automated. The mod does not automatically detect, enter, or loot other players' bases.

The build pipeline confirms that the project compiles; it does not replace testing inside Minecraft. Back up worlds before testing experimental mods.

## Install normally

1. Use a Minecraft Java 26.3 Fabric instance.
2. Install Fabric Loader 0.20.1 or newer and Fabric API 0.169.0+26.3.
3. Download the `MARCO-Fabric-26.3` artifact from the latest successful [GitHub Actions build](https://github.com/David-Swiss/MARCO/actions/workflows/build.yml).
4. Extract the ZIP and copy **`marco-0.1.0.jar`** (not the `-sources.jar`) into that instance's `mods` folder.
5. Start the Fabric instance and press **Right Shift** to open MARCO.

## Install or add MARCO with Hotwire

[Hotwire](https://modrinth.com/mod/irenehotwire) supports Fabric on Minecraft 26.3 and can add a mod from a JAR while the game is running.

1. Install Hotwire in the same Fabric 26.3 instance and start Minecraft.
2. Download the MARCO build artifact from the GitHub Actions link above and extract the ZIP.
3. Open Hotwire with **H** or `/hotwire`.
4. Use Hotwire's add-mod option to select `marco-0.1.0.jar` (or drop the JAR onto its screen).
5. If Hotwire reports that MARCO or a dependency needs a restart, follow that message and restart the instance.

Hotwire is in beta, so live adding or switching MARCO is not guaranteed. The normal `mods`-folder installation is the reliable fallback. MARCO does not bundle Hotwire or call its API.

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
