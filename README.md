# routemock
Funktionsübersicht

    Interaktive Weltkarte: Kostenlose Kartenansicht auf Basis von OpenStreetMap ohne API-Keys.
    Automatisches Straßen-Routing: Setze beliebige Eckpunkte auf der Karte – die App berechnet automatisch den exakten Verlauf entlang echter Straßen und Wege.
    Geschlossener Kreis-Loop: Optional wird die Route vom letzten Punkt automatisch über echte Straßen zurück zum Startpunkt geschlossen, sodass die Simulation endlos und ohne Sprünge läuft.
    Variable Geschwindigkeit: Stufenlose Anpassung der Bewegungsgeschwindigkeit von 1 bis 120 km/h inklusive Live-Positionsanzeige auf der Karte.
    Hintergrundbetrieb & Flugmodus-Wächter: Läuft als stabiler Hintergrund-Dienst (Foreground Service) weiter, wenn die App geschlossen wird, und startet nach dem Deaktivieren des Flugmodus automatisch neu.
    Routen- & Favoriten-Verwaltung: Speichern und Laden eigener Routen sowie Import von Favoriten per GPX-Datei oder Koordinaten-/Link-Eingabe.
    Ruhe-Radar: Findet im Umkreis von 5 km abgelegene Orte wie Aussichtspunkte, Schutzhütten oder Ruinen.

Installation (APK via GitHub Actions)

    Öffne im GitHub-Repository den Reiter Actions und wähle den letzten erfolgreichen Build (grüner Haken) aus.
    Lade ganz unten unter Artifacts das Archiv RouteMock-App herunter.
    Entpacke die .zip-Datei auf deinem Smartphone in der Dateien-App und tippe auf die enthaltene app-debug.apk.
    Erlaube bei Bedarf die Installation aus unbekannten Quellen für deine Dateien-App.

Einrichtung auf dem Smartphone (Wichtig)
Damit Android die Standort-Simulation zulässt und nicht im Hintergrund beendet, sind einmalig zwei Einstellungen nötig:

    App für simulierte Standorte festlegen:
        Öffne die Einstellungen -> Über das Telefon und tippe 7-mal auf die Build-Nummer, um die Entwickleroptionen freizuschalten.
        Gehe zu Einstellungen -> System -> Entwickleroptionen.
        Tippe auf App für simulierte Standorte auswählen und wähle RouteMock.
    Akku-Optimierung deaktivieren:
        Halte das App-Icon von RouteMock auf dem Startbildschirm gedrückt -> App-Info -> Akku.
        Wähle Nicht eingeschränkt, damit das System den Hintergrund-Dienst bei längeren Fahrten oder nach dem Flugmodus nicht beendet.

- - - 



Feature Overview

Interactive World Map: Free map view based on OpenStreetMap—no API keys required.

Automatic Road Routing: Place waypoints anywhere on the map; the app automatically calculates the precise path along actual roads and trails.

Closed-Loop Routing: Optionally, the route can be automatically closed by connecting the final point back to the starting point via real roads, ensuring a seamless, continuous simulation.

Variable Speed: Smoothly adjust movement speed from 1 to 120 km/h, with live position tracking displayed on the map.

Background Operation & Flight Mode Monitor: Runs as a stable foreground service even when the app is closed; automatically resumes operation after disabling flight mode.

Route & Favorite Management: Save and load your own routes, or import favorites via GPX files, coordinates, or direct links.

Quiet-Spot Radar: Discover secluded locations—such as viewpoints, mountain huts, or ruins—within a 5 km radius.

Installation (APK via GitHub Actions)

In the GitHub repository, navigate to the "Actions" tab and select the most recent successful build (indicated by a green checkmark).

Scroll to the bottom and download the "RouteMock-App" archive from the "Artifacts" section.

Extract the .zip file using your smartphone’s file manager app, then tap on the included `app-debug.apk` file.

If prompted, grant permission for your file manager app to install applications from unknown sources.

Smartphone Setup (Important)

To allow Android to process location simulations and prevent the app from being terminated in the background, two one-time configuration steps are required:

Set the app for simulated locations:

Go to Settings > About Phone and tap the "Build number" 7 times to unlock the Developer Options.  Go to Settings -> System -> Developer options.

Tap "Select mock location app" and choose RouteMock.

Disable battery optimization:

Long-press the RouteMock app icon on the home screen -> App info -> Battery.

Select "Unrestricted" to prevent the system from terminating the background service during longer trips or after using airplane mode.



- - - 


Datenschutz & Drittanbieter-Dienste

Lokale Datenspeicherung
Diese App speichert sämtliche Nutzerdaten – darunter erstellte Routen, importierte Favoriten sowie die letzte aktive Simulationsposition – ausschließlich lokal im internen Speicher des Smartphones (SharedPreferences). Es findet keine Übertragung an eigene Server, kein Tracking und keine Analyse durch Drittanbieter statt.
Genutzte externe Schnittstellen
Für die Darstellung der Karte, die Berechnung von Straßenrouten sowie die Suche nach abgelegenen Orten greift die App bei aktiver Internetverbindung auf folgende kostenlose, offene Schnittstellen zurück. Dabei werden die jeweils abgefragten GPS-Koordinaten sowie die IP-Adresse des Geräts technisch bedingt an die jeweiligen Server übermittelt:

OpenStreetMap (Kartenmaterial via osmdroid): Zur Darstellung der Weltkarte werden Kartenkacheln (Tiles) von den Servern der OpenStreetMap Foundation abgerufen. Das Kartenmaterial steht unter der Open Database License (ODbL).
OSRM (Open Source Routing Machine): Bei der Planung einer Route entlang echter Straßen und Wege werden die gesetzten Wegpunkte an die öffentliche OSRM-Routing-API gesendet, um den Straßenverlauf zu berechnen.
Overpass API: Bei Nutzung der Funktion „Ruhe-Radar“ werden die Koordinaten des aktuellen Kartenausschnitts an die Overpass API übermittelt, um öffentliche OpenStreetMap-Wegpunkte (z. B. Aussichtspunkte, Schutzhütten oder Ruinen) im Umkreis abzurufen.


- - - 


Data Privacy & Third-Party Services

Local Data Storage

This app stores all user data—including created routes, imported favorites, and the last active simulation position—exclusively locally within the smartphone’s internal storage (SharedPreferences). No data is transmitted to our own servers; there is no tracking or analysis by third parties.

External Interfaces Used

When an internet connection is active, the app utilizes the following free, open interfaces for map display, road route calculation, and searching for remote locations. As part of this process, the relevant GPS coordinates and the device’s IP address are technically transmitted to the respective servers:

OpenStreetMap (map data via osmdroid): Map tiles are retrieved from the OpenStreetMap Foundation’s servers to display the world map. This map data is licensed under the Open Database License (ODbL).

OSRM (Open Source Routing Machine): When planning a route along actual roads and paths, the specified waypoints are sent to the public OSRM routing API to calculate the route.

Overpass API: When using the "Rest Radar" (Ruhe-Radar) feature, the coordinates of the current map view are transmitted to the Overpass API to retrieve public OpenStreetMap points of interest (e.g., viewpoints, shelters, or ruins) in the surrounding area.


- - - 


Haftungsausschluss (Disclaimer)

Diese Software wird ohne Mängelgewähr („as is“) und ohne jegliche ausdrückliche oder stillschweigende Garantie bereitgestellt.

Der Entwickler hostet, speichert, verbreitet oder stellt keinerlei Medien oder Inhalte Dritter bereit, die über diese Anwendung abgerufen werden können. Die App dient ausschließlich als technisches Werkzeug (Client). Die Nutzer tragen die alleinige Verantwortung für alle Inhalte, die sie mit dieser Software abrufen oder konsumieren, sowie für die Einhaltung geltender Gesetze, Urheberrechte und Nutzungsbedingungen von Drittanbietern.

Der Autor übernimmt keine Haftung oder Verantwortung für eine missbräuchliche Verwendung der Anwendung oder für rechtliche Konsequenzen, die aus dem Handeln der Nutzer entstehen.


- - -


Disclaimer

This software is provided "as is," without any express or implied warranties of any kind.

The developer does not host, store, distribute, or provide any third-party media or content that may be accessed through this application. The app serves solely as a technical tool (a client). Users are solely responsible for any content they access or consume using this software, as well as for compliance with applicable laws, copyright regulations, and the terms of use set forth by third-party providers.

The author assumes no liability or responsibility for any misuse of the application or for any legal consequences arising from the actions of its users.
