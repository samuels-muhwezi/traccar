# TrackOn production deployment

This deployment uses the existing `/opt/traccar` installation layout and the
`trackon` systemd service. The directory name is retained for compatibility
with the Linux installer.

## Requirements

- Ubuntu Server 24.04 LTS or another compatible systemd-based Linux distribution
- Java 21 runtime (`openjdk-21-jre-headless` on Ubuntu)
- MySQL on the VPS, listening only on localhost
- Nginx and Certbot
- A public VPS IPv4 address

The DNS A record for `trackon.imaxprojects.com` must point to the VPS address.
For this deployment that address is `37.60.225.199`.

## Release layout

The Linux release bundle must contain:

- `tracker-server.jar` and `lib/`
- `conf/`, `schema/`, `web/`, and `override/`
- `setup.sh`, `trackon.service`, and `trackon.env.example`
- `nginx-trackon.conf`

The `web/` directory must contain the production output of TrackOn Web, not
the development `simple/` folder. Build the web app with `npm run build`.
Install Java 21, then build the server JAR and runtime libraries with
`./gradlew assemble` on Linux.

## Database and service

Create a dedicated database account on the VPS:

```sql
CREATE DATABASE trackon CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'trackon'@'localhost' IDENTIFIED BY 'use-a-long-random-password';
GRANT ALL PRIVILEGES ON trackon.* TO 'trackon'@'localhost';
```

Run the release package's `setup.sh` as root. It installs the `trackon` service
and creates `/etc/trackon/trackon.env` from the example if it does not exist.
Set `DATABASE_PASSWORD` in that file to the password used above before starting
the service. Keep the environment file root-owned with mode `0640`; do not
commit it or put database credentials in the XML config.

On an upgrade, the installer preserves an existing `conf/traccar.xml`.
Merge the production settings from this package's `setup/traccar.xml` into the
preserved file if needed. Rotate any database password previously stored
directly in an XML config.

The production config binds the web/API server to `127.0.0.1:8082`, disables the
database console and error stack traces, and uses MySQL. The server applies its
database schema on startup.

```sh
sudo systemctl daemon-reload
sudo systemctl enable --now trackon
sudo systemctl status trackon
sudo journalctl -u trackon -f
```

## Nginx and HTTPS

Install Nginx, then copy `nginx-trackon.conf` to `/etc/nginx/conf.d/`.
Validate and reload Nginx:

```sh
sudo nginx -t
sudo systemctl reload nginx
```

After DNS resolves to the VPS, install Certbot's Nginx plugin and request the
certificate:

```sh
sudo certbot --nginx -d trackon.imaxprojects.com
```

Allow inbound TCP ports 22, 80, and 443. Do not expose MySQL port 3306 or
TrackOn web/API port 8082 publicly. TrackOn Client uses HTTPS on port 443; the
server forwards its GPS updates to OsmAnd internally, so port 5055 does not
need to be exposed for the client. Allow only the additional GPS protocol ports
required by other devices.

Back up the MySQL database, TrackOn configuration, and media directory
regularly. Test database and certificate restoration before relying on backups.

Do not use `cloud-init.yaml` for this deployment; it installs an upstream
package rather than the TrackOn release.
