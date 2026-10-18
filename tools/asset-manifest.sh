#!/usr/bin/env bash
# Print the asset paths inside a Create jar, for building AssetManifest entries.
#   ./tools/asset-manifest.sh <create.jar> [prefix]
# e.g. ./tools/asset-manifest.sh ~/create.jar assets/create/textures/block
# Fetch the jar with the coordinate and checksum recorded in docs/research/09-assets.md.
set -euo pipefail
jar=${1:?usage: asset-manifest.sh <create.jar> [prefix]}
prefix=${2:-assets/create/}
[ -f "$jar" ] || { echo "no such jar: $jar" >&2; exit 1; }
unzip -Z1 "$jar" | grep "^$prefix" | grep -v '/$' | sort
