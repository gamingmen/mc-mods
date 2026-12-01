#!/usr/bin/env bash
# Installs a vanilla (no mods) Fabric Minecraft server for 26.1.2, plus the Java 25 it needs.
# Safe to re-run. Use as the environment setup script, or run it by hand as root.
#
# After it finishes:
#   1. Accept the Mojang EULA:  sed -i 's/eula=false/eula=true/' /opt/fabric-server/eula.txt
#   2. Start the server:        /opt/fabric-server/start.sh
set -euo pipefail

MC_VERSION="${MC_VERSION:-26.1.2}"
JAVA_MAJOR="${JAVA_MAJOR:-25}"
JAVA_DIR="${JAVA_DIR:-/opt/java${JAVA_MAJOR}}"
SERVER_DIR="${SERVER_DIR:-/opt/fabric-server}"
META="https://meta.fabricmc.net/v2/versions"

# 1. Java (Minecraft 26.x needs Java 25; Temurin JRE from Adoptium)
if [ ! -x "$JAVA_DIR/bin/java" ]; then
  echo "Installing Temurin JRE $JAVA_MAJOR to $JAVA_DIR"
  mkdir -p "$JAVA_DIR"
  curl -fsSL "https://api.adoptium.net/v3/binary/latest/${JAVA_MAJOR}/ga/linux/x64/jre/hotspot/normal/eclipse" \
    | tar xz -C "$JAVA_DIR" --strip-components=1
fi
"$JAVA_DIR/bin/java" -version 2>&1 | grep -v '^Picked up'

# 2. Fabric server launcher (latest stable loader and installer for this Minecraft version)
mkdir -p "$SERVER_DIR/mods"
cd "$SERVER_DIR"
if [ ! -f fabric-server-launch.jar ]; then
  LOADER=$(curl -fsSL "$META/loader/$MC_VERSION" | python3 -c \
    "import json,sys; print(next(v['loader']['version'] for v in json.load(sys.stdin) if v['loader']['stable']))")
  INSTALLER=$(curl -fsSL "$META/installer" | python3 -c \
    "import json,sys; print(next(v['version'] for v in json.load(sys.stdin) if v['stable']))")
  echo "Downloading Fabric launcher: Minecraft $MC_VERSION, loader $LOADER, installer $INSTALLER"
  curl -fsSL -o fabric-server-launch.jar "$META/loader/$MC_VERSION/$LOADER/$INSTALLER/server/jar"
fi

# 3. Start script
cat > start.sh <<EOF
#!/usr/bin/env bash
cd "\$(dirname "\$0")"
exec "$JAVA_DIR/bin/java" -Xms2G -Xmx4G -jar fabric-server-launch.jar nogui
EOF
chmod +x start.sh

# 4. First run: downloads Minecraft and the Fabric libraries, then stops at the EULA check
if [ ! -d versions ]; then
  echo "Pre-downloading server files (stops at the EULA check)"
  timeout 600 "$JAVA_DIR/bin/java" -jar fabric-server-launch.jar nogui >/dev/null 2>&1 || true
fi
[ -f eula.txt ] || echo "eula=false" > eula.txt

echo "Done. Accept the EULA and start with:"
echo "  sed -i 's/eula=false/eula=true/' $SERVER_DIR/eula.txt && $SERVER_DIR/start.sh"
