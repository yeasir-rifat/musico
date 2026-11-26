#!/usr/bin/env bash
# Downloads the UI fonts (Lato + Hind Siliguri, both OFL) into commonUi's composeResources/font/.
# File names must be lowercase snake_case: Compose Resources generates Res.font.<name> from them.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
DEST="$ROOT/commonUi/src/commonMain/composeResources/font"
BASE="https://raw.githubusercontent.com/google/fonts/main/ofl"
mkdir -p "$DEST"

fetch() { # <remote path> <local name>
  [ -s "$DEST/$2.ttf" ] && return 0
  echo "Downloading $2"
  curl -fsSL --retry 3 -o "$DEST/$2.ttf" "$BASE/$1"
}

fetch lato/Lato-Thin.ttf                      lato_thin
fetch lato/Lato-Light.ttf                     lato_light
fetch lato/Lato-Regular.ttf                   lato_regular
fetch lato/Lato-Bold.ttf                      lato_bold
fetch lato/Lato-Black.ttf                     lato_black
fetch hindsiliguri/HindSiliguri-Light.ttf     hind_siliguri_light
fetch hindsiliguri/HindSiliguri-Regular.ttf   hind_siliguri_regular
fetch hindsiliguri/HindSiliguri-Medium.ttf    hind_siliguri_medium
fetch hindsiliguri/HindSiliguri-SemiBold.ttf  hind_siliguri_semibold
fetch hindsiliguri/HindSiliguri-Bold.ttf      hind_siliguri_bold
echo "Fonts ready in $DEST"
