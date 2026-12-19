# Lizenzen der Referenzprojekte

Stand: 2026-12-19 (geprüft über die GitHub-API und die LICENSE-Dateien der Repos)

| Projekt | Lizenz | Letzte Aktivität | Rolle für uns |
|---|---|---|---|
| [andreadegiovine/homeassistant-stellantis-vehicles](https://github.com/andreadegiovine/homeassistant-stellantis-vehicles) | MIT | 2026-12-17 | Hauptquelle zum Verstehen des Auth-Ablaufs; läuft bereits bei Simon |
| [flobz/psa_car_controller](https://github.com/flobz/psa_car_controller) | GPL-3.0 | 2026-11-07 | Nur Zweitquelle, siehe Konsequenzen |

## Auffälligkeiten

- Die MIT-Lizenz der HA-Integration nennt keinen Rechteinhaber (`Copyright (c) 2023`). Falls wir etwas übernehmen, nennen wir das Repo und dessen Autor als Quelle.
- Beide Projekte enthalten oder laden möglicherweise Werte der offiziellen App (Client-ID/Secret, Zertifikate). Deren Lizenz ist unabhängig von der Code-Lizenz und wird in `docs/legal-questions.md` behandelt, nicht hier.

## Wichtiger Befund: GPL-Code in der MIT-Integration

Ich habe das OTP-Modul der Integration (`client/psa/otp/`, Commit `da6f1e8`) mit `psa_car_controller/psa/otp/` verglichen (Commit `c50a5c8`). Gezählt sind abweichende Zeilen im Diff, Leerzeilen nicht mitgerechnet:

| Datei | Abweichende Zeilen im Diff |
|---|---|
| `tokenizer.py` | 0 von 28 |
| `load.py` | 2 von 180 |
| `oaep.py` | 19 von 85 |
| `otp.py` | 83 von 350 |

Das OTP-Modul ist also offensichtlich aus dem GPL-3.0-Projekt übernommen. Die MIT-Lizenz der Integration deckt diesen Teil nicht ab. **Für die OTP-Logik müssen wir von GPL-3.0 ausgehen, egal aus welchem der beiden Repos wir sie lesen.**

## Konsequenzen für die Projektlizenz (R4)

- **Nur aus der MIT-Integration lernen bzw. übernehmen:** Lizenz frei wählbar (MIT, Apache-2.0, GPL-3.0 ...). Übernommene Teile brauchen den MIT-Hinweis in `THIRD_PARTY_LICENSES.md`.
- **Irgendetwas aus `psa_car_controller` übernehmen** (Code, auch umgeschriebene Logik nahe am Original): GPL-3.0 ist Pflicht.
- Reines Beschreiben eines Ablaufs in eigenen Worten (`docs/api-flow.md`) ist keine Übernahme von Code.

## Empfehlung

Die OTP-Aktivierung ist Kern der App, und ihre einzige bekannte Beschreibung stammt aus GPL-Code. Eine saubere Neuentwicklung nach dem Clean-Room-Prinzip ist mit unseren Mitteln kaum belegbar. Deshalb empfehle ich **GPL-3.0 für dieses Projekt**. Das passt zu F-Droid und zu R4, und wir können die Quelle offen nennen statt um sie herumzuarbeiten. Übernommene Logik bekommt dann Quelle und Lizenz im Kommentar und in `THIRD_PARTY_LICENSES.md`.

Entscheidung zur Projektlizenz: **GPL-3.0, von Simon am 2026-12-19 entschieden.**
