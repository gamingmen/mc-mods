#!/usr/bin/env bash
# Starts the Fabric 26.1.2 server (needs Java 25).
cd "$(dirname "$0")"
JAVA="${JAVA:-/opt/java25/bin/java}"
exec "$JAVA" -Xms2G -Xmx4G -jar fabric-server-launch.jar nogui
