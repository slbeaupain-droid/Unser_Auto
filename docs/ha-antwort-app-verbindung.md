# Antwort des HA-Server-Projekts (paulmini): Angaben für die App „Unser Auto“

Stand: 2026-12-19. Antwort auf `ha-anfrage-app-verbindung.md`. Geprüft direkt am HA-Server: Konfiguration, Entitäts-Registry, letzte Zustände aus der Recorder-Datenbank und Quellcode von HA 2026.12.2.

Ohne Geheimnisse: Fahrgestellnummer und Kunden-ID sind durch `<VIN>` bzw. `<CUSTOMER_ID>` ersetzt. Es gibt keine Tokens, keine Inhalte aus `.storage/` und keine GPS-Daten.

---

## 1. Erreichbarkeit

| Frage | Antwort |
|---|---|
| Adresse von HA | **`http://192.168.188.142:8123`** (Heimnetz `192.168.188.0/24`, Server „paulmini“, HA im Docker-Container mit `network_mode: host`) |
| Hostname | Ein lokaler Hostname ist nicht eingerichtet. Die IP verwenden. In HA sind `internal_url` und `external_url` nicht gesetzt. |
| WireGuard | **Läuft nicht auf dem HA-Server.** Auf paulmini gibt es kein WireGuard-Interface und kein `/etc/wireguard`. Vermutlich ist es auf dem Router (FRITZ!Box) eingerichtet. Das ließ sich vom Server aus nicht prüfen. **Simon muss in der WireGuard-Konfiguration des Handys nachsehen**, ob `AllowedIPs` das Netz `192.168.188.0/24` oder mindestens `192.168.188.142/32` enthält. Bei einer FRITZ!Box-Verbindung ist das normalerweise der Fall. |
| HTTPS im Heimnetz | **Nein.** Es gibt keinen `http:`-Block mit `ssl_certificate` und keinen Reverse Proxy. HA spricht nur unverschlüsseltes HTTP. Unterwegs verschlüsselt WireGuard die Verbindung. Die Android-App braucht deshalb eine Ausnahme für Klartext-Verkehr (`network_security_config` mit `cleartextTrafficPermitted` für `192.168.188.142`). |
| HA-Version | **2026.12.2** (seit 2026-12-18) |
| `stellantis_vehicles` | **2026.12.1** (seit 2026-12-19, manuell installiert ohne HACS) |

---

## 2. Entitäten des Autos

Integration `stellantis_vehicles`, Gerät „Grandland electric“. Alle `entity_id`s beginnen mit dem Kürzel der VIN in Kleinbuchstaben, hier `<VIN>`. Ausnahme ist `switch.grandland_electric_average_speed_correction`.

Hinweise:
- Fast alle Entitäten haben das Attribut **`Zuletzt aktualisiert`** (genau so geschrieben, mit Leerzeichen, ISO-Zeitstempel in UTC). Das ist der Zeitpunkt der Daten im Auto, nicht der HA-Abruf.
- Ein `button.*` hat als Zustand den Zeitpunkt des letzten Drückens, oder `unknown`. `unavailable` heißt: Der Knopf ist gerade nicht nutzbar.
- Die Zustände sind Beispiele vom 2026-12-19.

### Alle Entitäten

| entity_id | Domain | Anzeigename | Zustand (Beispiel) | Einheit | wichtige Attribute |
|---|---|---|---|---|---|
| `binary_sensor.<VIN>_alarm` | binary_sensor | Alarm | on | | device_class running, on = Alarmanlage aktiv |
| `binary_sensor.<VIN>_batterie_ladt` | binary_sensor | Batterie lädt | off | | |
| `binary_sensor.<VIN>_battery_charging_limit_80` | binary_sensor | Battery charging limit 80% | on | | on = Ladegrenze 80 % im Auto aktiv |
| `binary_sensor.<VIN>_befehl_ausstehend` | binary_sensor | Befehl ausstehend | off | | on = Befehl gesendet, Antwort von Stellantis steht noch aus |
| `binary_sensor.<VIN>_beifahrer_sicherheitsgurt` | binary_sensor | Beifahrer-Sicherheitsgurt | on | | |
| `binary_sensor.<VIN>_beifahrertur` | binary_sensor | Beifahrertür | off | | on = offen |
| `binary_sensor.<VIN>_fahrer_sicherheitsgurt` | binary_sensor | Fahrer-Sicherheitsgurt | on | | |
| `binary_sensor.<VIN>_fahrertur` | binary_sensor | Fahrertür | off | | on = offen |
| `binary_sensor.<VIN>_fahrzeug_aus_der_entfernung_bedienen` | binary_sensor | Fahrzeug aus der Entfernung bedienen | on | | on = Fernbefehle in HA eingerichtet |
| `binary_sensor.<VIN>_hintere_tur_links` | binary_sensor | Hintere Tür links | off | | |
| `binary_sensor.<VIN>_hintere_tur_rechts` | binary_sensor | Hintere Tür rechts | off | | |
| `binary_sensor.<VIN>_in_bewegung` | binary_sensor | In Bewegung | off | | |
| `binary_sensor.<VIN>_kofferraum` | binary_sensor | Kofferraum | off | | |
| `binary_sensor.<VIN>_ladekabel_angeschlossen` | binary_sensor | Ladekabel angeschlossen | off | | |
| `binary_sensor.<VIN>_motor` | binary_sensor | Motor | off | | |
| `binary_sensor.<VIN>_privatsphare` | binary_sensor | Privatsphäre | off | | |
| `binary_sensor.<VIN>_tagesfahrlicht` | binary_sensor | Tagesfahrlicht | on | | |
| `binary_sensor.<VIN>_turen` | binary_sensor | Türen | off | | **device_class lock: off = verriegelt, on = entriegelt** |
| `binary_sensor.<VIN>_vorklimatisierung` | binary_sensor | Vorklimatisierung | off | | device_class power, on = läuft |
| `button.<VIN>_aufwecken` | button | Aufwecken | unknown | | |
| `button.<VIN>_charge_limit_80_off` | button | Charge limit 80% off | Zeitstempel | | |
| `button.<VIN>_charge_limit_80_on` | button | Charge limit 80% on | Zeitstempel | | |
| `button.<VIN>_fahrzeug_laden_starten` | button | Fahrzeug laden starten | unavailable | | nur verfügbar, wenn das Ladekabel steckt |
| `button.<VIN>_fahrzeug_laden_stoppen` | button | Fahrzeug laden stoppen | unavailable | | nur verfügbar, wenn das Ladekabel steckt |
| `button.<VIN>_hupe` | button | Hupe | unknown | | |
| `button.<VIN>_standlicht` | button | Standlicht | unknown | | „Licht“ |
| `button.<VIN>_turen_entriegeln` | button | Türen entriegeln | Zeitstempel | | |
| `button.<VIN>_turen_verriegeln` | button | Türen verriegeln | Zeitstempel | | |
| `button.<VIN>_vorklimatisierung_starten` | button | Vorklimatisierung starten | Zeitstempel | | nur verfügbar ab etwa 20 % Akku |
| `button.<VIN>_vorklimatisierung_stoppen` | button | Vorklimatisierung stoppen | unknown | | |
| `device_tracker.<VIN>_fahrzeug` | device_tracker | Fahrzeug | (nicht angegeben) | | |
| `number.<VIN>_aktualisierungsintervall` | number | Aktualisierungsintervall | 60 | s | Abruf-Intervall der Integration |
| `number.<VIN>_batterieladelimit` | number | Batterieladelimit | unavailable | % | HA-seitige Ladegrenze, nur beim Laden verfügbar |
| `sensor.<VIN>_batterie` | sensor | Batterie | 40 | % | |
| `sensor.<VIN>_batterie_laderate` | sensor | Batterie Laderate | 0 | km/h | |
| `sensor.<VIN>_batterie_ladetyp` | sensor | Batterie Ladetyp | no | | |
| `sensor.<VIN>_batterie_ladezeit_ende` | sensor | Batterie Ladezeit-Ende | unavailable | | nur beim Laden |
| `sensor.<VIN>_batterie_soh_kapazitat` | sensor | Batterie-SOH (Kapazität) | 92 | % | |
| `sensor.<VIN>_batterie_soh_widerstand` | sensor | Batterie-SOH (Widerstand) | 100 | % | |
| `sensor.<VIN>_batteriekapazitat` | sensor | Batteriekapazität | 74.1 | kWh | |
| `sensor.<VIN>_batterierestwert` | sensor | Batterierestwert | 25.19 | kWh | |
| `sensor.<VIN>_befehlsstatus` | sensor | Befehlsstatus | „Türen entriegeln: Fehlgeschlagen“ | | Freitext „<Befehl>: <Ergebnis>“ |
| `sensor.<VIN>_fahrverhalten` | sensor | Fahrverhalten | normal | | |
| `sensor.<VIN>_geschwindigkeit` | sensor | Geschwindigkeit | 0.0 | km/h | |
| `sensor.<VIN>_kilometer` | sensor | Kilometer | 21200.5 | km | Kilometerstand |
| `sensor.<VIN>_kilometer_bis_zur_nachsten_wartung` | sensor | Kilometer bis zur nächsten Wartung | 15540 | km | |
| `sensor.<VIN>_letzte_fahrt` | sensor | Letzte Fahrt | 1.3 | km | duration, start_mileage, avg_speed, max_speed, electric_consumption |
| `sensor.<VIN>_letzte_ladung` | sensor | Letzte Ladung | Zeitstempel | | |
| `sensor.<VIN>_reichweite` | sensor | Reichweite | 124 | km | |
| `sensor.<VIN>_service_batterie` | sensor | Service-Batterie | 89.0 | % | 12-V-Batterie |
| `sensor.<VIN>_tage_bis_zur_nachsten_wartung` | sensor | Tage bis zur nächsten Wartung | 506 | d | |
| `sensor.<VIN>_temperatur` | sensor | Temperatur | 8.5 | °C | **Außentemperatur**, Quelle `environment.air.temp` |
| `sensor.<VIN>_typ` | sensor | Typ | electric | | |
| `switch.grandland_electric_average_speed_correction` | switch | Average speed correction | on | | Einstellung der Integration |
| `switch.<VIN>_abrp_sync` | switch | ABRP Sync | unavailable | | nicht genutzt |
| `switch.<VIN>_batterieladelimit` | switch | Batterieladelimit | unavailable | | HA-seitige Ladegrenze, nur beim Laden verfügbar |
| `switch.<VIN>_korrektur_der_batteriewerte` | switch | Korrektur der Batteriewerte | off | | Einstellung der Integration |
| `text.<VIN>_abrp_token` | text | ABRP Token | (nicht angegeben) | | Geheimnis, von der App nicht nutzen |
| `time.<VIN>_start_des_batterieladevorgangs` | time | Start des Batterieladevorgangs | 00:00:00 | | |

### Zuordnung für die App

Die Entitäts-Namen sind **deutsch**. Die englischen Muster aus der Anfrage (`doors_lock`, `preconditioning_start` …) gibt es so nicht.

| Zweck in der App | Entität |
|---|---|
| Akkustand in % | `sensor.<VIN>_batterie` |
| Reichweite in km | `sensor.<VIN>_reichweite` |
| Verriegelt / offen | `binary_sensor.<VIN>_turen`: **off = verriegelt**, on = entriegelt. Einzelne Türen und Kofferraum über die eigenen Binary Sensoren (on = offen). |
| Innentemperatur | **gibt es nicht.** `sensor.<VIN>_temperatur` ist die Außentemperatur. |
| Ladekabel eingesteckt / lädt | `binary_sensor.<VIN>_ladekabel_angeschlossen` / `binary_sensor.<VIN>_batterie_ladt`. Ende der Ladung: `sensor.<VIN>_batterie_ladezeit_ende` (nur beim Laden). |
| Klimatisierung läuft / Restzeit | läuft: `binary_sensor.<VIN>_vorklimatisierung` (on = läuft). **Eine Restzeit gibt es nicht.** |
| Klimatisierung starten / stoppen | `button.<VIN>_vorklimatisierung_starten` / `button.<VIN>_vorklimatisierung_stoppen`. Der Start-Knopf ist unter etwa 20 % Akku `unavailable`. |
| Verriegeln / Entriegeln | `button.<VIN>_turen_verriegeln` / `button.<VIN>_turen_entriegeln` |
| Ladegrenze 80 % ein / aus | `button.<VIN>_charge_limit_80_on` / `button.<VIN>_charge_limit_80_off`, aktueller Stand: `binary_sensor.<VIN>_battery_charging_limit_80` |
| Ladegrenze (HA-seitig) | `switch.<VIN>_batterieladelimit` + `number.<VIN>_batterieladelimit` (%). Beide sind nur bei eingestecktem Kabel verfügbar, sonst `unavailable`. |
| Licht | `button.<VIN>_standlicht`. Zusätzlich gibt es `button.<VIN>_hupe`. |
| Zeitpunkt der letzten Aktualisierung | Attribut `Zuletzt aktualisiert` der jeweiligen Entität, z. B. von `sensor.<VIN>_batterie` (Daten-Zeitpunkt im Auto, UTC) |
| Status des letzten Befehls | `sensor.<VIN>_befehlsstatus` (Text „<Befehl>: <Ergebnis>“, z. B. „Abgeschlossen“ / „Fehlgeschlagen“) + `binary_sensor.<VIN>_befehl_ausstehend` (on = wartet auf Antwort) |

Ob die Fernbefehle überhaupt nutzbar sind, zeigen zwei Dinge:
- `binary_sensor.<VIN>_fahrzeug_aus_der_entfernung_bedienen` steht auf on.
- Die Knöpfe sind nicht `unavailable`. Sind die Fernbefehle gesperrt, wird u. a. `button.<VIN>_turen_verriegeln` `unavailable`. Darauf reagiert in HA schon die Warnung `warnung_opel_fernbefehle`.

---

## 3. Eigener Benutzer für die App

### 3.1 Was darf ein Benutzer ohne Admin-Rechte über die REST-API?

Geprüft im Quellcode von HA 2026.12.2 (`homeassistant/components/api/__init__.py`):

| Aufruf | Ohne Admin erlaubt? |
|---|---|
| `GET /api/states/<entity_id>` | **Ja.** Es wird nur die Leseberechtigung für die Entität geprüft, und normale Benutzer haben sie für alle Entitäten. |
| `GET /api/states` | **Ja.** Liefert alle Entitäten, für die der Benutzer Leserechte hat, also alle. |
| `POST /api/services/button/press` | **Ja.** Der Endpunkt hat keine Admin-Pflicht. `button.press` ist ein Entitäts-Dienst, für den die Steuerberechtigung gilt, und normale Benutzer haben sie für alle Entitäten. |
| `POST /api/services/input_boolean/turn_on` / `…/turn_off`, `POST /api/services/input_datetime/set_datetime`, `POST /api/services/input_text/set_value`, `POST /api/services/script/turn_on` | **Ja**, aus demselben Grund |
| `POST /api/states/<entity_id>` (Zustand setzen), `POST /api/template`, `GET /api/error_log`, `POST /api/events/…`, `GET /api/stream` | **Nein**, nur für Admins. Die App braucht sie nicht. |

Ein Langzeit-Token erbt die Rechte seines Benutzers. Ein Token des Benutzers „Auto-App“ hat also genau diese Rechte.

### 3.2 Benutzer anlegen (Simon, in der HA-Oberfläche)

1. **Einstellungen → Personen → Benutzer** (Reiter oben; die Erweiterte Ansicht im eigenen Profil muss dafür an sein) → **Benutzer hinzufügen**.
2. Diese Angaben eintragen:
   - Anzeigename **„Auto-App“**
   - Benutzername z. B. `auto-app`
   - ein langes Zufallspasswort, das nur in Simons Passwortmanager liegt
3. **„Kann sich anmelden“: an**, **„Administrator“: aus**. „Nur lokal anmelden“ kann an bleiben, solange das Handy HA nur über WireGuard erreicht.
4. Speichern. **Noch keinen Token erstellen.**

Später pro Handy einen Token anlegen:
1. Als „Auto-App“ im Browser anmelden.
2. **Profil → Sicherheit → Langlebige Zugriffstoken → Token erstellen** (Name z. B. „Handy Simon“).
3. Gesperrt wird ein Handy, indem man genau diesen Token dort wieder löscht.

### 3.3 Nur die Auto-Entitäten zeigen?

**Nein, das kann HA nicht.** Intern gibt es zwar ein Berechtigungssystem pro Entität. Es lässt sich aber weder in der Oberfläche noch per YAML für eigene Benutzer oder Gruppen einstellen. Jeder Nicht-Admin kann also alle Entitäten lesen und steuern, z. B. auch Licht oder Wallbox.

Was sich einschränken lässt:
- Dashboards kann man pro Benutzer ausblenden. Das betrifft aber nur die Oberfläche, nicht die API.
- Für die App heißt das: nur die Auto-Entitäten ansprechen und die Tokens sorgfältig verwalten.

---

## 4. Zeitpläne für die Klimatisierung

**Wichtig: Das gibt es in HA bereits.** Seit November läuft das Paket `packages/vorklimatisierung.yaml` mit Zeitplänen für die Vorklimatisierung. Im Dashboard „Zuhause“ gibt es dafür die Unterseite „Zeitpläne“.

Vorschlag: **Die App nutzt diese vorhandenen Helfer**, statt neue anzulegen. So gibt es nur eine Wahrheit, egal ob in der App oder im HA-Dashboard eingestellt wird.

### Aufbau (4 feste Plätze, n = 1 … 4)

| Helfer | Bedeutung |
|---|---|
| `input_boolean.vorklima_<n>_angelegt` | Platz belegt (on) oder frei (off) |
| `input_boolean.vorklima_<n>_aktiv` | Zeitplan eingeschaltet |
| `input_boolean.vorklima_<n>_einmalig` | nur einmal ausführen, danach schaltet sich `…_aktiv` selbst aus |
| `input_boolean.vorklima_<n>_mo` … `_di`, `_mi`, `_do`, `_fr`, `_sa`, `_so` | Wochentage |
| `input_datetime.vorklima_<n>_abfahrt` | **Abfahrtszeit** (nur Uhrzeit, `HH:MM:SS`) |
| `input_text.vorklima_<n>_name` | Bezeichnung, maximal 30 Zeichen |
| `sensor.grandland_nachste_vorklimatisierung` | Text mit dem nächsten geplanten Start, gut für die Anzeige |
| `script.vorklima_neuer_zeitplan` | belegt den nächsten freien Platz mit Standardwerten |
| `script.vorklima_zeitplan_entfernen` | Feld `nummer` (1–4): Platz wieder freigeben |

**Ablauf:** Eine einzige Automation `automation.grandland_vorklimatisierung_nach_zeitplan` (id `vorklima_zeitplaene`) prüft alle Plätze. Sie drückt **30 Minuten vor der Abfahrtszeit** `button.<VIN>_vorklimatisierung_starten`. Das passiert nur, wenn der Platz belegt und aktiv ist und der Wochentag der Abfahrt angehakt ist. Danach kommt eine Mitteilung aufs Handy. Ist der Knopf nicht verfügbar, z. B. wegen gesperrter Fernbefehle oder zu wenig Akku, kommt stattdessen eine Warnung.

**Wichtig für die App:** Gespeichert wird die **Abfahrtszeit, nicht die Startzeit.** „Mo–Fr 7:15“ bedeutet also: Abfahrt 7:15, die Vorklimatisierung startet um 6:45. Soll die App die Startzeit anzeigen, muss sie 30 Minuten abziehen.

### Beispiel „Mo bis Fr 7:15 Uhr“ über die REST-API

1. Den ersten Platz suchen, bei dem `input_boolean.vorklima_<n>_angelegt` off ist. Alternativ `script.vorklima_neuer_zeitplan` aufrufen und danach nachsehen, welcher Platz on geworden ist.
2. Den Platz befüllen:
   - `input_text/set_value` → `vorklima_<n>_name` = „Arbeit“
   - `input_datetime/set_datetime` → `vorklima_<n>_abfahrt`, `{"time": "07:15:00"}`
   - `input_boolean/turn_on` → `_mo` … `_fr`
   - `input_boolean/turn_off` → `_sa`, `_so`, `_einmalig`
   - `input_boolean/turn_on` → `_angelegt` und `_aktiv`
3. Ein- und ausschalten geht später nur über `vorklima_<n>_aktiv`.

**Rechte:** Ein Benutzer ohne Admin darf `input_boolean.turn_on/turn_off`, `input_datetime.set_datetime`, `input_text.set_value` und `script.turn_on` aufrufen (siehe 3.1).

### Mögliche Erweiterungen (noch nicht umgesetzt, nur bei Bedarf)

- Mehr als 4 Plätze: Das ist eine Konstante im Generator-Skript des HA-Projekts.
- Vorlaufzeit pro Zeitplan statt fest 30 Minuten: ginge mit einem zusätzlichen `input_number` pro Platz.
- Ein Skript „Zeitplan anlegen“ mit allen Feldern auf einmal, damit die App nur einen Aufruf braucht. Das wäre in HA schnell gebaut, wenn gewünscht.

### Was die App beachten sollte

- Stellantis lehnt bei zu vielen Befehlen ab. Die Integration begrenzt OTP-Abrufe auf etwa 6 pro Tag. Die App sollte Befehle nur auf Knopfdruck senden, nie automatisch wiederholen, und **nicht** `button.<VIN>_aufwecken` zum Aktualisieren benutzen.
- Nach einem Befehl auf `binary_sensor.<VIN>_befehl_ausstehend` → off warten. Dann `sensor.<VIN>_befehlsstatus` auslesen.
- Der Zustand kommt im Takt von `number.<VIN>_aktualisierungsintervall` (60 s). Häufiger abzufragen bringt nichts. Ein Abruf alle 30–60 Sekunden reicht, solange die App offen ist.
