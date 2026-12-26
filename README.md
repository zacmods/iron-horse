# Iron Horse

By **ZacMods**. Drivable steam, diesel and electric trains for vanilla rails: coupled coaches and
freight, signals, stations, automatic running, and an in-game Railway Guide.
For **Minecraft 1.20.1** (this is the 1.20.1 branch; `main` is 26.4), on **Fabric** (with Fabric API) or **Forge** 47.
The Forge file also runs on **NeoForge** for 1.20.1. Java 17. MIT licensed.
The other Minecraft versions live on the `26.3`, `feature/26.2-1.4.0`, `feature/26.1-1.4.0`, `1.21.11`, `1.21.10`, `1.21.8`, `1.21.5` and `1.21.1` branches.

![A train at the station platform](docs/screenshots/train-at-platform.jpg)

| | |
|---|---|
| ![Driver's view](docs/screenshots/driver-view.jpg) | ![Level crossing](docs/screenshots/level-crossing.jpg) |
| ![The locomotive](docs/screenshots/locomotive-front.jpg) | ![Station](docs/screenshots/station.jpg) |
| ![Held at a red signal](docs/screenshots/held-at-red-signal.jpg) | ![Points lever switched to the branch](docs/screenshots/points-lever.jpg) |
| ![Goods train loading at a station](docs/screenshots/goods-train-loading.jpg) | ![Open goods wagons from empty to full](docs/screenshots/freight-lineup.jpg) |
| ![Diesel, electric and the new coaches](docs/screenshots/new-rolling-stock.jpg) | ![Engines and coaches repainted with dye](docs/screenshots/painted-stock.jpg) |
| ![Girder bridge, pier and tunnel portal](docs/screenshots/bridge-and-tunnel.jpg) | ![Departure board: next train due in 5 seconds](docs/screenshots/departure-board.jpg) |

*Screenshots from the automated in-game test (taken on a newer Minecraft version).*

## What it adds

| Thing | What it does |
|---|---|
**Rolling stock** (all placed on rails like minecarts, all rideable, all coupleable)

| Thing | What it does |
|---|---|
| **Steam Locomotive** | The engine you drive. Burns coal, charcoal or coal blocks. Smokes, chuffs faster as it speeds up, whistles. |
| **Diesel Shunter** | Rail-blue shunter with wasp-striped buffer beams. Burns anything a furnace does, worth what a furnace would get from it. A little slower than steam but quicker off the mark; puffs exhaust, sounds a horn. |
| **Electric Locomotive** | Crimson box-cab with a pantograph. No fuel: it charges whenever it's on a switched-on powered rail (full in 3 seconds standing still), throwing sparks. The fastest engine; hums, sounds a horn. |
| **Passenger Coach** | Open-sided coach in crimson lake with bench seats and a clerestory roof. |
| **Dining Car** | Umber and cream, with laid tables, chairs and warm lamps over each table. |
| **Sleeping Car** | Midnight blue with two-tier bunks. |
| **Observation Car** | Teal, with armchairs, a glazed dome and an open rear balcony with a brass railing. Put it at the back. |
| **Caboose** | Red brake van with a cupola, stove pipe and tail lamps. Put it at the end of the train. |
| **Coal Wagon** | The tender: 9 slots of storage. Couple it right behind a steam or diesel engine and the engine takes fuel from it as it needs it. Right-click to open it; a coaling stage, goods loaders and hoppers fill it too. |
| **Log Wagon** | Flatcar with stakes and a load of spruce logs. |
| **Train Coupler** | Links any minecarts (vanilla chest, hopper, TNT and furnace carts included) into a train that follows the locomotive, pulling and pushing. |
| **Open Goods Wagon** | 27-slot wagon. Crates and sacks pile up in it as it fills. |
| **Container Flat** | 36-slot flat wagon. One shipping container appears when it has goods, two when it's over half full. |
| **Box Van** | 27-slot covered van. Its doors slide open while it's being loaded or unloaded. |
| **Mail Van** | Post-office red box van for 27 stacks; doors open while it's worked, showing mail sacks. |
| **Coal tender** | Couple a Coal Wagon (or a chest or hopper minecart) directly behind the engine and it shovels fuel from it automatically. Goods wagons are cargo: an engine never burns what they carry. |

**Track and lineside**

| Thing | What it does |
|---|---|
| **Buffer Stop** | The red-and-white bumper for the end of a line. |
| **Railway Signal** | Two-aspect signal: red normally, green while powered or while a linked lever frame lever is pulled. Trains obey it: an engine stops before a red signal whose lamps face it, and moves off when it turns green. |
| **Points Lever** | Ground-frame lever. Put it beside a junction rail and pull it to switch the route; the disc shows green for the main line and yellow for the branch. |
| **Station Stop Board** | Place it within 2 blocks of the track. A locomotive passing it brakes to a stop, a chime plays, and the driver presses W to depart. A board belongs to the nearest track, so trains on the next track don't stop. Sneak-click it to make it one-way: only trains heading the way you are looking stop, and the board turns to face them. Power it with redstone and it shows **GO**: trains run straight through. Right-click it with an empty hand to set how long automatic trains wait there: 5, 8 (the default), 10, 15, 20, 30, 45 or 60 seconds. |
| **Whistle Post** | The classic "W" sign. Locomotives passing it blow their whistle automatically. |
| **Crossing Signal** | Crossbuck with two red lamps. Give it redstone (a detector rail is perfect) and the lamps flash alternately while a bell rings. |
| **Crossing Gate** | Barrier arm that lowers across the road while powered. Wire it to the same detector rail as the crossing signal. The arm is for show: it doesn't stop players or mobs. |

**Lineside and signal box**

| Thing | What it does |
|---|---|
| **Telegraph Pole** | A length of pole. Stack as many as you like. |
| **Telegraph Pole Top** | Crossarm with four insulators. Wires string themselves to the next pole top along the line (up to 12 blocks on, 3 up or down) and re-string when poles are added or removed. The wires are vanilla block display entities. |
| **Mile Post** | Cast-iron post with a number from 0 to 99 on both faces. Right-click to count up, sneak-click to count down. |
| **Gradient Post** | Two arms, each showing L (level) or 1 in 50, 100, 200 or 330, tilted up or down. Click an arm to change it. |
| **Lineside Fence** | Concrete posts and wire; joins up like a fence and keeps mobs off the line. |
| **Lever Frame** | Four levers (two red, two blue). Each can be linked to a railway signal or points lever up to 64 blocks away; pulling it clears the signal or throws the points. |
| **Signal Box Nameboard** | Three-block-wide SIGNAL BOX board; place it against the front wall. |

**Freight**

| Thing | What it does |
|---|---|
| **Goods Loader** | Gantry with a chute over the track. Fills the stopped wagon under the chute from the chest (or barrel, hopper...) behind or on top of it. |
| **Goods Unloader** | Empties the stopped wagon under its chute into the container behind or under it. |

**Big structures and working gadgets**

| Thing | What it does |
|---|---|
| **Water Tower** | Two blocks high, tank on top, spout swung out over the track. A steam engine that stops under the spout takes water for a few seconds; automatic trains wait for it. |
| **Coaling Stage** | Timber coal stage with a chute over the track. Fuels a stopped steam or diesel engine from the container behind it (or on top), with whatever that engine burns. Redstone pauses it; a comparator reads the engine's fuel. |
| **Tunnel Portal** | Stone arch three blocks wide and high. Place it in the block just above the rail where your tunnel starts, facing out. Trains pass through it. |
| **Girder Bridge** | Steel deck girders with low trusses along both sides. Place it looking along the line, lay the rail on top. |
| **Bridge Pier** | Stone pier to stack under a bridge. |
| **Departure Board** | Watches the line by itself: **DUE** with the seconds until the next train arrives, **HERE** (with the seconds until an automatic train leaves), **GONE** after it's left, **LATE** when an automatic train nearby has run out of fuel. A comparator reads 15 / 10 / 5 / 1. |
| **Turntable** | Lay a straight rail on it. Right-click (sneak for the other way) or pulse it with redstone: it turns the rail and the uncoupled engine or cart on it a quarter turn. |

**Station**

| Thing | What it does |
|---|---|
| **Platform Edge** | Full block with a yellow safety line and tactile strip. Face the track when you place it and the line ends up on the track side. |
| **Platform Lamp** | Lantern on a post. Light level 15. |
| **Platform Bench** | Wooden bench on cast-iron ends. |
| **Station Clock** | Double-sided platform clock. |
| **Station Name Sign** | Enamel running-in board, two blocks high and three wide. Rename it in an anvil before placing, or click it with a named name tag, and it shows that name on both faces (vanilla text displays). |
| **Platform Canopy** | A square of slate roof. Squares join up; a dagger-board valance hangs along every open edge. The roof sits at the bottom of its block, so it rests on columns below. |
| **Canopy Column** | Green cast-iron column to hold up the canopy. |
| **Ticket Office Window** | Hangs on a wall. Click it with paper to get a ticket to the nearest station (a renamed paper, a keepsake). |
| **Luggage Trolley** | Piled with trunks; holds 9 stacks like a dispenser. |
| **Milk Churns** | One to four churns; place more on the same spot to add one. |

### Driving

Right-click the locomotive with an empty hand to climb aboard, then:

- **W / S**: step the throttle through notches: 5 forward, 3 reverse, idle in the middle. Forward always means smokestack-first. Each notch is a target speed (cruise control). Pulling against your direction of travel brakes.
- **Space**: whistle.
- **Shift**: get off. Nobody at the controls closes the throttle (dead man's switch).

The first three times you climb aboard an engine, a line in chat reminds you of these controls
(showing your own key bindings) and points you to the Railway Guide.

The first time you open the throttle, the engine's front becomes wherever you are looking. After that
it keeps its front. To send it the other way, either use reverse, or turn it around: stop it, get
off, and **sneak + right-click it with an empty hand**.
The action bar shows the throttle, your speed in mph, the fuel gauge, and the next station ahead
(or **At** the station you're standing at). The next station is the nearest station name sign in
front of the train, up to 256 blocks away in loaded land; the line itself isn't followed, so round a
sharp curve it can name a station on another line.

**Headlamp.** At night, and in tunnels, an engine that's being driven or running automatically
lights its headlamp. It goes by daylight, not lamps nearby, so it stays on under platform lights.
Diesels and electrics light whichever end is leading; the steam engine has its lamp at the front.
The lamp glows on the model; it doesn't light up the track around it.

### Automatic running

Right-click an engine with a **clock** to put it in automatic mode; it heads off the way you're
looking along the track, at a steady speed, with nobody aboard. It:

- stops at every station stop board for as long as the board is set to (8 seconds unless you
  right-click it to change it: 5 to 60 seconds), then whistles and departs;
- stops at red signals facing it and waits for green;
- stops at a buffer stop, waits 5 seconds, and heads back the other way (so a line with a buffer
  stop at each end becomes a shuttle);
- keeps the right distance when it's pushing its train, so the front car stops short of the
  buffer stop.

While it runs automatically an engine keeps the chunks round it loaded (a 9 x 9 chunk area, with
things moving in the middle 5 x 5), so a train keeps working its line when nobody is near, and
automatic trains pick up again after the world is reloaded. Turn it off with
`/gamerule zacs_ironhorse.trains_keep_chunks_loaded false`.

A 1.20.1 dedicated server keeps running with nobody online (the `pause-when-empty-seconds`
setting only arrived in 1.21.2), so automatic trains keep working their lines then too.

Right-click it with the clock again to switch it off. If you're riding it, pressing W or S takes
the controls back.

### Freight

Goods wagons open like chests (right-click) and work with hoppers like vanilla chest minecarts.
For a proper goods yard:

1. Put a **Goods Loader** beside the track, placed while looking at the track, so its chute is over
   the rails. Put a chest behind it (or on top of it).
2. Stop a goods wagon under the chute: it fills at 4 items a tick. Only stopped wagons are worked,
   so trains running through are left alone.
3. At the other end, a **Goods Unloader** empties wagons into the chest behind (or under) it.

A chute works only the track right in front of it, so on a double track a wagon standing on the
far line is left alone (the same goes for the coaling stage and the water tower). Loaders and
unloaders can't be moved by pistons, so they keep their settings.

Redstone power pauses a loader. A comparator next to one reads how full the wagon under its chute
is, so you can, for example, turn a signal green when the wagon is full.

Right-click a loader or unloader with an item and it moves only that item (shown floating above
the gantry); right-click it with an empty hand to move everything again. A chest, barrel or hopper
clicked onto the top or back of the gantry is placed there as usual, not taken as the filter. That way one mixed train
can drop coal at one station and logs at the next.

**Loading runs.** An automatic train with more goods wagons than chutes edges forward one wagon
length at a time once the wagon under a chute is finished (full at a loader, empty at an unloader),
so one loader can fill a whole train. Normally a train leaves once goods stop moving for a second.
Sneak-click a loader to make trains **wait until the wagon is full** (an unloader: until it is
empty), however long that takes.

Automatic trains stop as usual at station boards and buffer stops, and then **wait until the
loading or unloading has finished** (up to a minute) before moving on. Put a station stop board
where your goods train should stop, line the loaders up with where its wagons come to rest, and the
railway runs your deliveries for you.

### Signals

A **Railway Signal** within a couple of blocks of the track holds trains coming towards its lamps
while it's red (unpowered). Signals facing the other way are ignored, so you can put one on each
side of the line for each direction. Wire it to a lever, a button, or a detector rail further up
the line (through a repeater or a latch if you want it to stay green). While you're held, W and S
set the throttle notch you'll move off with when it clears.

### Points

Vanilla rails already switch at T-junctions when they're powered. Put a **Points Lever** next to the
junction rail and pull it: the junction switches to the branch and the disc turns yellow. Pull it
back for the main line.

### Signal boxes

Put a **Lever Frame** in your signal box. To link a lever, click it with the **Train Coupler**, then
click the railway signal or points lever it should work (within 64 blocks). Sneak-click a lever with
the coupler to unlink it. Right-click a lever to pull it: its signal clears (redstone can still clear
it too) or its points switch. The links are saved in the frame's chunk; break the frame and its
signals go back to red.

### The Railway Guide

Every player gets the **Iron Horse Railway Guide** the first time they join a world with the mod:
a written book covering every piece, how to drive, couple, run trains automatically, signal, load
freight, and every recipe. Its text comes from the language file, so it stays up to date with
the mod. A book and a rail make another copy.

### Paint

Right-click an engine or coach with any dye to repaint its livery in that colour; the lining,
windows, lamps and ironwork stay as they are. A water bucket washes it back to the original
colours (and keeps its water). Goods wagons keep their working colours.

### Electric lines

An electric engine needs no fuel, but it only charges on a **powered rail that's switched on**.
A short stretch of powered rail with redstone blocks (or a lever) under it at each station makes a
charging point: the engine charges in seconds as it stops or runs over it, and a full charge lasts
about five minutes of running. Its HUD shows the charge, and "Charging" while it fills.

### Coupling

1. Use the coupler on the cart in **front** (for example the locomotive).
2. Use it on the cart that should **follow** it (within 4 blocks).
3. Repeat down the train. Sneak-use the coupler on a cart to uncouple it.

Couplings snap if two carts end up more than 6 blocks apart (derailment, for instance).

### Mobs on the line

A moving train isn't stopped by a mob on the rails. The engine throws whatever is in its path
clear to one side, and mobs are hurt, harder the faster the train is going. Players and tamed
pets are only pushed aside, never hurt. Engines and wagons don't scoop up mobs as passengers.

### Villagers and pets

Coaches (passenger coach, dining, sleeping and observation cars) and the caboose carry villagers
and animals, one to a car, like any minecart:

- A **villager** who walks into an empty coach gets in. Park a coach at a village station and
  sooner or later someone will board.
- A **tame pet** (wolf, cat, parrot...) that isn't sitting follows you aboard: it gets into an
  empty coach it walks into while you're riding the same train.
- **Leading an animal on a lead?** Right-click an empty coach (with an empty hand, or more leads in it) and it gets in
  instead of you, and you get the lead back. Hostile mobs never board.
- **Sneak + right-click** a coach with an empty hand to let its passenger off. It won't walk
  back in for 30 seconds.

### Building a line

A typical setup: a locomotive, a chest minecart as tender, a couple of passenger coaches and a caboose,
all coupled. Put station stop boards beside each platform. Put a whistle post before each level crossing,
and a detector rail just before the crossing wired to a crossing signal and a crossing gate on each side
of the road. Finish each end of the line with a buffer stop.

### Recipes

- **Steam Locomotive**: furnace minecart, 3 iron ingots, 3 iron blocks (`I  / IFI / BBB`).
- **Train Coupler**: chain + iron ingot (diagonal).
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
- **Points Lever**: lime dye, lever, iron ingot (vertical).
- **Open Goods Wagon**: minecart, chest, 2 planks, 2 iron ingots (`PCP / IMI`).
- **Box Van**: minecart, chest, 5 planks, 2 iron ingots (`PPP / PCP / IMI`).
- **Container Flat**: minecart, 2 chests, 3 iron ingots (`CIC / IMI`).
- **Goods Loader**: hopper, yellow dye, 4 iron ingots (`IYI / IHI`).
- **Goods Unloader**: hopper, blue dye, 4 iron ingots (`IBI / IHI`).
- **Diesel Shunter**: minecart, furnace, 2 pistons, 5 iron ingots (`III / PFP / IMI`).
- **Electric Locomotive**: minecart, lightning rod, copper block, 2 redstone, 4 iron ingots (`ILI / RCR / IMI`).
- **Dining Car**: passenger coach + smoker (shapeless).
- **Sleeping Car**: passenger coach + any bed (shapeless).
- **Observation Car**: passenger coach + spyglass (shapeless).
- **Mail Van**: box van + paper + red dye (shapeless).
- **Coaling Stage**: hopper, coal block, 2 planks, 2 iron ingots (`IHI / PCP`).
- **Water Tower**: cauldron, 2 planks, 4 sticks (`PCP / S S / S S`).
- **Tunnel Portal**: 5 stone bricks in an arch (`SSS / S S`).
- **Girder Bridge** (x4): 5 iron ingots (`I I / III`).
- **Bridge Pier** (x3): 3 stone bricks in a column.
- **Departure Board**: 3 iron ingots, 2 glowstone dust, comparator (`III / GCG`).
- **Turntable**: 3 rails, piston, 2 smooth stone (`RRR / SPS`).
- **Telegraph Pole** (x3): 3 logs in a column.
- **Telegraph Pole Top**: telegraph pole, stick, 4 iron nuggets (`NSN / NPN`).
- **Mile Post**: white dye, iron ingot, stick (vertical).
- **Gradient Post**: 2 iron ingots, white dye, stick (`IWI /  S `).
- **Lineside Fence** (x6): 4 smooth stone, 2 string (`SWS / SWS`).
- **Lever Frame**: 3 levers, 2 iron ingots, redstone (`LLL / IRI`).
- **Signal Box Nameboard**: 3 planks, red dye (`PPP /  D `).
- **Station Name Sign**: 2 iron ingots, a sign, blue dye (`ISI /  B `).
- **Platform Canopy** (x4): 3 wooden slabs, 2 iron ingots (`SSS / I I`).
- **Canopy Column** (x2): iron ingot, green dye, iron ingot (vertical).
- **Ticket Office Window**: sign, iron bars, glass pane (vertical).
- **Luggage Trolley**: chest, 2 planks, 2 iron nuggets (`PCP / N N`).
- **Milk Churns** (x2): iron ingot, bucket, iron ingot (vertical).
- **Railway Guide**: book + rail (shapeless).

## Building the jar

**Easiest: GitHub Actions (no setup).** The included workflow (`.github/workflows/build.yml`)
builds on every push. Open the run under the **Actions** tab and download the `iron-horse-jars`
artifact. It holds both versions (ignore the `-sources` files):

- `fabric/build/libs/iron-horse-fabric-1.5.2+1.20.1.jar` for Fabric
- `forge/build/libs/iron-horse-forge-1.5.2+1.20.1.jar` for Forge and for NeoForge 1.20.1

**Locally:** install JDK 25 and JDK 17, then run `./gradlew build` (Windows: `gradlew.bat build`). The build
tools run on Java 25; the mod and the test game use Java 17, which is what Minecraft 1.20.1 runs on.
`./gradlew :fabric:runClient` or `./gradlew :forge:runClient` launches a test game with the mod loaded.

### About the 1.20.1 version

This branch is the `1.21.1` branch moved back to Minecraft 1.20.1, which a lot of modpacks still use.
It has every block, train and feature of 1.5.0. What changed:

- **Loaders:** Fabric (Loader 0.15.6 or newer, Fabric API 0.92.0 or newer) and Forge (47.1 or newer).
  NeoForge for 1.20.1 is a copy of Forge 47.1 that still loads as "forge", so the Forge jar runs on it
  unchanged; the jar is built against Forge 47.1.3, from before the two split. The `forge/` module is
  built with ModDevGradle's legacy plugin. Forge 1.20.1 runs on Minecraft's obfuscated names, so the
  jar is remapped to them and the mixin ships with a refmap (`zacs_ironhorse.refmap.json`).
- **Java 17**, which rules out a few newer methods (`Math.clamp` became `Mth.clamp`).
- **Registering:** Forge 1.20.1 refuses vanilla's `Registry.register` for the registries it manages, so
  the shared code registers everything through `Platform.register`.
- **Blocks:** 1.20.1 has a single `use` method for right-clicks. `block/ModBlock` turns it into the newer
  `useItemOn` / `useWithoutItem` pair (`block/ItemInteractionResult` stands in for the newer type), so the
  blocks' own code is unchanged. 1.20.1's block methods are public, and `playerWillDestroy` returns nothing.
- **Items:** names and the Railway Guide's pages are NBT on 1.20.1 (`ItemCompat` hides the difference),
  and there's no `ItemStack.consume`.
- **Railway Guide recipe:** a 1.20.1 recipe can't carry a book's pages in its result, so "book + rail" is
  the mod's own recipe type (`train/GuideBookRecipe`, `zacs_ironhorse:railway_guide`). Being a special
  recipe, it doesn't show in the recipe book; the guide lists it.
- **Synced entity data** is defined on the entity itself, and the luggage trolley's slots build on
  vanilla's `RandomizableContainerBlockEntity`.
- **Networking:** no payload types on 1.20.1. The driver's keys are a plain record written to a buffer:
  Fabric API's channel on Fabric, a `SimpleChannel` on Forge. Both are optional, so a player with the mod
  can still join a server without it.
- **Saved data:** Fabric uses Fabric API's data attachments (included in Fabric API for 1.20.1). Forge has
  none, so as on the newer Forge versions the mod keeps its data in one capability on minecarts and levels;
  what belongs to a chunk is kept by its level under the chunk's position.
- **Game rule:** 1.20.1 keeps vanilla's registration method private, so Fabric uses Fabric API's game rule
  registry and Forge the method Forge opens. The rule is `zacs_ironhorse.trains_keep_chunks_loaded`.
- **Resources:** `tools/assetgen/to_1_20_1.py` converts the generated files: it makes the 1.21.1 changes,
  then gives the data folders their older plural names (`recipes`, `loot_tables`, `tags/blocks`), names
  recipe results with `item`, and turns the guide recipe into the mod's own type. Run it after the generators.
  The goods loader's floating item uses 1.20.1's item NBT (`Count:1b`). The Forge jar has a `pack.mcmeta`.
- **Moving a world** from this version to the 1.21.1 version isn't tested. From Forge to NeoForge 1.21.1
  the mod's extra data (couplings, station names, lever links, loader settings) is stored differently,
  so it won't carry over.
- **Testing:** there is no Fabric in-game test framework on 1.20.1. `.github/workflows/client.yml` runs the
  real client for both loaders instead: it opens a world with a small railway, boards an engine with the
  mouse, drives it with the keyboard and checks it pulled its coach (`tools/ci/client_test.sh`; the
  screenshots are attached to the run). The dedicated-server test runs the dev setup for both loaders,
  and `.github/workflows/release-server.yml` puts the finished jars on real servers: Fabric (newest, and
  the oldest Loader and Fabric API the mod accepts), Forge 47.1.3 and 47.4.32, and NeoForge 47.1.106.

### Project layout

- `common/` holds the whole mod: blocks, trains, textures, the guide. It is compiled against plain
  Minecraft, so it can't use anything that only one loader has.
- `fabric/` and `forge/` each hold a small layer that starts the mod on that loader and passes its
  events on to `common`. The few things the loaders do differently (saved data on chunks and carts,
  the creative tab, registering, the game rule, client-to-server messages) go through
  `common/.../platform/Platform.java`.

## Publishing on CurseForge

The page text (summary, description, changelog and form settings) is in `CURSEFORGE.md`.
Upload both jars from the latest **build** run (artifact `iron-horse-jars`) as separate files of
the same project: the Fabric one tagged **Fabric** (Fabric API is a required dependency), the
Forge one tagged **Forge** and **NeoForge**. The icon is `common/src/main/resources/assets/zacs_ironhorse/icon.png`
and the gallery images are in `docs/screenshots`.

## Automated tests

- **client test** (`.github/workflows/client.yml`, `tools/ci/client_test.sh`): the real Fabric and Forge
  clients open a world with a small railway, board an engine, drive it and take screenshots; the saved
  world must show the engine moved and pulled its coach.
- **dedicated server** (`.github/workflows/server.yml`, `tools/ci/server_test.sh`): a server for each
  loader, from the dev setup: every block and vehicle, trains running, telegraph wires and station
  signs, a train running with nobody online, and carrying on after a restart.
- **release jars on real servers** (`.github/workflows/release-server.yml`): the same scenario on
  installed servers with the finished jars: Fabric, Forge 47.1.3 and 47.4.32, and NeoForge 47.1.106.

The client and real-server tests run on every push to this branch (GitHub only offers "Run workflow"
for workflows that are on `main` too). The dedicated-server test can be started from the Actions tab.

## Regenerating the art

Every texture, block model, sound and data file is produced by the Python scripts in
`tools/assetgen` (needs Pillow and numpy, plus ffmpeg for sounds). Edit them and run:

```
cd tools/assetgen
python3 generate.py ../..
python3 expansion.py ../..
python3 run_itself.py ../.. && python3 freight.py ../.. && python3 rolling_stock.py ../..
python3 structures.py ../.. && python3 lineside.py ../.. && python3 station.py ../.. && python3 v14.py ../.. && python3 v15.py ../.. && python3 v16.py ../.. && python3 guide.py ../..
python3 sounds.py ../../common/src/main/resources/assets/zacs_ironhorse/sounds
```

On this branch, finish with `python3 to_1_20_1.py ../..` to convert the files for Minecraft 1.20.1.

`preview.py` renders block models to PNG without starting the game.

## Known limits

- Built for the default minecart physics. The "Minecart Improvements" experiment should mostly
  work but isn't tuned for.
- The crossing gate's arm and the platform bench are decorative: the arm doesn't block the road
  and you can't sit on the bench.

## Project layout

```
common/src/main/java/com/zacmods/ironhorse/
  IronHorse.java              shared start-up and event handlers
  entity/LocomotiveEntity     the engines (steam, diesel, electric): throttle, fuel, smoke, sound, HUD
  entity/PaintableMinecart    engines and coaches that take paint
  train/Paints                which dye gives which paint
  train/GuideBook             the Railway Guide, and handing it out on first join
  train/Couplings             train physics: each car follows the path of the car in front
  train/LeaderTrail           the path a car's leader has travelled
  train/TrainInteractions     coupler and fuelling right-clicks
  entity/WagonEntity          coaches, caboose, coal and log wagons (one class, several types)
  entity/FreightWagonEntity   goods wagon, container flat, box van, mail van (container carts)
  train/FreightActivity       when each wagon was last loaded or unloaded
  block/                      buffer stop, crossing signal, points lever, goods loader/unloader, water tower,
                              coaling stage, tunnel portal, girder bridge, departure board, turntable, plus shared classes for the
                              redstone-switched pieces (PoweredFacingBlock) and decorations
                              (DecorativeFacingBlock)
  mixin/AbstractMinecartMixin hooks every minecart into couplings
  network/                    driver key input, client to server
  registry/                   blocks, items, entity, sounds, data attachment
  client/IronHorseClient      renderers, cab view, key forwarding
  platform/                   the few things Fabric and Forge do differently
common/src/main/resources/                              art, data, mixin config
fabric/src/main/java/.../fabric/                        starts the mod on Fabric (fabric.mod.json)
fabric/src/gametest/                                    in-game test for newer versions (not built on 1.20.1)
forge/src/main/java/.../forge/                          starts the mod on Forge (META-INF/mods.toml)
tools/ci/                                               scripts for the client and server tests
tools/assetgen/                                         scripts that generate the art and data
common/src/main/resources/assets/zacs_ironhorse/             models, textures, sounds, lang
common/src/main/resources/data/                         recipes, loot tables, tags
```

All textures, models and sounds are original and were generated procedurally for this mod.

## Ideas for later versions

- Longer vehicles with their own entity models instead of minecart-sized bodies.
- Signals that automatically block-protect a section of track.
- Sitting on platform benches; a lowered crossing gate that actually blocks the road.
- Chunk loading while a train is running.
