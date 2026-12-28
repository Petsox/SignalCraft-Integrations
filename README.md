# SignalCraft-Integrations

This mod is an addon for [SignalCraft](https://github.com/Petsox) integrating it with other Minecraft mods. It requires SignalCraft to be installed, and adds extra blocks that let SignalCraft's signalling equipment communicate with the redstone/computer mods below. Each integration is only registered if the corresponding mod is detected, so this addon works fine even if you only have some of the supported mods installed.

You can get it on [CurseForge](https://www.curseforge.com/minecraft/mc-mods/signalcraft-integration)

## Supported mods

- **[ProjectRed](https://www.curseforge.com/minecraft/mc-mods/projectred)** (Integration) — bundled-cable redstone controllers:
  - Bundled Controller
  - Bundled Universal Controller
  - Bundled Advanced Controller
  - Bundled Crossing Controller
  - Bundled Receiver
- **[OpenComputers](https://www.curseforge.com/minecraft/mc-mods/opencomputers)** — computer-driven digital controllers:
  - Digital Controller
  - Digital Universal Controller
  - Digital Crossing Controller
  - Digital Detector (track circuits)

## Digital Detector

Track circuits for a computer, the same as those of the relay interlocking desk (RZZ AŽD 71) in SignalCraft. The block takes a station file of the [ORMS Layout Generator](https://petsox.github.io/ORMS-Layout-Generator-Web-Edition/) (Export Lua → station for the detector), finds the track sections in the world by the switches, signals and crossings connected to it or to the digital controllers on the same network, and tells the computer which of them are occupied. It sets no routes and no signals, that is up to the program (e.g. [ORMS](https://github.com/Petsox/Open-Rail-Management-System)).

1. Open its window with the wrench, paste the station and find the track circuits. Circuits can also be made and edited with the track circuit tool.
2. Name it with the Signal Renamer (ORMS looks for `Detectors`) and connect it to the computer.

Component `signalcraft_detector`:

| Method | Returns |
| --- | --- |
| `getControllerName()` | name of the block |
| `isOccupied(circuit)` | `true` / `false`, `nil` for an unknown circuit |
| `getStates()` | `{name = occupied}` of all circuits and zones |
| `getOccupied()` | list of the occupied ones |
| `getSwitches()` | `{name = activated}`, the real position of the connected switches |
| `getCircuitNames()` | `{name = label}` |
| `getStationName()` | id and name of the station, `nil` without one |
| `loadStation(json)` | `true`, or `false` and a list of errors |
| `scan()` | number of sections found and a list of problems `{kind, name}` |

Names of circuits: the id of a track section (`k1`), `V:` + switch, `P:` + crossing, `N:` + signal (a train right behind it), `X:` + crossing + `|` + section. Signals sent to the computer: `track_circuit` (address, name, occupied), `switch_position` (address, name, activated), `track_circuits_changed` (address).

## Requirements

- Minecraft 1.12.2
- Minecraft Forge
- [SignalCraft](https://github.com/Petsox) 1.12.2-1.5 or newer (required)
- ProjectRed and/or OpenComputers (optional, enables the respective integration)

---

# SignalCraft-Integrations (Česky)

Tento mod je doplněk (addon) pro [SignalCraft](https://github.com/Petsox), který jej propojuje s dalšími mody pro Minecraft. Vyžaduje nainstalovaný SignalCraft a přidává bloky, díky nimž může návěstní technika ze SignalCraftu komunikovat s níže uvedenými redstonovými/počítačovými mody. Každá integrace se zaregistruje pouze tehdy, pokud je odpovídající mod nalezen, takže tento doplněk funguje i v případě, že máte nainstalovaný jen některý z podporovaných modů.

## Podporované mody

- **[ProjectRed](https://www.curseforge.com/minecraft/mc-mods/projectred)** (Integration) — řadiče pro svazkované (bundled) redstonové kabely:
  - Bundled Controller
  - Bundled Universal Controller
  - Bundled Advanced Controller
  - Bundled Crossing Controller
  - Bundled Receiver
- **[OpenComputers](https://www.curseforge.com/minecraft/mc-mods/opencomputers)** — digitální řadiče ovládané počítačem:
  - Digital Controller
  - Digital Universal Controller
  - Digital Crossing Controller
  - Digitální detektor (kolejové obvody)

## Digitální detektor

Kolejové obvody pro počítač, stejné jako u ovládacího stolu RZZ AŽD 71 v SignalCraftu. Blok dostane soubor stanice z [ORMS Layout Generatoru](https://petsox.github.io/ORMS-Layout-Generator-Web-Edition/) (Export Lua → Stanice pro detektor), podle výhybek, návěstidel a přejezdů připojených k němu nebo k digitálním řadičům na stejné síti najde ve světě kolejové úseky a hlásí počítači, které jsou obsazené. Cesty ani návěsti sám nestaví, to dělá program (např. [ORMS](https://github.com/Petsox/Open-Rail-Management-System)).

1. Klíčem otevřete jeho okno, vložte stanici a vyhledejte kolejové obvody. Obvody jde vytvořit a upravit i nástrojem na kolejové obvody.
2. Pojmenujte ho přejmenovávačem (Signal Renamer; ORMS hledá `Detectors`) a připojte k počítači.

Komponenta `signalcraft_detector`:

| Metoda | Vrací |
| --- | --- |
| `getControllerName()` | jméno bloku |
| `isOccupied(obvod)` | `true` / `false`, `nil` pro neznámý obvod |
| `getStates()` | `{jméno = obsazen}` všech obvodů a zón |
| `getOccupied()` | seznam obsazených |
| `getSwitches()` | `{jméno = přestavena}`, skutečná poloha připojených výhybek |
| `getCircuitNames()` | `{jméno = popis}` |
| `getStationName()` | id a název stanice, bez stanice `nil` |
| `loadStation(json)` | `true`, nebo `false` a seznam chyb |
| `scan()` | počet nalezených úseků a seznam problémů `{druh, jméno}` |

Jména obvodů: id kolejového úseku (`k1`), `V:` + výhybka, `P:` + přejezd, `N:` + návěstidlo (vlak těsně za ním), `X:` + přejezd + `|` + úsek. Signály do počítače: `track_circuit` (adresa, jméno, obsazen), `switch_position` (adresa, jméno, přestavena), `track_circuits_changed` (adresa).

## Požadavky

- Minecraft 1.12.2
- Minecraft Forge
- [SignalCraft](https://github.com/Petsox) 1.12.2-1.5 nebo novější (povinné)
- ProjectRed a/nebo OpenComputers (volitelné, zapíná příslušnou integraci)

---

## Building (1.12.2 branch)

- Run Gradle with JDK 17 or newer (`JAVA_HOME`); the mod itself is compiled with a Java 8 toolchain.
- Put SignalCraft's dev jar (`SignalCraft-<version>-dev.jar` from its `build/libs`, version set by `signalcraft_version` in `gradle.properties`) into `lib/`.
- `./gradlew build` builds the mod; `./gradlew runClient` starts a client with ProjectRed and OpenComputers loaded.
- `./gradlew runClient -Psmoketest` places every block in a flat world, saves screenshots of them and of the editors to `run/screenshots`, and quits.
