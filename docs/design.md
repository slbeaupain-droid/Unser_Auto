# Design

**Status:** von Simon am 2026-12-19 freigegeben.
**Entwurf:** [Fahrzeug-App Entwurf](https://claude.ai/artifact/XmDVvPMFxwaP13u4bG4dnm) (privat; vier Bildschirme: Start, Klimatisieren mit Zeitplänen, Entriegeln bestätigen, Fehler „keine Verbindung“)

## Grundsätze

- Zielgruppe: Menschen, die sich nicht mit Home Assistant oder Technik beschäftigen wollen.
- Wenige, große Kacheln: Klimatisieren, Entriegeln/Verriegeln, Laden bis 80 %, Licht. Keine Hupe, keine untere Navigationsleiste.
- Jede Kachel zeigt die Aktion, die gerade sinnvoll ist, und ihren Zustand: bereit, läuft, bestätigt, fehlgeschlagen.
- **Entriegeln** nur mit Rückfrage. **Verriegeln** ohne Rückfrage.
- Fehlermeldungen sagen, was los ist und was man tun kann (z. B. „Prüfe, ob in der WireGuard-App die Verbindung eingeschaltet ist“).
- Der Fahrzeugname ist frei wählbar. Standard ist „Unser Auto“. Keine Marken- oder Modellnamen.

## Farben (Dark Mode)

| Rolle | Wert |
|---|---|
| Hintergrund | `#0F1113` |
| Fläche | `#181B1E` |
| Fläche erhöht / Chips | `#202428` |
| Rahmen | `#2A2F34` |
| Rahmen stark | `#3A4046` |
| Text | `#ECEFF1` |
| Text gedämpft | `#A3ABB2` |
| Text deaktiviert | `#7D868D` |
| Akzent (nur Primäraktionen, aktive Zustände) | `#4CB3C2` |
| Text auf Akzent | `#0B1A1D` |
| Status OK | `#74C98B` |
| Status Fehler | `#EF8177` |
| Fehlerfläche / -rahmen | `#2A1C1B` / `#5A3431` |
| Akkubalken (neutral, kein Akzent) | `#C9D0D5` |

Der Light Mode soll gleichwertig sein. Seine Werte legen wir beim Bau der Oberfläche fest und zeigen sie Simon vorher.

## Typografie und Symbole

- Schrift: **Inter** (SIL Open Font License 1.1), als variable Schrift eingebunden.
- Große Zahlen: Akku 64 sp, Reichweite 28 sp. Titel 24 sp, Kachel-Titel 17 sp, Nebentext 13 sp.
- Symbole: **Material Symbols Outlined**, Strichstärke 300, 24 px (Apache-2.0), als Vector Drawables im Projekt.
- Ecken: Karten 20 dp, Listen 16 dp, Buttons 14 dp, Chips 10 dp.
