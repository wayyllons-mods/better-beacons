# Better Beacons

A Minecraft Java Edition mod for **Fabric** and **NeoForge** that makes beacons more useful without
building huge pyramids.

**The mod must be installed on the client as well as the server.** The beacon screen gains extra slots and
synced values, so a client without the mod is disconnected when it opens a beacon on a modded server.
Neither loader's metadata can force this, so there is no automatic check when a client joins.

## Features

- **Bottom-to-sky effects.** Beacon effects reach every player inside the horizontal range from the
  world's minimum build height upward with no upper limit. Vanilla only covers a short distance below the
  beacon.
- **Stored base blocks instead of a pyramid.** Only the 3x3 layer directly under the beacon is required.
  The beacon has a 9-slot storage that accepts any block from the `#minecraft:beacon_base_blocks` tag
  (iron, gold, emerald, diamond, netherite blocks, plus anything datapacks add). Stored blocks are not
  consumed. You can take them back out, they are saved with the beacon, and they drop when the beacon is
  broken. Existing vanilla pyramids keep working unchanged, and stored blocks add to them.
- **Two new levels.** Level 5 and level 6 extend the range. They add no new powers.
- **Hostile spawn blocking.** While a beacon is active (level 1 or higher, beam unobstructed) and its
  toggle is on, natural spawning of hostile (`MONSTER` category) mobs and phantoms is blocked in the same
  horizontal square as its effects, at any height, in that dimension. Each beacon has its own toggle,
  which is on by default.
- **Endless beam.** The beam's top segment is drawn up to the camera's view distance above the camera,
  however high you fly, so it always appears to go on forever. End gateway beams are unchanged.
  Known cosmetic limitation: above about Y = 16,000,000, 32-bit float precision can make the beam texture
  shift by a block or two as the camera moves.

## Levels, thresholds and ranges

The beacon adds its stored blocks to the blocks in its pyramid. A pyramid of N full layers counts as the
cumulative block count of those layers. A beacon with no 3x3 layer under it stays inactive, however many
blocks it stores.

| Level | Total blocks needed | Stored blocks needed on a bare 3x3 | Range (blocks) |
|------:|--------------------:|-----------------------------------:|---------------:|
| 1     | 9                   | 0                                  | 20             |
| 2     | 34                  | 25                                 | 30             |
| 3     | 83                  | 74                                 | 40             |
| 4     | 164                 | 155                                | 50             |
| 5     | 285                 | 276                                | 75             |
| 6     | 454                 | 445                                | 100            |

All base block types count equally. The 9 slots hold up to 576 blocks.

## Spawn blocking scope

Blocked inside the area of an active beacon with its toggle on:
- natural spawning of hostile (`MONSTER` category) mobs
- phantoms

Not affected:
- spawner blocks and trial spawners
- spawn eggs and commands
- raids, patrols and zombie reinforcements
- every other mob category (animals, water and ambient mobs, and so on)

## Using the beacon screen

Open a beacon to see a **Storage** panel on the left of the usual beacon screen:
- **3x3 slots.** Put base blocks here. Shift-clicking base blocks from your inventory sends them to
  storage. Payment items (ingots, emeralds, diamonds) still go to the payment slot as usual.
- **Level / Range.** The beacon's current level and effect radius.
- **Blocks a/b.** Blocks stored now, and how many stored blocks the next level needs.
- **Block Mobs.** A switch that turns hostile spawn blocking on or off for this beacon. Hover over it to
  see a tooltip.

Changes to the storage take effect within a tick, as long as the beam is unobstructed.

## Supported versions

| Loader   | Minecraft | Loader version           |
|----------|-----------|--------------------------|
| Fabric   | 26.4      | Fabric Loader 0.20.1+    |
| NeoForge | 26.4      | NeoForge 26.4.0.34-beta+ |

The mod needs Java 25. On Fabric, Fabric API is optional: install it if you want the mod's translations
to load. Without it, the screen falls back to built-in English text.

## Building

You need JDK 25.

```
./gradlew build
```

The jars are written to:
- `fabric/build/libs/betterbeacons-fabric-26.4-<version>.jar`
- `neoforge/build/libs/betterbeacons-neoforge-26.4-<version>.jar`

The project follows the MultiLoader layout. All game logic and mixins live in `common`. `fabric` and
`neoforge` hold only the loader metadata, entrypoints, and one NeoForge-only render bounding box mixin.

Game tests (Fabric):

```
./gradlew :fabric:runGameTest          # server game tests
./gradlew :fabric:runClientGameTest    # client game test (needs a display), takes screenshots
```

## License

[MIT](LICENSE)
