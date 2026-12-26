# CurseForge page: Iron Horse

## Form

| Field | Value |
|---|---|
| Project name | Iron Horse |
| Class | Mods |
| Main category | Player Transport |
| Additional categories | Technology, Redstone |
| Logo | `docs/curseforge-logo.png` (512×512) |
| License | MIT |
| Distribution | Allow |
| Game version | 26.4 (the 26.3 build is a separate file, from the `26.3` branch) |
| Mod loader | Fabric for the Fabric file, NeoForge for the NeoForge file (two files on one project) |
| Java | 25 |
| Environment | Client and Server (both needed) |
| Relations | Fabric file: Fabric API, Required Dependency. NeoForge file: none |
| Gallery | the images in `docs/screenshots` |

## Summary

Drivable steam, diesel and electric trains on vanilla rails: coupled coaches and freight, signals and signal boxes, stations, telegraph lines and trains that run themselves.

## Description (switch the editor to Markdown)

```markdown
By **ZacMods**

Rails have always been there. Now there's something to run on them.

**Iron Horse** adds real trains to ordinary rails: engines you drive, coaches and wagons you couple behind them, and the signals, stations and lineside pieces to build a working railway. Every new player gets an **Iron Horse Railway Guide** book the first time they join, so you can start straight away.

## Engines
- **Steam Locomotive**: burns coal, smokes and chuffs faster as it speeds up, and whistles.
- **Diesel Shunter**: burns anything a furnace does, quick off the mark, with a two-tone horn.
- **Electric Locomotive**: no fuel; it charges on switched-on powered rails and throws sparks from its pantograph. The fastest of the three.

Sit in the cab and drive: **W** and **S** step the throttle through 5 forward and 3 reverse notches, **Space** sounds the whistle or horn. The cab shows your speed and the next station, and the headlamp comes on after dark. Mobs on the line are thrown aside instead of stopping your train.

## Rolling stock
- **Passenger Coach, Dining Car, Sleeping Car, Observation Car** and **Caboose**: all rideable, by you, villagers who wander aboard, and your pets.
- **Coal Wagon** and **Log Wagon**, with their loads on show.
- **Open Goods Wagon, Container Flat, Box Van** and **Mail Van**: they hold goods, and the load shows as they fill.
- **Train Coupler**: links any minecarts into a train, vanilla chest and hopper carts included. Cars follow the engine round curves, pulled or pushed.
- **Paint**: right-click any engine or coach with a dye to repaint it; a water bucket washes it off.

## A railway that runs itself
- Right-click an engine with a **clock** and it runs on its own: it stops at stations, waits at red signals, and reverses at the end of the line. It keeps working the line while you are far away (game rule `zacs_ironhorse:trains_keep_chunks_loaded`, on by default). On a dedicated server, set `pause-when-empty-seconds=0` in server.properties if trains should keep running with nobody online; otherwise Minecraft pauses the whole server a minute after the last player leaves.
- **Goods Loader** and **Goods Unloader** fill and empty wagons from chests. Automatic trains wait until the work is done.
- **Coaling Stage** and **Water Tower** fuel and water engines that stop beside them.

## Signals, stations and structures
- **Railway Signal**: trains stop at red and go on green. **Points Lever** switches junctions.
- **Station Stop Board**, **Whistle Post**, **Buffer Stop**, **Crossing Signal** and **Crossing Gate**.
- **Departure Board**: shows when the next train is due, when it's in and when it's gone. Comparators can read it.
- **Turntable**: turns an engine round, or onto a line at right angles.
- **Tunnel Portal**, **Girder Bridge** and **Bridge Pier**.
- **Platform Edge**, **Platform Lamp**, **Platform Bench** and **Station Clock**.
- **Station Name Sign**: a three-block enamel running-in board. Rename it in an anvil, or click it with a name tag, and it shows your station's name.
- **Platform Canopy** that joins up into one long roof with a dagger-board valance, on cast-iron **Canopy Columns**.
- **Ticket Office Window**: hand it a piece of paper and get a ticket to the nearest station.
- **Luggage Trolley** (holds 9 stacks) and **Milk Churns** (up to 4 in a spot).

## Lineside and signal boxes
- **Telegraph Poles**: stack them, cap them with a pole top, and the wires string themselves from pole to pole.
- **Mile Post** and **Gradient Post**: click to set the number, or the gradient each way.
- **Lineside Fence**: concrete posts and wire that keep mobs off the line.
- **Lever Frame**: link each of its four levers to a signal or points lever up to 64 blocks away, then work the whole station from the signal box. No redstone to run.
- **Signal Box Nameboard** for the front of your box.

Every recipe is listed in the Railway Guide. Lost it? A book and a rail make another.

## Requirements
- **Fabric:** Fabric Loader and [Fabric API](https://www.curseforge.com/minecraft/mc-mods/fabric-api)
- **NeoForge:** NeoForge for 26.4 (nothing else needed)
- Java 25
- Install on both the client and the server.
```

## Changelog

### 1.5.2
- Fixed: automatic trains running backwards slowed down for good after a reload. Trains already saved that way get their speed back.
- Fixed: a train saved while stopping at a station could stop there twice, or run into the buffer stop.
- Fixed: on a double track, goods loaders, unloaders, coaling stages and water towers no longer work trains on the other line.
- Fixed: clicking a chest, barrel or hopper onto the top or back of a loader now places it, instead of setting the loader's filter.
- Fixed: pistons can no longer push goods loaders and unloaders (they lost their settings).
- Fixed: breaking a group of milk churns drops every churn.

### 1.5.1 for Forge
- Fixed: station names, lever frame links and goods loader settings are now saved with the world. Before, Forge forgot them whenever the world was closed. Anything lost that way has to be set once more. Trains and their couplings weren't affected.

### 1.5.0
- Villagers and pets ride in coaches and the caboose. A villager who walks into an empty coach gets in; a tame pet follows you aboard when you're riding the train; right-click an empty coach while leading an animal and it gets in (you get the lead back). Sneak-right-click the coach to let it off.
- Station stop boards set their own wait: right-click one with an empty hand to choose 5, 8, 10, 15, 20, 30, 45 or 60 seconds for automatic trains. Existing boards keep 8 seconds.
- The driver's display now shows the speed in mph and the next station ahead, or the station you're at.
- The first three times you board an engine, a line in chat reminds you of the controls, with your own key bindings.
- Headlamps: at night and in tunnels, an engine in use lights its headlamp. Diesels and electrics light whichever end is leading.
- Railway Guide: updated Driving, Rolling stock, Running itself and Stations pages.

### 1.4.0 for NeoForge
- The first NeoForge version, with everything in 1.4.0 (below). Same blocks, trains and features as the Fabric version.

### 1.4.0
- Hills: an engine with the throttle open now keeps its speed climbing a slope, instead of slowing to a crawl after a block or two.
- Loading runs: an automatic train with more goods wagons than chutes edges forward one wagon at a time, so one loader can fill a whole train.
- Goods loaders and unloaders can be set to one item: right-click with the item (it shows above the gantry); right-click with an empty hand to move everything again.
- Sneak-click a loader to make trains wait until the wagon is full (an unloader: until it is empty).
- The Coal Wagon is now a real tender with 9 slots. The engine in front takes fuel from it, and a coaling stage can fill it.
- Fixed: an engine no longer burns the cargo of a goods wagon coupled behind it.
- Fixed: a station stop board only stops trains on the track beside it, not on the next track. Sneak-click it to make it one-way.
- An automatic train that runs out of fuel stops keeping chunks loaded, and nearby departure boards show LATE.
- Long trains: the far end of a long automatic train is kept loaded too.
- Railway Guide: new Loading trains chapter and updated pages.

### 1.3.0 for Minecraft 26.4
- The first version for Minecraft 26.4, with everything in 1.3.0 for 26.3 (below). Same blocks, trains and saves.

### 1.3.0
- Trains running automatically now keep the chunks round them loaded, so they carry on working the line while you are far away, and pick up again after the world is reloaded.
- To turn it off: /gamerule zacs_ironhorse:trains_keep_chunks_loaded false
- Railway Guide: a line about this in Running itself.

### 1.2.0
- New: Station Name Sign. A three-block board that shows the name you give it in an anvil or with a name tag.
- New: Platform Canopy and Canopy Column. Canopy squares join into one roof, with a valance round the open edges.
- New: Ticket Office Window. Swap a piece of paper for a ticket to the nearest station.
- New: Luggage Trolley, which holds 9 stacks.
- New: Milk Churns, up to 4 in a spot.
- Railway Guide: new Station dressing chapter and recipes.
- Worlds from earlier versions carry over unchanged.

### 1.1.0
- New: Telegraph Pole and Telegraph Pole Top. Wires string themselves to the next pole along the line, up to 12 blocks away.
- New: Mile Post and Gradient Post. Click to change the number or the gradient.
- New: Lineside Fence.
- New: Lever Frame. Link its levers to railway signals and points levers with the Train Coupler and work them from the signal box.
- New: Signal Box Nameboard.
- Railway signals can now be cleared by a lever frame as well as by redstone.
- Railway Guide: new Lineside and Signal box chapters and recipes.
- Worlds from 1.0.0 carry over unchanged.

### 1.0.0
Initial release.
