# Anfrage an das HA-Server-Projekt: Angaben für die App „Unser Auto“

Stand: 2026-12-19. Erstellt im Projekt „Unser Auto“ (Android-App, Repo `slbeaupain-droid/Unser_Auto`).

## Worum es geht

Die Android-App „Unser Auto“ steuert das Auto (Opel Grandland) ausschließlich über die **REST-API dieses Home Assistant**. Einen eigenen Server oder eine direkte Verbindung zu Stellantis hat sie nicht. Unterwegs erreicht das Handy HA nur über WireGuard. Die Stellantis-Integration bleibt, wie sie ist. Die App nutzt nur deren vorhandene Entitäten.

Bitte die Fragen unten beantworten und die Antwort als Markdown zurückgeben.

## Wichtig: keine Geheimnisse in der Antwort

Die Antwort wird in ein anderes Projekt kopiert. Deshalb gehört **nicht** hinein:

- Tokens, Passwörter, Inhalte von `.storage/` (insbesondere `stellantis_vehicles/*_otp.pickle`)
- Fahrgestellnummer (VIN) und Kunden-ID. Falls sie in einer `entity_id` oder einem Attribut vorkommen, durch `<VIN>` bzw. `<CUSTOMER_ID>` ersetzen.
- GPS-Koordinaten und Adressen. Bei `device_tracker` nur die `entity_id` nennen, keinen Zustand und keine Attribute.

## Fragen

### 1. Erreichbarkeit

1. Unter welcher Adresse erreicht ein Handy HA, wenn WireGuard aktiv ist? Anzugeben sind Protokoll (http/https), IP oder Hostname und Port, z. B. `http://192.168.178.20:8123`.
2. Deckt die WireGuard-Konfiguration fürs Handy (`AllowedIPs`) diese Adresse ab?
3. Ist im Heimnetz HTTPS eingerichtet? Falls ja: mit welchem Zertifikat (Let's Encrypt, selbst signiert, ...)?
4. Welche HA-Version läuft, und welche Version der Integration `stellantis_vehicles`? (Erwartet: 2026.12.1.)

### 2. Entitäten des Autos

Bitte alle Entitäten der Integration `stellantis_vehicles` als Tabelle auflisten:

| entity_id | Domain | Anzeigename | aktueller Zustand (Beispiel) | Einheit | wichtige Attribute (ohne VIN/GPS) |
|---|---|---|---|---|---|

Für die App sind diese besonders wichtig. Bitte für jede angeben, welche Entität dazu passt, oder „gibt es nicht“:

| Zweck in der App | Erwartete Art von Entität |
|---|---|
| Akkustand in % | Sensor |
| Reichweite in km | Sensor |
| Verriegelt / offen | Sensor oder Binary Sensor |
| Innentemperatur | Sensor (falls vorhanden) |
| Ladekabel eingesteckt / lädt | Sensor oder Binary Sensor |
| Klimatisierung läuft / Restzeit | Sensor |
| Klimatisierung starten / stoppen | `button.*preconditioning_start` / `button.*preconditioning_stop` |
| Verriegeln / Entriegeln | `button.*doors_lock` / `button.*doors_unlock` |
| Ladegrenze 80 % ein / aus | `button.*charge_limit_on` / `button.*charge_limit_off`, und der Sensor, der den aktuellen Stand zeigt |
| Ladegrenze (HA-seitig) | `switch.*battery_charging_limit` / `number.*battery_charging_limit` (falls vorhanden) |
| Licht | `button.*lights` |
| Zeitpunkt der letzten Aktualisierung | Sensor oder Attribut |
| Status des letzten Befehls | Sensor (falls vorhanden) |

### 3. Eigener Benutzer für die App

Simon möchte einen **eigenen HA-Benutzer für die App, ohne Admin-Rechte**.

1. Bitte prüfen: Darf ein Benutzer ohne Admin-Rechte in dieser HA-Version über die REST-API
   - Zustände lesen (`GET /api/states/<entity_id>`) und
   - Buttons drücken (`POST /api/services/button/press`)?
2. Bitte beschreiben, wie Simon den Benutzer anlegt (Name z. B. „Auto-App“, Anmelden erlaubt, kein Administrator). **Noch keinen Token erstellen.** Pro Handy entsteht später ein eigener Langzeit-Token, damit sich jedes Handy einzeln sperren lässt.
3. Gibt es eine Möglichkeit, diesem Benutzer nur die Auto-Entitäten zu zeigen? Falls HA das nicht kann, reicht ein kurzer Hinweis.

### 4. Zeitpläne für die Klimatisierung (nur Vorschlag, noch nichts umsetzen)

Die App soll Zeitpläne verwalten, z. B. „Mo bis Fr 7:15 Uhr“ und „Sa/So 9:30 Uhr“, jeweils ein-/ausschaltbar. Die Integration kann die Zeitprogramme im Fahrzeug nicht ändern, deshalb soll HA zur eingestellten Zeit `preconditioning_start` drücken.

Bitte einen Vorschlag machen, wie das in HA am einfachsten und robustesten geht. Zum Beispiel:

- Helfer pro Zeitplan: `input_boolean` (an/aus), `input_datetime` (nur Uhrzeit), Wochentage als `input_select` bzw. mehrere `input_boolean`, oder ein anderer Weg
- eine einzige Automation, die alle Zeitpläne auswertet

Die App würde diese Helfer über die REST-API lesen und setzen. Bitte auch angeben, ob ein Benutzer ohne Admin-Rechte Helfer setzen darf (`input_boolean.turn_on`, `input_datetime.set_datetime`).

## Format der Antwort

Eine Markdown-Datei mit den Abschnitten 1 bis 4 und den Tabellen oben, ohne Geheimnisse (siehe oben).
