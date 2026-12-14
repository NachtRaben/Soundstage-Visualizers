# Soundstage Visualizers in detail

The README covers what Soundstage Visualizers does, how to pick a scene and what you need. This page is for modpack
makers and add-on developers: the scenes, where a choice is stored, compatibility, what to do when something goes wrong,
translating and building.

## The scenes

Halo, LED Wall, Hi-Fi, Lighthouse, Aurora, Campfire, Rainy Window, City Lights, Night Drive, Star Route, Fireworks,
Lanterns, Tunnel, Ridges, Vectorscope, Oscilloscope and Waterfall.

- **Random** gives each display a new scene every 3 minutes; **Random (Track)** a new one on every track, and every 3
  minutes on a track with no end.
- A player picks in a display's menu (right-click it with an empty hand), under "Your preferences", "Visualizer".

## Compatibility

- Needs Soundstage 1.1.0 or newer. **Fabric needs Fabric Loader 0.19 or newer** and Fabric API, as Soundstage does.
- One jar for NeoForge, Forge and Fabric, on every Minecraft version Soundstage supports: 1.20.1 on Forge and Fabric,
  and 1.21.1, 1.21.11, 26.1, 26.2 and 26.3 on NeoForge and Fabric.
- Install it only on the games of the players who want the scenes. A server does not need it, and players without it
  see the plain card.
- It uses Soundstage's add-on API (`com.nachtraben.soundstage:soundstage-api`) and offers no API of its own. Another
  add-on adds scenes the same way; see "The add-on API" in Soundstage's DEVELOPERS.md.

## Settings, files and network

- It has no settings page, commands or config file of its own.
- Each player's choice (**Default**, a scene, **Random** or **Random (Track)**) is `cardStyle` in their
  `config/soundstage-client.aon` (for example `visualizers:aurora`). Nothing is sent to the server.
- A scene chosen in Soundstage 1.0.x is kept: Soundstage reads the old name (`aurora`) as this add-on's scene of that
  name. That relies on this add-on's id staying `visualizers`.
- It makes no network connections and writes no files.

## If something goes wrong

- **No Visualizer entry in a display's menu, or only the plain card:** the add-on is missing from that player's game,
  or Soundstage is older than 1.1.0.
- **A display shows only the card's text on black:** the player's graphics could not run the scene's shader, so the
  scene cannot draw there. Other scenes and other players are not affected.
- **The game names a missing mod at start:** it needs Soundstage 1.1.0 or newer and, on Fabric, Fabric API.

## Translating

Soundstage Visualizers follows the game's language setting and shows English wherever a translation is missing. It ships
in English, Spanish (Spain and Mexico), German, French, Brazilian Portuguese, Russian, Simplified and Traditional
Chinese, Japanese, Korean, Italian, Polish, Ukrainian, Turkish, Dutch, Czech, Swedish, Vietnamese, Indonesian, Hungarian,
Norwegian (Bokmål), Romanian, Danish, Finnish and Greek; every language but English is a machine-made first version, and corrections are welcome.

- Each language is one file, `src/main/resources/assets/soundstage_visualizers/lang/<code>.json`, named by the game's
  language code; `en_us.json` is the reference. Keep each `%s`, `%1$s` and `%%` from the English text. A key left out
  shows in English.
- Run `./gradlew checkTranslations` before sending a correction, then open a pull request on the public repository.
- Resource packs can replace these language files too.

## Building

```sh
./gradlew build
```

Needs `com.nachtraben.soundstage:soundstage-api` (from `repo.armadeus.dev`, or `mavenLocal` when building against an
unreleased Soundstage). The jar is `build/libs/soundstage-visualizers-<version>.jar`. It compiles for Java 17.
The build applies ArmaLib's build plugin (`armalib.addon`, from `repo.armadeus.dev`), so Gradle itself runs on Java 25;
`-Parmalib.buildLogic=<ArmaLib checkout>/build-logic` builds against a local ArmaLib instead.

## Licence

Apache License 2.0. See `LICENSE` and `NOTICE`.
