# SquareMap Marker Addon

Fabric server addon that adds persistent, categorized markers to SquareMap. Players can create color or remote-icon markers, list them with clickable delete actions, and restore them after a server restart.

## Features

- `/addmark [color|https://image] [category] <name>` creates a marker at the player's position.
- `/delmark <name>` removes a marker.
- `/listmarks` lists saved markers and provides clickable delete actions.
- Marker categories create separate SquareMap layers.
- Marker metadata stores world, coordinates, creator, category, and creation time.
- Remote icon loading is HTTPS-only and restricted to an allowlist by default.

## Build

Requires Java 21 and a network connection for Gradle/Fabric dependencies:

```powershell
\.\gradlew.bat build
```

The output JAR is written to `build/libs/`. Build output and Minecraft runtime data are ignored by Git.

## Configuration

The server creates `config/squaremap_addon_config.json`. Keep `allowExternalLinks` disabled unless remote image URLs are required. Add trusted hostnames to `allowedDomains`; matching requires the exact host or a real subdomain boundary.

## Provenance and Licensing

This project started from a Fabric/SquareMap template. Review and update authorship metadata before publishing, and retain the existing CC0 notice and all dependency licenses.
