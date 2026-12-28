#!/usr/bin/env bash
set -euo pipefail

VERSION="${1:?Falta version}"
DIST_DIR="${2:?Falta directorio createReleaseDistributable}"
OUT_DIR="${3:?Falta directorio de salida}"
ICON_PATH="${4:?Falta ruta del icono PNG}"

ARCH="$(uname -m)"
APPDIR="$(dirname "$OUT_DIR")/JWApp.AppDir"
TOOLS_DIR="$(dirname "$OUT_DIR")/tools"
APPIMAGETOOL="${APPIMAGETOOL:-}"

if [[ -z "$APPIMAGETOOL" ]]; then
  if command -v appimagetool >/dev/null 2>&1; then
    APPIMAGETOOL="$(command -v appimagetool)"
  else
    mkdir -p "$TOOLS_DIR"
    APPIMAGETOOL="$TOOLS_DIR/appimagetool-${ARCH}.AppImage"
    if [[ ! -x "$APPIMAGETOOL" ]]; then
      echo "Descargando appimagetool para ${ARCH}..."
      curl -fsSL -o "$APPIMAGETOOL" \
        "https://github.com/AppImage/appimagetool/releases/download/continuous/appimagetool-${ARCH}.AppImage"
      chmod +x "$APPIMAGETOOL"
    fi
  fi
fi

rm -rf "$APPDIR"
mkdir -p "$APPDIR/usr" "$OUT_DIR"

cp -a "$DIST_DIR/bin" "$APPDIR/usr/"
cp -a "$DIST_DIR/lib" "$APPDIR/usr/"
cp "$ICON_PATH" "$APPDIR/jw-app.png"
ln -sf "jw-app.png" "$APPDIR/.DirIcon"

cat > "$APPDIR/AppRun" <<'EOF'
#!/usr/bin/env bash
HERE="$(dirname "$(readlink -f "${0}")")"
exec "$HERE/usr/bin/jw-app" "$@"
EOF
chmod +x "$APPDIR/AppRun"

cat > "$APPDIR/jw-app.desktop" <<EOF
[Desktop Entry]
Type=Application
Name=JW App
Comment=Texto diario y Biblia de estudio
Exec=jw-app
Icon=jw-app
Categories=Education;Literature;
Terminal=false
StartupWMClass=es-frank-jwtablet-desktop-MainKt
EOF

SALIDA="$OUT_DIR/jw-app-${VERSION}-${ARCH}.AppImage"
rm -f "$SALIDA"

# --appimage-extract-and-run permite ejecutar appimagetool en entornos sin FUSE (Docker/CI)
ARCH="$ARCH" "$APPIMAGETOOL" --appimage-extract-and-run "$APPDIR" "$SALIDA"
chmod +x "$SALIDA"
echo "AppImage generado: $SALIDA"
