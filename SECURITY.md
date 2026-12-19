# Sicherheit / Security

## Sicherheitslücke melden

Bitte **nicht** als öffentliches Issue melden. Nutze stattdessen die private Meldung über GitHub: Reiter „Security“, dann „Report a vulnerability“.
Wir bestätigen den Eingang so bald wie möglich. Das Projekt wird in der Freizeit gepflegt, feste Fristen können wir nicht zusagen.

## Grundsätze

- Zugangsdaten (Home-Assistant-Token) liegen nur verschlüsselt auf dem Gerät, geschützt durch den Android Keystore.
- Keine Telemetrie, kein Tracking, keine Crash-Reporter von Drittanbietern.
- Nur verschlüsselte Verbindungen (TLS) oder Verbindungen innerhalb des eigenen WireGuard-Tunnels.
- Tokens, PINs, Codes, Fahrgestellnummern und Standorte werden nie geloggt.

## Reporting a vulnerability

Please do **not** open a public issue. Use GitHub's private reporting (Security tab, "Report a vulnerability").
