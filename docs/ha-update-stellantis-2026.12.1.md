# Update der HA-Integration „Stellantis Vehicles“ auf 2026.12.1

Stand: 2026-12-19. Erstellt im Projekt „Grandland Remote“ zur Abstimmung mit dem Claude-Code-Projekt auf dem HA-Server (paulmini).

## Kurzfassung

- **Installiert:** `stellantis_vehicles` 2026.10.3 (über HACS)
- **Empfohlen:** 2026.12.1 (erschienen am 2026-12-15, aktuell stabile Version)
- **Grund:** Version 2026.12.1 behebt sehr wahrscheinlich genau das Problem, dass regelmäßig SMS-Code und PIN neu eingegeben werden müssen.

## Das Problem

Die Fernbefehle (Klima, Laden, Verriegeln) fallen regelmäßig aus. Danach verlangt die Integration einen kompletten Neu-Login:

1. Bei Opel im Browser anmelden.
2. In den Browser-Entwicklertools schnell den OAuth-Code aus dem Redirect (`mymopsdk://oauth2redirect/...?code=...`) kopieren.
3. In HA einfügen und unter Zeitdruck SMS-Code und App-PIN eingeben, bevor alles verfällt.

Der Login lief immer im manuellen Modus. Das Passwort ging nie über den externen „Remote“-Dienst der Integration (onrender.com).

## Die Ursache

Die Integration arbeitet mit zwei Token-Paaren:

- **OAuth-Token:** zum Lesen des Status.
- **MQTT-Token:** für die Befehle.

Für das MQTT-Token wurde bei der Ersteinrichtung mit SMS-Code und PIN einmalig ein Software-OTP-Generator aktiviert. Sein Zustand liegt lokal unter `.storage/stellantis_vehicles/<customer_id>_otp.pickle`. Mit diesem Generator kann die Integration **ohne SMS** neue MQTT-Tokens holen.

Stellantis widerruft den MQTT-Refresh-Token aber manchmal deutlich früher als erwartet (beobachtet: nach etwa 35 Stunden statt 3 bis 7 Tagen).

- **Bis 2026.11.x:** Wurde dieser Refresh-Token abgelehnt, hat die Integration die Fernbefehle abgeschaltet und den Neu-Login verlangt, obwohl der lokale OTP-Generator noch funktioniert hätte.
- **Ab 2026.12.1:** Sie versucht zuerst, mit dem lokalen OTP-Generator ein neues Token-Paar zu holen. Erst wenn auch das scheitert, verlangt sie einen Neu-Login.

## Relevante Änderungen seit 2026.10.3

Aus den Release-Notes auf GitHub (`andreadegiovine/homeassistant-stellantis-vehicles`):

| Version | Änderung | Bedeutung für uns |
|---|---|---|
| 2026.12.1 | Try the OTP before reauth when the MQTT refresh token is rejected | **Hauptgrund für das Update** |
| 2026.12.1 | Fix PSA OAuth authorization-code exchange | Fehler beim Login mit dem kopierten Code behoben |
| 2026.12.1 | Keep commands pending until Stellantis sends its final answer | Saubererer Befehlsstatus |
| 2026.12.1 | Send MQTT command req_date in UTC | Befehle trugen vorher eine um 1 bis 2 Stunden falsche Zeit |
| 2026.11.1 | Load OTP files saved before the PSA client moved to client/psa | Der vorhandene OTP-Zustand wird nach dem Update weiter gefunden |
| 2026.11.1 | Fix pycryptodome 4.x compatibility | Verträglichkeit mit neueren Abhängigkeiten |

In 2026.11.1 wurde der Code intern umgebaut (der PSA-Client liegt jetzt unter `client/psa/`). Laut Release-Notes werden alte OTP-Dateien weiter geladen.

## Vorgehen auf dem HA-Server

1. **Backup** anlegen: Einstellungen, dann System, dann Backups. Wichtig ist vor allem `.storage/stellantis_vehicles/`.
2. In HACS „Stellantis Vehicles“ auf **2026.12.1** aktualisieren.
3. Home Assistant **neu starten**.
4. Prüfen: Die Integration lädt ohne Fehler, und ein harmloser Befehl (z. B. Licht) funktioniert.
5. **1 bis 2 Wochen beobachten.**

## Woran man erkennt, dass der Fix greift

- Es ist kein Neu-Login mehr nötig, oder deutlich seltener.
- Im HA-Log kann gelegentlich diese **Warnung** auftauchen:
  `MQTT refresh token rejected before its expected expiry, requesting new MQTT tokens with an OTP code`
  Das ist gewollt: Opel hat den Token widerrufen, und die Integration hat sich selbst geholfen.
- Ein Hinweis auf ein echtes Problem wäre stattdessen: `MQTT authentication error. To enable remote commands again please reconfigure the integration`

## Was dabei zu beachten ist

- Die Datei `<customer_id>_otp.pickle` ist das wichtigste Geheimnis der Installation: Damit kann man Befehle an das Auto erzeugen. Sie bleibt nur auf dem Server, kommt nicht in Git, wird nicht ins Log geschrieben und nicht geteilt.
- Logs, die an andere gehen (z. B. in GitHub-Issues), vorher auf Tokens, VIN und Codes prüfen.
- Die Integration selbst begrenzt OTP-Abrufe auf etwa 6 pro Tag. Ein häufiger Neustart von HA kann dieses Kontingent belasten.
- Weiter den Login-Modus „manuell“ nutzen, nicht „Remote“. Beim Remote-Modus gehen E-Mail und Passwort an einen externen Server.

## Wie es danach weitergeht

Läuft die Integration nach dem Update stabil, ist Phase 1 des Grandland-Remote-Projekts zum großen Teil erledigt. Offen bleiben:

- Der Zugriff von unterwegs (WireGuard dauerhaft aktiv)
- Eine einfache Bedienung für Familienmitglieder (Widget/Dashboard, später eine eigene App, die über HA steuert)
