#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
BASE="$(cd "$SCRIPT_DIR/.." && pwd)"
LIBS="$BASE/libs"
Z3_VERSION="4.8.6"
FORCE="${Z3_FORCE:-0}"

mkdir -p "$LIBS"

have_native() {
	[[ -f "$LIBS/libz3.so" && -f "$LIBS/libz3java.so" ]] \
		|| [[ -f "$LIBS/libz3.dylib" && -f "$LIBS/libz3java.dylib" ]]
}

if have_native && [[ "$FORCE" != "1" ]]; then
	echo "Native Z3 libraries already present in libs/. Skipping install."
	echo "Set Z3_FORCE=1 to reinstall."
	exit 0
fi

uname_s="$(uname -s)"
case "$uname_s" in
	Linux*)
		ARCHIVE="z3-${Z3_VERSION}-x64-ubuntu-16.04.zip"
		LIB_EXT="so"
		;;
	Darwin*)
		ARCHIVE="z3-${Z3_VERSION}-x64-osx-10.14.2.zip"
		LIB_EXT="dylib"
		;;
	*)
		echo "Unsupported platform: $uname_s"
		echo "On Windows, run scripts/install_z3_windows.bat instead."
		exit 1
		;;
esac

URL="https://github.com/Z3Prover/z3/releases/download/z3-${Z3_VERSION}/${ARCHIVE}"
TMP="$(mktemp -d)"
cleanup() { rm -rf "$TMP"; }
trap cleanup EXIT

echo "Downloading $URL"
if command -v curl >/dev/null 2>&1; then
	curl -fsSL "$URL" -o "$TMP/z3.zip"
elif command -v wget >/dev/null 2>&1; then
	wget -q "$URL" -O "$TMP/z3.zip"
else
	echo "Need curl or wget to download Z3."
	exit 1
fi

if command -v unzip >/dev/null 2>&1; then
	unzip -q "$TMP/z3.zip" -d "$TMP"
elif command -v python3 >/dev/null 2>&1; then
	python3 -c 'import sys, zipfile; zipfile.ZipFile(sys.argv[1]).extractall(sys.argv[2])' \
		"$TMP/z3.zip" "$TMP"
else
	echo "Need unzip or python3 to extract the Z3 archive."
	exit 1
fi
BIN_DIR="$(find "$TMP" -type d -name bin | head -n 1)"
cp "$BIN_DIR/libz3.${LIB_EXT}" "$LIBS/"
cp "$BIN_DIR/libz3java.${LIB_EXT}" "$LIBS/"

echo "Installed native Z3 libraries into libs/."
