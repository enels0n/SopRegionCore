# SopRegionCore

`SopRegionCore` is a fuel-driven WorldGuard region core plugin.

Players place a core block, fill its fuel tank, and start it. Once started, the core creates and maintains a WorldGuard region around itself. If fuel runs out, the region gradually shrinks back to nothing.

## Features

- Region cores with configurable radius per core type
- WorldGuard-backed regions
- Fuel support for:
  - vanilla materials
  - `SopItemsCreator:item_id`
- Visual core states with:
  - vanilla blocks
  - `SopCustomBlocks:id`
- Real-time fuel consumption
- Gradual startup and shutdown
- Core-owned member list
- Overlap checks against:
  - active foreign cores
  - static WorldGuard regions
- Per-core physical protection:
  - explosions
  - TNT
  - creepers
  - pistons
  - burning

## Dependencies

- `SopLib`
- `WorldGuard`
- `WorldEdit`

Optional:

- `SopCustomBlocks`
- `SopItemsCreator`

## Commands

- `/src give <player> <type> [amount]`
- `/src trust <player>`
- `/src untrust <player>`
- `/src list`
- `/src reload`

## Permissions

- `sopregioncore.use`
- `sopregioncore.admin`
- `sopregioncore.bypass.access`
- `sopregioncore.bypass.limit`
- `sopregioncore.limit.<number>`
- `sopregioncore.overlap.*`
- `sopregioncore.overlap.<region-id>`

## Config outline

```yml
ownership:
  startup-mode: "placer_only" # placer_only | anyone

breaking:
  mode: "owner_when_active" # never | inactive_only | owner_when_active | access_always

overlap:
  allowed-region-ids: []

core-types:
  basic:
    radius: 16
    startup-seconds: 10
    shutdown-seconds: 600

    place-item:
      material: HEART_OF_THE_SEA
      model-data: 1001
      name: "&bBasic Region Core"

    visuals:
      inactive: "LIGHT_GRAY_WOOL"
      starting: "YELLOW_WOOL"
      active: "LIME_WOOL"
      fuel_depleted: "RED_WOOL"
      shrinking: "BLACK_WOOL"

    core-protection:
      explosions: true
      tnt: true
      creeper: true
      pistons: true
      burn: true

    flags:
      block-break: deny
      block-place: deny
      use: deny
      chest-access: deny
      pvp: deny

fuels:
  coal:
    item: "COAL"
    burn-seconds: 300
  canister_small:
    item: "SopItemsCreator:canister_small"
    burn-seconds: 1800
```

## Visual formats

Each core state visual can be either:

- a normal Bukkit material:
  - `LIME_WOOL`
- a `SopCustomBlocks` id:
  - `SopCustomBlocks:basic_core_active`

## API

Use [`SopRegionCoreApi`](src/main/java/net/enelson/sopregioncore/api/SopRegionCoreApi.java) from other plugins:

```java
RegionCore core = SopRegionCoreApi.findCore(block.getLocation());
RegionCoreManager manager = SopRegionCoreApi.getManager();
Map<String, CoreType> coreTypes = SopRegionCoreApi.getCoreTypes();
```

## Events

`SopRegionCore` exposes Bukkit events for integrations such as battle pass plugins:

- `RegionCorePlaceEvent`
- `RegionCoreStartEvent`
- `RegionCoreStateChangeEvent`
- `RegionCoreStopEvent`
- `RegionCoreMemberAddEvent`
- `RegionCoreMemberRemoveEvent`

`RegionCoreStopEvent` reasons:

- `BROKEN`
- `FUEL_DEPLETED`
- `RELOAD`

## Notes

- Regions are created when a core is started, not when it is placed.
- Overlap with special regions can be allowed by config or by permission.
- If a core fully shrinks to zero, its WorldGuard region is removed.
