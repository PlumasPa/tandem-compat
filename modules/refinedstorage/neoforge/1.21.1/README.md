# Tandem Compat — Refined Storage v2 (NeoForge 1.21.1)

Adapter module for **Refined Storage v2 2.0.x** (ATM10 5.4 ships `refinedstorage-neoforge-2.0.0`).
Target range `[2.0,2.1)`. Refined Storage 1.x (1.20.1) is a different API and must not load this
module.

## Build

Put the compile-only jar in `libs/` (git-ignored):

```
libs/refinedstorage-neoforge-2.0.0.jar
```

Then:

```bash
./gradlew :modules:refinedstorage:neoforge:1.21.1:build
```

Output: `build/libs/tandem-compat-refinedstorage-neoforge-1.21.1-0.1.0.jar`.

## Controls

| Control id | Kind | Meaning |
| --- | --- | --- |
| `refinedstorage.grid.active` | indicator | grid active state |
| `refinedstorage.grid.resources` | indicator | resource type count + total amount |
| `refinedstorage.grid.autocraftable` | indicator | autocraftable output count |
| `refinedstorage.grid.craft` | text | start autocrafting: `item`, `amount` |
| `refinedstorage.grid.sort_type` | dropdown | `QUANTITY`, `NAME`, `ID`, `LAST_MODIFIED` |
| `refinedstorage.grid.sort_direction` | dropdown | `ASCENDING`, `DESCENDING` |
| `refinedstorage.grid.view_type` | dropdown | `ALL`, `AUTOCRAFTABLE`, `NON_AUTOCRAFTABLE` |
| `refinedstorage.grid.synchronize` | toggle | search synchronisation |
| `refinedstorage.grid.resource_type` | dropdown | `item`, `fluid` |
| `refinedstorage.storage.insert_priority` | text | insert priority |
| `refinedstorage.storage.extract_priority` | text | extract priority |
| `refinedstorage.storage.access_mode` | dropdown | `INSERT_EXTRACT` / `INSERT` / `EXTRACT` |
| `refinedstorage.storage.filter_mode` | dropdown | `ALLOW` / `BLOCK` |
| `refinedstorage.storage.void_excess` | toggle | void excess |
| `refinedstorage.storage.stored` / `.capacity` | indicator | storage block amounts |
| `refinedstorage.storage.filter.<n>` | text | storage / external storage filter |
| `refinedstorage.importer.filter.<n>` | text | importer filter |
| `refinedstorage.exporter.filter.<n>` | text | exporter filter |
| `refinedstorage.interface.filter.<n>` | text | interface filter |

`grid.craft` is destructive: it starts a real autocrafting task and consumes network resources.

## Limits

- Grid display settings and all filters require the matching RS menu to be open. The public block
  entity API exposes no filter reader, so a closed menu returns `MENU_NOT_OPEN` rather than
  guessing.
- Autocrafter priority is package-private in RS 2.0.0; it is not exposed. Storage/external storage
  priority is supported through the public `StorageConfiguration` node API.
- No NBT write, no client packet, no `Screen` click, no target/API classes bundled.

Build-verified only; in-game smoke testing is pending.
