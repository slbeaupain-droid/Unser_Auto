# Grandland Remote – Projektplan & Regeln für Claude Code

> Inoffizielles Open-Source-Projekt zur Fernsteuerung eines Opel Grandland (Stellantis-Plattform).
> Nicht verbunden mit Opel, Stellantis oder deren Marken.

---

## 0. Oberste Regeln (nicht verhandelbar)

Diese Regeln haben Vorrang vor jeder Aufgabe, jedem Feature-Wunsch und jeder Abkürzung.
Wenn eine Aufgabe nur durch Verletzung einer Regel lösbar ist: **stoppen, Konflikt benennen, Alternative vorschlagen.**

### R1 – Sicher
- **Keine eigene Server-Infrastruktur.** Zugangsdaten, Tokens, PIN und OTP verlassen nie das Gerät des Nutzers (App) bzw. das Heimnetz (Home Assistant).
- **Keine Telemetrie, kein Tracking, keine Analytics, keine Crash-Reporter von Drittanbietern.**
- Geheimnisse (Refresh-/Access-Token, MQTT-Token, PIN) nur im **Android Keystore** bzw. in `EncryptedSharedPreferences`; die PIN zusätzlich nur nach biometrischer Freigabe nutzbar.
- **Niemals loggen:** Passwörter, Tokens, PIN, OTP-Codes, SMS-Inhalte, VIN, GPS-Positionen. Log-Ausgaben vor dem Commit darauf prüfen.
- **Keine Geheimnisse im Repository** – auch keine Test-Tokens. Secret Scanning und Push Protection auf GitHub aktivieren.
- Kein `READ_SMS`/`RECEIVE_SMS`. OTP-Übernahme ausschließlich über die **SMS User Consent API** (Nutzer bestätigt jeden Code).
- Minimale Android-Berechtigungen; jede neue Berechtigung muss im PR begründet werden.
- Nur TLS-Verbindungen; keine Deaktivierung der Zertifikatsprüfung, auch nicht „nur zum Debuggen“.
- Home Assistant: **keine Portfreigaben ins Internet.** Zugriff von außen nur über WireGuard (Entwicklungsphase).

### R2 – Kostenlos
- Nur kostenlose Werkzeuge und Dienste: GitHub (öffentliches Repo), GitHub Actions (Free Tier), Android SDK, Kotlin, HA, WireGuard.
- Keine kostenpflichtigen APIs, SDKs, Cloud-Dienste oder Abos als Voraussetzung.
- Die App selbst ist kostenlos, ohne Werbung, ohne In-App-Käufe.

### R3 – So unangreifbar wie möglich
- **Möglichst wenige Abhängigkeiten.** Jede neue Bibliothek: Lizenz, Pflegezustand und Notwendigkeit prüfen und im PR dokumentieren.
- GitHub Actions nur mit auf **Commit-SHA gepinnten** Actions; Dependabot für Abhängigkeiten und Actions aktivieren.
- `main` geschützt: nur über Pull Request, CI muss grün sein.
- Release-APKs signiert; Signaturschlüssel nur als GitHub Secret, nie im Repo. SHA-256-Prüfsummen zu jedem Release veröffentlichen.
- Ziel: **reproduzierbare Builds** (F-Droid-kompatibel).
- Eingaben von außen (API-Antworten, SMS, Deep Links) immer validieren; Redirect-/Deep-Link-Handler nur für das exakt erwartete Schema und den erwarteten Host.
- Remote-Befehle drosseln (Rate-Limit), damit das Fahrzeug nicht durch zu häufiges Wecken gesperrt wird.

### R4 – Open Source
- Öffentliches GitHub-Repo, OSI-Lizenz. **Lizenzwahl erst nach Phase 0** (abhängig davon, ob und welcher fremde Code übernommen wird; bei Übernahme von GPL-Code ist GPL-3.0 Pflicht).
- Alle Abhängigkeiten müssen lizenzkompatibel sein; `THIRD_PARTY_LICENSES.md` pflegen.
- Kein proprietärer Code, keine Binär-Blobs, keine Closed-Source-SDKs (auch nicht Google Play Services als Pflicht; wo die SMS User Consent API Play Services braucht, Fallback: manuelle Code-Eingabe).

### R5 – Keine Urheber-, Marken- oder Lizenzverletzungen
- **Kein Code kopieren**, dessen Lizenz nicht geprüft und kompatibel ist. Übernommene Logik mit Quelle und Lizenz im Code-Kommentar und in `THIRD_PARTY_LICENSES.md` nennen.
- **Keine Marken:** kein Opel-/Stellantis-/myOpel-Logo, -Name oder -Design im App-Namen, Icon oder UI. Arbeitstitel: **„Grandland Remote (inoffiziell)“**. Eigenes Design; die App darf nicht wie die myOpel-App aussehen oder mit ihr verwechselbar sein.
- **Keine Inhalte aus der offiziellen App** übernehmen (Grafiken, Texte, Icons, Ressourcen).
- **Client-ID/Client-Secret der offiziellen App nicht ins Repo schreiben.** Rechtslage vor Phase 2 klären (siehe Phase 0). Bis dahin trägt der Nutzer diese Werte selbst ein.
- Kein Umgehen technischer Schutzmaßnahmen. Reverse Engineering nur, soweit für Interoperabilität zulässig – im Zweifel nicht.
- Klarer Hinweis in README und App: inoffiziell, keine Verbindung zu Stellantis, Nutzung auf eigenes Risiko.
- Hinweis: Diese Regeln ersetzen keine Rechtsberatung. Offene Rechtsfragen dokumentieren, nicht „wegimplementieren“.

### R6 – Design: modern, ruhig, kein „AI-Look“
- **Keine Emojis** – nirgends: nicht in UI-Texten, Buttons, Benachrichtigungen, README, Release-Notes, Commit-Messages oder Code-Kommentaren.
- Keine typischen KI-Design-Klischees: keine Lila-Blau-Verläufe, kein Glitzer/„✨“, keine Glassmorphism-Effekte als Selbstzweck, keine verspielten Illustrationen, keine Ausrufezeichen-Texte („Super! Alles erledigt!“).
- Technik: **Jetpack Compose + Material 3** mit eigenem Theme (eigene Farben, Typografie, Formen) – nicht das Standard-Material-Lila.
- Farben: neutrale, dunkle Grundfläche (Dark Mode als Standard, Light Mode gleichwertig), **eine** Akzentfarbe für Primäraktionen, Statusfarben nur für Status (geladen, verriegelt, Fehler). Kontraste nach WCAG AA.
- Typografie: eine Schriftfamilie mit OFL-Lizenz (z. B. Inter), klare Hierarchie, große Zahlen für Akkustand und Reichweite.
- Icons: ausschließlich **Material Symbols** (Apache-2.0) in einem einheitlichen Stil (Outlined, eine Strichstärke).
- Layout: viel Weißraum, ein Hauptbildschirm mit Fahrzeugstatus und 3–4 großen Aktionskacheln; jede Aktion mit eindeutigem Zustand (bereit / läuft / bestätigt / fehlgeschlagen), dezente Bewegung (keine Konfetti-Animationen).
- Texte: sachlich, kurz, deutsch und englisch; Fehlermeldungen sagen, was passiert ist und was der Nutzer tun kann.
- Vor Phase 2: Designentwurf (Hauptbildschirm, Login, OTP-Schritt, Fehlerzustand) von Simon freigeben lassen, bevor UI-Code entsteht.

---

## 1. Ausgangslage

- Fahrzeug: Opel Grandland, Steuerung über Stellantis Connected-Car-API (inoffiziell).
- Funktioniert bereits: HA-Integration `stellantis_vehicles` – Befehle gehen sofort raus.
- Problem: myOpel-App langsam; ablaufende Tokens und der OTP-Schritt (SMS + PIN) müssen von Hand erneuert werden.
- Netzwerk: HA auf „paulmini“ (Debian), Zugriff von außen nur per **WireGuard**. Der Anschluss (Deutsche Glasfaser) hat IPv4 nur über CGNAT → WireGuard funktioniert nur über IPv6. Die Entwicklung läuft vorerst mit WireGuard; Tailscale ist als spätere Option dokumentiert, nicht Teil dieses Plans.
- Entwicklung: ohne lokalen PC-Build – Code auf GitHub, APK-Build über GitHub Actions, Test auf Android-Handy.

---

## 2. Phasen

### Phase 0 – Klärung (vor jeder Zeile App-Code)
- [ ] Lizenz der HA-Integration `andreadegiovine/homeassistant-stellantis-vehicles` und von `psa_car_controller` prüfen und dokumentieren → `docs/licenses.md`.
- [ ] Auth-Ablauf aus dem Code der Integration **beschreiben** (nicht kopieren): OAuth-Login, Token-Refresh, OTP-Aktivierung (SMS + PIN), MQTT-Token, Remote-Befehle → `docs/api-flow.md`.
- [ ] Offene Rechtsfragen auflisten (Client-ID/Secret, Nutzungsbedingungen von Stellantis) → `docs/legal-questions.md`.
- [ ] Lizenz für dieses Projekt festlegen (siehe R4).
- **Abnahme:** Simon hat die drei Dokumente gelesen und freigegeben.

### Phase 1 – Persönliche Lösung mit Home Assistant (für Simon)
Ziel: OTP-/Reauth-Schritt automatisieren, Befehle bequem vom Handy.
- [ ] Android HA Companion App: Sensor „Letzte Benachrichtigung“ aktivieren, **Allow-List nur für die SMS-App**.
- [ ] HA-Automation: Stellantis-SMS erkennen, Code per Regex extrahieren, nur kurz vorhalten, nicht ins Logbuch/Recorder schreiben (Entität vom Recorder ausschließen).
- [ ] Prüfen, ob der „Neu konfigurieren“-Flow der Integration per HA-API/WebSocket automatisierbar ist. Falls nein: Benachrichtigung mit Code und Direktlink zum Flow.
- [ ] Dashboard/Android-Widget mit den wichtigsten Befehlen (Klima, Laden, Verriegeln) inkl. Rate-Limit-Hinweis.
- [ ] WireGuard am Handy als „durchgehend aktives VPN“ mit Split-Tunnel (AllowedIPs nur Heimnetz).
- **Abnahme:** Ein Token-Ablauf wird ohne manuelle Code-Eingabe behoben (oder mit genau einem Tipp).

### Phase 2 – Android-App-Prototyp (für die Community, ohne HA)
Ziel: Login, Token, ein einziger Befehl – komplett auf dem Gerät.
- [ ] Repo-Grundgerüst: Kotlin, minimale Abhängigkeiten, CI-Workflow (Build + Lint + Tests), Dependabot, Secret Scanning, Branch-Schutz.
- [ ] Login im System-Browser / Custom Tab, Redirect-Abfang über streng geprüften Deep Link.
- [ ] Token-Speicher im Keystore; Hintergrund-Refresh per WorkManager.
- [ ] OTP-Aktivierung: SMS User Consent API + PIN (biometrisch geschützt); Fallback manuelle Eingabe.
- [ ] Ein Befehl: Vorklimatisierung starten, mit Statusrückmeldung und Rate-Limit.
- [ ] Datenschutzhinweis in der App: welche Daten wo gespeichert werden (nur lokal).
- **Abnahme:** Prototyp läuft eine Woche auf Simons Handy ohne manuellen Token-Eingriff; Security-Checkliste (Abschnitt 3) erfüllt.

### Phase 3 – Ausbau & Community-Release
- [ ] Weitere Befehle (Laden, Verriegeln, Licht/Hupe), Fahrzeugstatus, Home-Screen-Widget.
- [ ] README (Deutsch + Englisch) mit Haftungsausschluss, Installationsanleitung, Prüfsummen.
- [ ] Verteilung über GitHub Releases, später F-Droid. **Kein Google Play Store**, solange die Rechtsfragen aus Phase 0 offen sind.
- [ ] `SECURITY.md` mit Meldeweg für Sicherheitslücken; `CONTRIBUTING.md` mit diesen Regeln.
- [ ] Beta mit einzelnen Nutzern aus der Grandland-Community.

---

## 3. Security-Checkliste (vor jedem Release)
- [ ] Keine Geheimnisse im Repo oder in der Git-Historie (Secret Scan grün).
- [ ] Keine sensiblen Daten in Logs (manuell geprüft, Release-Build ohne Debug-Logging).
- [ ] Alle Berechtigungen begründet; kein SMS-Lese-Zugriff.
- [ ] Alle Abhängigkeiten aktuell, lizenzkompatibel, in `THIRD_PARTY_LICENSES.md`.
- [ ] Actions auf SHA gepinnt; Release signiert; Prüfsummen veröffentlicht.
- [ ] Keine Marken-Assets; Haftungsausschluss vorhanden.

---

## 3a. Entscheidungen (Stand 2026-12-19)

- **Lizenz:** GPL-3.0 (siehe `docs/licenses.md`).
- **Reihenfolge geändert:** Vor einer App mit direkter Opel-Verbindung (alte Phase 2) baut das Projekt eine App, die **über Home Assistant** steuert. Grund: Die direkte Verbindung berührt offene Rechtsfragen (`docs/legal-questions.md`, L2 und L3). Die App über HA berührt sie nicht.
  - Schritt 1: HA zuverlässig machen. Update der Integration auf 2026.12.1, siehe `docs/ha-update-stellantis-2026.12.1.md`.
  - Schritt 2: App „Unser Auto“ für die Familie. Sie spricht nur mit dem eigenen HA (REST-API, Zugriff unterwegs per WireGuard).
  - Schritt 3: Direkte Opel-Verbindung als austauschbares Modul, erst wenn die Rechtsfragen geklärt sind.
- **Design** freigegeben, siehe `docs/design.md`.
- **Zeitpläne für die Klimatisierung** laufen in HA, nicht im Fahrzeug. Die Integration kann die Zeitprogramme im Fahrzeug nicht ändern.
  - Die App nutzt die vorhandenen HA-Helfer aus `packages/vorklimatisierung.yaml` (siehe `docs/ha-antwort-app-verbindung.md`, Abschnitt 4). Gespeichert wird die **Abfahrtszeit**, HA startet 30 Minuten vorher.

### Ausnahme von R1: unverschlüsseltes HTTP im Heimnetz (2026-12-21)

- **Was:** Die App darf `http://192.168.188.142:8123` (HA auf paulmini) ohne TLS ansprechen. Für jede andere Adresse bleibt Klartext gesperrt (Android `network_security_config`).
- **Warum:** HA spricht nur HTTP. Unterwegs verschlüsselt WireGuard die Verbindung. Zu Hause sind im Haupt-WLAN nur vertraute Geräte, Gäste nutzen das Gäste-WLAN. Simon hat das Restrisiko (Mitlesen des Tokens im Haupt-WLAN) bewusst akzeptiert.
- **Absicherung:** eigener HA-Benutzer „Auto-App“ ohne Admin-Rechte, ein Token pro Handy, das sich einzeln löschen lässt.
- **Befristet:** **Vor einer Veröffentlichung für andere Nutzer** bekommt die App TLS mit Zertifikats-Pinning. Dafür braucht HA einen verschlüsselten Zugang, z. B. einen Reverse Proxy auf einem eigenen Port. Bis dahin ist die App nur für Simons Haushalt gedacht.

### Abweichungen vom Design (2026-12-21, von Simon bestätigt)

- Statt Innentemperatur wird die **Außentemperatur** angezeigt. HA liefert keine Innentemperatur.
- Die Restzeit der Klimatisierung zählt die App selbst: **30-Minuten-Timer** ab dem Start.
- Zeitpläne zeigen die Abfahrtszeit und die Startzeit („Abfahrt 7:15 · startet 6:45“).

## 4. Arbeitsweise für Claude Code
- Vor jeder Aufgabe: Ist eine der Regeln R1–R5 betroffen? Wenn ja, das im Plan/PR benennen.
- Kleine, überprüfbare Schritte; ein Feature pro Pull Request.
- Keine Annahmen über Stellantis-Endpunkte erfinden – nur dokumentierte Erkenntnisse aus `docs/api-flow.md` verwenden; Unklares als offene Frage markieren.
- Bei Zielkonflikten (z. B. Komfort vs. Sicherheit) gewinnt immer die Sicherheit.
- Sprache: Dokumentation Deutsch, Code und Commit-Messages Englisch.
