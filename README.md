# Trackon Server

## Overview

Trackon Server is a self-hosted GPS tracking platform and Java backend for the Trackon apps. It supports a wide range of GPS protocols and devices, works with major SQL databases, and provides a REST API. Trackon is derived from the open-source Traccar project and maintains API compatibility.

Trackon can be self-hosted for tracking vehicles, assets, or people.

| Trackon Web Dashboard |
|---|
| ![Trackon web dashboard](.github/screenshot.png) |

The platform also includes Trackon Web, Trackon Manager, and Trackon Client.

## Quick Start

Install JDK 21. Before running these commands, make sure `java -version`
reports JDK 21; if it reports an older version, set `JAVA_HOME` to your JDK 21
installation and add `%JAVA_HOME%\bin` to your `PATH`. Build from the repository
root, then switch to the server directory to run it:

```powershell
.\trackon-server\gradlew.bat -p .\trackon-server assemble
Set-Location .\trackon-server
java -jar .\target\tracker-server.jar .\debug.xml
```

The server is available on port `8082`.

### WSL

Install JDK 21 inside WSL, then run this from the `trackon-server` directory:

```shell
java -jar target/tracker-server.jar debug-wsl.xml
```

## Features

Some of the available features include:

- Real-time GPS tracking
- Driver behaviour monitoring
- Detailed and summary reports
- Geofencing functionality
- Alarms and notifications
- Account and device management
- Email and SMS support

## Build

The codebase is derived from Traccar; see upstream documentation for protocol background and API compatibility details.

## Community

- [Forums](https://www.traccar.org/forums/)
- [Documentation](https://www.traccar.org/documentation/)

## Team

- Anton Tananaev ([anton@traccar.org](mailto:anton@traccar.org))
- Andrey Kunitsyn ([andrey@traccar.org](mailto:andrey@traccar.org))

## License

Apache License, Version 2.0. See [LICENSE.txt](LICENSE.txt) for details. Trackon Server is derived from Traccar; original copyright notices and attributions are retained.
