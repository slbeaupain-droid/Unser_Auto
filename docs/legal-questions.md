# Offene Rechtsfragen

Stand: 2026-12-19. Diese Liste ersetzt keine Rechtsberatung. Sie hält fest, was ungeklärt ist, damit wir es nicht „wegimplementieren“ (R5).
Status: **offen** = noch nicht beantwortet, **Annahme** = wir arbeiten vorläufig damit, **geklärt** = mit Quelle belegt.

| Nr. | Frage | Warum relevant | Status | Vorläufiger Umgang |
|---|---|---|---|---|
| L1 | Dürfen wir Client-ID und Client-Secret der offiziellen App verwenden, wenn der Nutzer sie selbst einträgt? | Ohne diese Werte gibt es keinen Login. Sie stammen aus der offiziellen App. | offen | Nie im Repo. Der Nutzer trägt sie ein (laut Projektplan). |
| L2 | Dürfen wir das Redirect-Schema `mymopsdk://` der offiziellen App in unserer App registrieren? | Nötig für den Login im Custom Tab. Kollidiert mit einer installierten myOpel-App, die App könnte als Nachahmung gelten. | offen | Bis zur Klärung nur der manuelle Weg: Der Nutzer fügt den Code bzw. die Redirect-URL ein. |
| L3 | Ist das Nachbilden des inWebo-Software-Tokens samt Ausgabe als Android-Gerät noch Interoperabilität (§ 69e UrhG), oder ist es das Umgehen einer technischen Schutzmaßnahme (§ 95a UrhG)? | Davon hängen Remote-Befehle insgesamt ab. Laut R5 gilt: im Zweifel nicht. | offen | Phase 1 läuft über HA und braucht diese Antwort nicht. **Für Phase 2 blockierend.** |
| L4 | Was sagen die Nutzungsbedingungen von Stellantis/Opel Connect zu Drittanbieter-Clients und automatisiertem Zugriff? | Ein Verstoß kann zur Sperre des Kundenkontos führen. | offen | Bedingungen besorgen und die relevanten Stellen zitieren. Risiko in README und App klar benennen. |
| L5 | Dürfen wir „Grandland“ im App-Namen oder in der Oberfläche verwenden? | „Grandland“ ist ein Modellname von Opel und damit Marke (R5). | offen | Neutraler App-Name. Fahrzeugname in der UI legt der Nutzer selbst fest. Den Arbeitstitel „Grandland Remote“ vor einer Veröffentlichung prüfen. |
| L6 | Ist die Herkunft des OTP-Codes (GPL-3.0, `psa_car_controller`) ausreichend geklärt, um ihn unter GPL-3.0 weiterzuverwenden? | Siehe `licenses.md`. Offen ist auch, ob dort selbst Code oder Werte Dritter enthalten sind, etwa die inWebo-Access-ID. | offen | Projektlizenz GPL-3.0 empfohlen. Feste Werte aus der offiziellen App behandeln wir wie L1. |
| L7 | Ist die Nutzung der Stellantis-Endpunkte durch eine App für mehrere Nutzer anders zu bewerten als die private Nutzung über HA? | Phase 3 richtet sich an die Community. | offen | Erst vor Phase 3 relevant. |

## Abnahme

Simon liest diese Liste und entscheidet bei L2, L3 und L5, ob wir eine Fachperson fragen oder das Risiko bewusst tragen. Ohne Antwort auf L3 beginnt Phase 2 nicht.
