# Iron Horse

Drivable steam locomotives, train couplings and railway decorations for vanilla rails.
A Fabric mod for **Minecraft 26.3** (requires Fabric API, Java 25).

## What it adds

| Thing | What it does |
|---|---|
**Rolling stock** (all placed on rails like minecarts, all rideable, all coupleable)

| Thing | What it does |
|---|---|
| **Steam Locomotive** | The engine you drive. Burns coal, charcoal or coal blocks. Smokes, chuffs faster as it speeds up, whistles. |
| **Passenger Coach** | Open-sided coach in crimson lake with bench seats and a clerestory roof. |
| **Caboose** | Red brake van with a cupola, stove pipe and tail lamps. Put it at the end of the train. |
| **Coal Wagon** | Open wagon heaped with coal. |
| **Log Wagon** | Flatcar with stakes and a load of spruce logs. |
| **Train Coupler** | Links any minecarts (vanilla chest, hopper, TNT and furnace carts included) into a train that follows the locomotive, pulling and pushing. |
| **Coal tender** | Couple a chest or hopper minecart directly behind the engine and it shovels fuel from it automatically. |

**Track and lineside**

| Thing | What it does |
|---|---|
| **Buffer Stop** | The red-and-white bumper for the end of a line. |
| **Railway Signal** | Two-aspect signal: red normally, green while powered. |
| **Station Stop Board** | Place it within 2 blocks of the track. A locomotive passing it brakes to a stop, a chime plays, and the driver presses W to depart. Power it with redstone and it shows **GO**: trains run straight through. |
| **Whistle Post** | The classic "W" sign. Locomotives passing it blow their whistle automatically. |
| **Crossing Signal** | Crossbuck with two red lamps. Give it redstone (a detector rail is perfect) and the lamps flash alternately while a bell rings. |
| **Crossing Gate** | Barrier arm that lowers across the road while powered. Wire it to the same detector rail as the crossing signal. The arm is for show: it doesn't stop players or mobs. |

**Station**

| Thing | What it does |
|---|---|
| **Platform Edge** | Full block with a yellow safety line and tactile strip. Face the track when you place it and the line ends up on the track side. |
| **Platform Lamp** | Lantern on a post. Light level 15. |
| **Platform Bench** | Wooden bench on cast-iron ends. |
| **Station Clock** | Double-sided platform clock. |

### Driving

Right-click the locomotive with an empty hand to climb aboard, then:

- **W / S**: step the throttle through notches: 5 forward, 3 reverse, idle in the middle. Each notch is a target speed (cruise control). Pulling against your direction of travel brakes.
- **Space**: whistle.
- **Shift**: get off. Nobody at the controls closes the throttle (dead man's switch).

The first time an engine moves, its front is wherever you are looking. After that it keeps its front: forward always means smokestack-first.
The action bar shows the throttle and fuel gauge.

### Coupling

1. Use the coupler on the cart in **front** (for example the locomotive).
2. Use it on the cart that should **follow** it (within 4 blocks).
3. Repeat down the train. Sneak-use the coupler on a cart to uncouple it.

Couplings snap if two carts end up more than 6 blocks apart (derailment, for instance).

### Building a line

A typical setup: a locomotive, a chest minecart as tender, a couple of passenger coaches and a caboose,
all coupled. Put station stop boards beside each platform. Put a whistle post before each level crossing,
and a detector rail just before the crossing wired to a crossing signal and a crossing gate on each side
of the road. Finish each end of the line with a buffer stop.

### Recipes

- **Steam Locomotive**: furnace minecart, 3 iron ingots, 3 iron blocks (`I  / IFI / BBB`).
- **Train Coupler**: iron chain + iron ingot (diagonal).
- **Buffer Stop**: 3 red concrete, 2 iron ingots, 3 logs.
- **Crossing Signal**: 2 white concrete, 2 redstone lamps, 2 iron ingots.
- **Railway Signal**: red stained glass, lime stained glass, redstone torch, 2 iron ingots.
- **Passenger Coach**: minecart, 3 iron ingots, 2 planks (`III / PMP`).
- **Caboose**: minecart, 2 red dye, 1 iron ingot, 2 planks (`RIR / PMP`).
- **Coal Wagon**: minecart, coal block, 5 iron ingots (`ICI / IMI`).
- **Log Wagon**: minecart, 3 logs, 2 iron ingots (`LLL / IMI`).
- **Crossing Gate**: 2 red concrete, 1 white concrete, 2 iron ingots.
- **Station Stop Board**: 2 red concrete, white dye, 2 sticks.
- **Whistle Post**: 2 white concrete, black dye, 2 sticks.
- **Platform Edge** (x6): 3 yellow dye, 6 smooth stone.
- **Platform Lamp**: lantern on 2 iron bars (vertical).
- **Platform Bench** (x2): 3 wooden slabs, 2 iron nuggets.
- **Station Clock**: clock on an iron ingot (vertical).

## Building the jar

**Easiest: GitHub Actions (no setup).** Push this folder to a new GitHub repository. The included
workflow (`.github/workflows/build.yml`) builds on every push. Open the run under the
**Actions** tab and download the `ironhorse-jar` artifact. The file you want is
`ironhorse-1.1.0+26.3.jar` (not the `-sources` one).

**Locally:** install a Java 25 JDK, then run `./gradlew build` (Windows: `gradlew.bat build`).
The jar lands in `build/libs/`. `./gradlew runClient` launches a test game with the mod loaded.

## Publishing on Modrinth

1. Sign in at modrinth.com, then **Create a project** (type: Mod).
2. Paste `MODRINTH.md` into the description and upload `src/main/resources/assets/ironhorse/icon.png` as the icon.
3. **Upload a version**: the built jar; loader **Fabric**; game version **26.3**; environment
   **client and server**; add **Fabric API** as a *required* dependency.
4. Before publishing, change `authors` (and optionally `contact`) in `src/main/resources/fabric.mod.json`.

## Status and known caveats

This was written without access to a Minecraft 26.3 jar, so it has not been compiled against the
real game or play-tested yet. Every Minecraft and Fabric API it uses was checked against Fabric's 26.3
reference mod, Fabric API, NeoForge's 26.3 patches and other open-source 26.3 minecart mods, and the
code compiles cleanly against stand-ins for those APIs. If the first real build reports an error, it
will most likely be a renamed method; the error message points straight at it.

Things to check on the first run:

- **Vehicle model orientation.** Each vehicle body is drawn the way vanilla draws the furnace in a
  furnace minecart. If an engine or wagon looks sideways, open its file in
  `src/main/resources/assets/ironhorse/blockstates/` (for example `locomotive_body.json` or
  `passenger_coach_body.json`) and add `"y": 90` (or 180 / 270) next to `"model"`.
- **Experimental minecart physics.** Built for the default minecart behaviour. The
  "Minecart Improvements" experiment should mostly work but isn't tuned for.

## Project layout

```
src/main/java/com/ironhorse/
  IronHorse.java              mod entry point
  entity/LocomotiveEntity     the engine: throttle, fuel, smoke, sound, HUD
  train/Couplings             train physics (follow the cart in front)
  train/TrainInteractions     coupler and fuelling right-clicks
  entity/WagonEntity          coach, caboose, coal and log wagons (one class, four types)
  block/                      buffer stop, crossing signal, plus shared classes for the
                              redstone-switched pieces (PoweredFacingBlock) and decorations
                              (DecorativeFacingBlock)
  mixin/AbstractMinecartMixin hooks every minecart into couplings
  network/                    driver key input, client to server
  registry/                   blocks, items, entity, sounds, data attachment
src/client/java/com/ironhorse/client/IronHorseClient   renderer + key forwarding
src/main/resources/assets/ironhorse/                    models, textures, sounds, lang
src/main/resources/data/                                recipes, loot tables, tags
```

All textures, models and sounds are original and were generated procedurally for this mod.

## Ideas for later versions

- Longer vehicles with their own entity models instead of minecart-sized bodies.
- Diesel and electric locomotives (electric ones drawing from powered rails).
- A "next train" departure board driven by detector rails.
- Signals that automatically block-protect a section of track, and that the locomotive obeys.
- Sitting on platform benches; a lowered crossing gate that actually blocks the road.
- Chunk loading while a train is running.
