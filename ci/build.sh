#!/usr/bin/env bash
# Builds every mod into dist/. Extra arguments are passed to Gradle.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p dist
rm -f dist/*.jar

# The data pack mods have no code: their jar is the zipped folder.
python3 ci/package_datapacks.py dist

# The YUNG mods are Java and share one Gradle build.
yung=(YUNGs-API YUNGs-Better-Mineshafts YUNGs-Better-Strongholds
      YUNGs-Better-Dungeons YUNGs-Better-Ocean-Monuments YUNGs-Bridges)
tasks=()
for m in "${yung[@]}"; do tasks+=(":$m:$m-Fabric:build"); done
(cd "YUNG's Mods" && ./gradlew --no-daemon --console=plain "$@" "${tasks[@]}")

for m in "${yung[@]}"; do
  found=()
  for jar in "YUNG's Mods/$m/Fabric/build/libs/$m-Fabric-"*.jar; do
    case "$jar" in *-sources.jar | *-javadoc.jar | *-dev.jar) ;; *) [ -f "$jar" ] && found+=("$jar") ;; esac
  done
  if [ "${#found[@]}" -ne 1 ]; then
    echo "Expected exactly one jar for $m, found ${#found[@]}: ${found[*]-}" >&2
    exit 1
  fi
  cp "${found[0]}" dist/
done

ls -l dist
[ "$(ls dist/*.jar | wc -l)" -eq 10 ] || { echo "Expected 10 jars in dist/" >&2; exit 1; }
