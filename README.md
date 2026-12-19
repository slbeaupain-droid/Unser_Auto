# Unser Auto

Eine schlichte Android-App, die das eigene Elektro- oder Hybridauto der Stellantis-Plattform über den **eigenen Home Assistant** steuert: klimatisieren, verriegeln, Ladegrenze, Licht.

> **Inoffiziell.** Dieses Projekt ist nicht mit Opel, Stellantis oder deren Marken verbunden und wird von ihnen weder unterstützt noch geprüft. Nutzung auf eigenes Risiko.

## Wie es funktioniert

- Die App spricht **nur mit deinem eigenen Home Assistant**, nie mit einem fremden Server.
- Home Assistant spricht mit dem Auto, über die Integration [Stellantis Vehicles](https://github.com/andreadegiovine/homeassistant-stellantis-vehicles).
- Von unterwegs erreicht die App Home Assistant über einen WireGuard-Tunnel. Portfreigaben ins Internet sind nicht vorgesehen.
- Keine Werbung, kein Tracking, keine Analyse, keine Konten.

## Stand

In Entwicklung. Noch nicht für den Alltag geeignet.

## Bauen

Die App wird bei jedem Push automatisch über GitHub Actions gebaut. Die fertige APK liegt beim jeweiligen Lauf unter „Artifacts“.

## Lizenz

GPL-3.0, siehe [LICENSE](LICENSE). Verwendete Fremdbestandteile: [THIRD_PARTY_LICENSES.md](THIRD_PARTY_LICENSES.md).

---

## English

**Unser Auto** ("Our car") is a simple Android app that controls your own Stellantis-platform car through **your own Home Assistant**: climate, locks, charge limit, lights.

**Unofficial.** Not affiliated with, endorsed or reviewed by Opel, Stellantis or their brands. Use at your own risk. The app talks only to your Home Assistant, never to a third-party server. No ads, no tracking, no accounts. Licensed under GPL-3.0.
