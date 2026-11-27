# CreRaces

A fantasy race mod for Minecraft. Pick a race when you first join, from Dryads and Fairies to Slimes and the Undead, and play with its strengths, weaknesses and abilities. Abilities are learned from scrolls you research at the Research Table, and races can claim territory, form teams and take on quests from the Quest Board.

Races, abilities and quests are all plain JSON, so they can be changed with a data pack or added in a race pack dropped into the `mods` folder.

## Versions

| Minecraft | Loaders          |
|-----------|------------------|
| 1.21.1    | NeoForge, Fabric |
| 1.20.1    | Forge, Fabric    |

Required alongside it: [Architectury API](https://modrinth.com/mod/architectury-api), [Pehkui](https://modrinth.com/mod/pehkui) and Twilight Lib. Fabric also needs Fabric API.

## Building

Twilight Lib is built from source next to this repository, since the build compiles against its jars:

```
some-folder/
  creraces/
  twilight-lib/
```

Build Twilight Lib first, then run `./gradlew build` here. Each loader's jar ends up in its own `build/libs`, for example `1.21.1/neoforge/build/libs`.

The project is split by version, with Java in `<version>/common` and the loader modules beside it. Assets and data shared by both versions live in the top-level `common` folder.

## Documentation

- Players: [creraces.wiki.gg](https://creraces.wiki.gg)
- Race, ability and data pack authors: the [developer wiki](https://github.com/saydagames/creraces/wiki)

## License

All rights reserved.
