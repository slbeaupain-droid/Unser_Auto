# API-Ablauf (Stellantis Connected Car, Marke Opel)

Stand: 2026-12-19. Quelle: `andreadegiovine/homeassistant-stellantis-vehicles` (MIT), Commit `da6f1e8`, Ordner `custom_components/stellantis_vehicles/client/psa/`.
Hier steht nur, was im Code dieser Integration nachvollziehbar ist. Das ist eine Beschreibung in eigenen Worten, kein übernommener Code. Annahmen der Integration sind als solche markiert. Offene Punkte stehen am Ende.

**Nicht in diesem Dokument und nie im Repo:** Client-ID, Client-Secret, die inWebo-Access-ID und der Standard-Token aus `otp/load.py`. In der Integration liegen diese Werte als Konstanten bzw. in `configs.json`. Wir verweisen nur darauf.

---

## Überblick

Es gibt zwei getrennte Anmeldungen mit je eigenem Token-Paar:

| | OAuth-Token | MQTT-Token |
|---|---|---|
| Wofür | Lesen: Fahrzeugliste, Status, Fahrten, Rechte | Schreiben: Remote-Befehle über MQTT |
| Wie man es bekommt | Browser-Login (E-Mail + Passwort) | Einmal SMS-Code + PIN, danach ein lokal erzeugter OTP-Code |
| Erneuerung | Refresh-Token | Refresh-Token oder neuer OTP-Code |

```
Browser-Login ──> Auth-Code ──> OAuth-Token (Access + Refresh)
                                   │
                                   ├──> REST: Fahrzeuge, Status
                                   │
                                   └──> SMS anfordern ──> SMS-Code + PIN ──> OTP-Generator aktivieren
                                                                               │
                                                     OTP-Code (lokal) ──> MQTT-Token (Access + Refresh)
                                                                               │
                                                                               └──> MQTT: Befehle, Antworten, Events
```

## Markenkonfiguration Opel

Die Integration hat je Marke einen Satz fester Werte, bei Opel:

| Wert | Inhalt |
|---|---|
| Identity-Provider | `https://idpcvs.opel.com` |
| Realm | `clientsB2COpel` |
| Redirect-Schema | `mymopsdk` (das URL-Schema der offiziellen App) |
| Client-ID / Client-Secret | je Land; bei Opel gibt es 39 Länder, darunter DE. **Nicht übernommen.** |
| Locale | je Land, z. B. `de-DE` |

API-Basis für alle Marken: `https://api.groupe-psa.com`.

## 1. Login (OAuth 2.0, Authorization Code)

1. Die Login-Seite wird im Browser geöffnet:
   `{idp}/am/oauth2/authorize` mit `client_id`, `response_type=code`, `redirect_uri={schema}://oauth2redirect/{culture}`, `scope=openid profile email`, `locale`.
2. Nach dem Login leitet der Identity-Provider auf `mymopsdk://oauth2redirect/...?code=...` weiter. In diesem Redirect steckt der Auth-Code.
3. Die Integration bekommt den Code auf eine von zwei Arten:
   - **Manuell:** Der Nutzer öffnet den Link selbst, liest den Redirect in den Browser-Entwicklertools ab und fügt den Code ein.
   - **Remote:** E-Mail und Passwort gehen an einen externen Dienst (`homeassistant-stellantis-vehicles-worker.onrender.com`). Dieser führt den Login aus und gibt den Code zurück.
     **Für uns ausgeschlossen (R1):** Das Passwort würde das Gerät verlassen.
4. Der Code wird gegen Tokens getauscht: `POST {idp}/am/oauth2/access_token`, Form-Body mit `grant_type=authorization_code`, `code` und `redirect_uri`, Header `Authorization: Basic base64(client_id:client_secret)`.
5. Die Antwort enthält `access_token`, `refresh_token`, `expires_in` (Sekunden) und gegebenenfalls `id_token`.

## 2. OAuth-Token erneuern

- Gleicher Endpunkt mit `grant_type=refresh_token` und `refresh_token`, gleicher Basic-Header.
- Die Integration erneuert 5 Minuten vor Ablauf. Bei HTTP 401 erneuert sie einmal sofort und wiederholt dann die Anfrage.
- **Der Refresh-Token rotiert.** Jede Erneuerung liefert einen neuen, der alte wird ungültig. Zwei gleichzeitige Erneuerungen mit demselben Token gehen deshalb schief. Die Integration verhindert das mit einer Sperre (Lock). Für uns heißt das: Der Refresh darf nur an einer Stelle laufen, also im WorkManager oder im Vordergrund, aber nicht in beiden gleichzeitig.
- Lehnt der Server den Refresh-Token ab (`invalid_grant`), ist ein neuer Login nötig.
- Eigenes Limit der Integration: höchstens 6 Refreshes in 30 Minuten. Bei vorübergehenden Fehlern versucht sie es erneut nach 1, 2, 5, 10 und 15 Minuten.

## 3. REST-Aufrufe (nur OAuth-Token)

Für alle Aufrufe gelten die Header `Authorization: Bearer {access_token}` und `x-introspect-realm: clientsB2COpel`, dazu die Query-Parameter `client_id` und `locale`.

| Zweck | Methode und Pfad |
|---|---|
| Kunde und verknüpfte Fahrzeuge (liefert `customer`-ID) | `GET /applications/cvs/v4/mauv/car-associations` (Header zusätzlich `x-transaction-id`, `Accept: application/hal+json`) |
| Fahrzeugliste | `GET /connectedcar/v4/user/vehicles` |
| Fahrzeugstatus | `GET /connectedcar/v4/user/vehicles/{vehicle_id}/status` |
| Fahrten | `GET /connectedcar/v4/user/vehicles/{vehicle_id}/trips` |
| Gebuchte Dienste des Fahrzeugs | `GET /applications/cvs/v4/rights/vehicle/{vin}` |

Das Format der Statusantwort ist hier noch nicht beschrieben. Das ist eine offene Frage (F5).

## 4. OTP-Aktivierung (einmalig, SMS + PIN)

Voraussetzung ist ein gültiges OAuth-Token.

1. Kunden-ID holen (car-associations, siehe oben).
2. SMS anfordern: `POST /applications/cvs/v4/mobile/smsCode`. Stellantis schickt daraufhin einen Code per SMS.
3. Mit SMS-Code und PIN wird ein **Software-OTP-Generator** aktiviert. Dahinter steht der Dienst inWebo unter `https://otp.mpsa.com/iwws/MAC`. Die Integration bildet dabei das Verhalten eines Android-Geräts nach:
   - `ActionSetup` im Modus `activate` mit dem SMS-Code. Der Server antwortet mit öffentlichen RSA-Schlüsseln.
   - `ActionFinalize`: Dabei werden PIN und ein aus PIN und Geräte-Seriennummer abgeleiteter Schlüssel RSA-OAEP-verschlüsselt (SHA-256) übertragen, dazu Challenge-Antworten aus SHA-256-Hashes.
   - Gegebenenfalls ein weiterer Schritt (`ms`-Modus), um ein Geheimnis zu hinterlegen, das lokal AES-verschlüsselt gespeichert wird.
4. Danach liegt lokal ein **Generator-Zustand** (Schlüssel, Zähler, Geräte-ID). Die Integration speichert ihn als Pickle-Datei. Dieser Zustand ist das wichtigste Geheimnis überhaupt, denn wer ihn hat, kann Befehle erzeugen.

## 5. OTP-Code erzeugen und MQTT-Token holen

- Ein OTP-Code entsteht **ohne SMS**: Der Generator holt sich eine Challenge (`ActionSetup`/`ActionFinalize` im Modus `otp`) und berechnet daraus lokal den Code. Grundlage ist ein SHA-256-Hash, das Ergebnis ist ein Base-36-String. Der Zustand ändert sich dabei und muss danach wieder gespeichert werden.
- **Annahme der Integration:** Der Server erlaubt höchstens etwa 6 OTP-Codes in 24 Stunden. Die Integration begrenzt sich selbst auf diesen Wert.
- MQTT-Token holen: `POST /connectedcar/v4/virtualkey/remoteaccess/token` mit JSON `{"grant_type": "password", "password": <OTP-Code>}` und denselben Headern wie bei der SMS-Anfrage.
- Erneuern: derselbe Endpunkt mit `{"grant_type": "refresh_token", "refresh_token": ...}`.
- **Beobachtungen der Integration:** Der MQTT-Refresh-Token hält „vermutlich 7 Tage“. Die Integration rechnet vorsichtig mit 3 Tagen und holt danach per OTP ein neues Paar. Stellantis hat den Token schon nach etwa 35 Stunden widerrufen. Dann hilft ein neuer OTP-Code, eine neue SMS ist nicht nötig.
- Erneuerung 3 Minuten vor Ablauf des Access-Tokens. Bei Fehlern versucht sie es erneut nach 1, 2, 5, 10 und 15 Minuten.

**Das bedeutet für das Kernproblem aus Abschnitt 1 des Projektplans:** Ist die OTP-Aktivierung einmal gelungen, muss man SMS und PIN nur dann neu eingeben, wenn der Generator-Zustand verloren geht oder ungültig wird. Gründe dafür sind im Code nicht dokumentiert, siehe F3.

## 6. Remote-Befehle (MQTT)

- Broker: `mwa.mpsa.com:8885`, TLS, MQTT 3.1.1, Keep-Alive 120 s, QoS 0, clean session.
- Login: Benutzername ist die feste Zeichenkette `IMA_OAUTH_ACCESS_TOKEN`, Passwort ist der MQTT-Access-Token.
- Abonnieren:
  - Antworten: `psa/RemoteServices/to/cid/{customer_id}/#`
  - Fahrzeug-Events (optional): `psa/RemoteServices/events/MPHRTServices/{vin}`
- Senden an `psa/RemoteServices/from/cid/{customer_id}{dienst}`. Der Inhalt ist JSON mit `access_token` (MQTT), `customer_id`, `correlation_id` (frei gewählte eindeutige ID), `req_date` (UTC im Format `YYYY-MM-DDTHH:MM:SSZ`, unbedingt UTC), `vin` und `req_parameters`.

| Aktion | Dienst | `req_parameters` (Struktur) |
|---|---|---|
| Vorklimatisierung start/stop | `/ThermalPrecond` | `asap` (an/aus) plus die vier bestehenden Zeitprogramme. Diese müssen mitgeschickt werden, sonst werden sie wohl überschrieben (Annahme). |
| Verriegeln/Entriegeln | `/Doors` | `action` |
| Hupe | `/Horn` | Anzahl, `action` |
| Licht | `/Lights` | Dauer, `action` |
| Laden sofort/verzögert | `/VehCharge` | Startzeit, `type` |
| Fahrzeug wecken / Status anfordern | `/VehCharge/state` | `action` |

### Antworten

Die Antwort kommt auf dem Antwort-Topic mit derselben `correlation_id`. Maßgeblich ist das Feld `return_code` bzw. `process_code`:

| Code | Bedeutung laut Integration | Für unsere Zustände |
|---|---|---|
| `0` | Erfolg | bestätigt, danach Status neu laden |
| `901` | Fahrzeug schläft, wird geweckt | läuft |
| `400` | meist abgelaufener MQTT-Token; mit dem Grund `...no.matching.service.key` heißt es „Dienst nicht gebucht“ | einmal mit neuem Token wiederholen, sonst fehlgeschlagen |
| `113`, `300`, `500` | Fehler | fehlgeschlagen |

`resp_data` enthält bei Fehlern den genauen Grund. Für `/ThermalPrecond` sind das zum Beispiel: Fahrzeug läuft gerade, Klimatisierung läuft schon, Kommunikationsproblem, Stopp ohne laufende Klimatisierung.

### Drosselung (R3)

Die Integration sendet höchstens 6 Weckbefehle in 20 Minuten und blockiert neue Befehle, solange einer noch offen ist. Einige Dienste melden selbst „warten vor erneutem Senden“.

## Was für unsere App daraus folgt

1. **Login:** Die Remote-Variante scheidet aus (R1). Bleibt ein Login im Custom Tab. Den Redirect bekommen wir aber nur, wenn unsere App das Schema `mymopsdk` registriert, also das Schema der offiziellen App. Das kollidiert mit einer installierten myOpel-App und berührt R5. Siehe F1.
2. **Geheimnisse im Keystore:** OAuth-Refresh-Token, MQTT-Refresh-Token und der komplette OTP-Generator-Zustand. Die PIN wird nur bei der Aktivierung gebraucht und muss danach nicht gespeichert werden. Das stimmt nur, solange die Annahme hinter F3 gilt.
3. **Hintergrund:** Ein einziger Ort für den Token-Refresh, weil die Refresh-Tokens rotieren. Für MQTT reicht eine kurzlebige Verbindung pro Befehl, eine Dauerverbindung ist nicht nötig.
4. **Zustände der Kacheln:** Die Codes `901`, `0` und Fehler passen direkt auf „läuft“, „bestätigt“ und „fehlgeschlagen“.
5. **Kryptografie:** RSA-OAEP mit SHA-256, AES-ECB und SHA-256 gehen mit der Android-Plattform (JCA), eine Bibliothek ist nicht nötig. MQTT: Ein eigener Minimal-Client ist aufwendig. Eine Bibliothek wie Eclipse Paho (EPL-2.0/EDL) müsste gegen R3/R4 geprüft werden.

## Offene Fragen

- **F1 – Redirect-Schema:** Dürfen wir `mymopsdk://` abfangen? Gibt es eine andere Redirect-URI, die der Identity-Provider akzeptiert? (Recht und Technik)
- **F2 – OTP-Nachbildung:** Die Integration bildet einen inWebo-Software-Token nach und gibt sich als Android-Emulator aus. Ist das noch Interoperabilität, oder umgeht es eine Schutzmaßnahme (R5)? Siehe `legal-questions.md`.
- **F3 – Lebensdauer des OTP-Generators:** Wann wird er ungültig (PIN-Änderung, Anmeldung in der offiziellen App, Zeitablauf)? Davon hängt ab, ob SMS und PIN wirklich nur einmal nötig sind.
- **F4 – Gültigkeitsdauer der Tokens:** `expires_in` liefert der Server. Konkrete Werte für Opel DE sind im Code nicht dokumentiert, die 3 bzw. 7 Tage für MQTT sind Beobachtungen.
- **F5 – Statusformat:** Felder für Akku, Reichweite, Verriegelung, Innentemperatur und Ladestecker sind noch nicht dokumentiert. Nächster Schritt: das Mapping in `coordinator.py`/`base.py` lesen.
- **F6 – Server-Zertifikat MQTT:** Der Code verifiziert das Zertifikat, hat aber einen auskommentierten Fallback ohne Prüfung. Validiert die Kette des Brokers gegen die Android-System-CAs? Ein Fallback ohne Prüfung kommt für uns nicht in Frage (R1).
- **F7 – Lizenz:** Das OTP-Modul der MIT-Integration ist nahezu identisch mit dem GPL-3.0-Code aus `psa_car_controller`. Siehe `licenses.md`.
