#!/usr/bin/env bash
set -euo pipefail

REPO_URL="https://github.com/sumpanha/SubmitCheckOSS.git"
ZIP_URL="https://github.com/sumpanha/SubmitCheckOSS/archive/refs/heads/main.zip"
INSTALL_DIR="${SUBMITCHECK_HOME:-$HOME/.submitcheck}"
BIN_DIR="${SUBMITCHECK_BIN_DIR:-$HOME/.local/bin}"

echo "==> Installing SubmitCheck into $INSTALL_DIR"
mkdir -p "$BIN_DIR"

if [ -d "$INSTALL_DIR/.git" ] && command -v git >/dev/null 2>&1; then
  echo "==> Existing Git checkout found; pulling latest changes..."
  git -C "$INSTALL_DIR" pull --ff-only origin main
elif command -v git >/dev/null 2>&1; then
  rm -rf "$INSTALL_DIR"
  git clone --depth 1 "$REPO_URL" "$INSTALL_DIR"
else
  echo "==> git not found; downloading MIT source archive..."
  TMP_ZIP="$(mktemp /tmp/submitcheck-XXXXXX.zip)"
  TMP_DIR="$(mktemp -d /tmp/submitcheck-extract-XXXXXX)"
  trap 'rm -rf "$TMP_ZIP" "$TMP_DIR"' EXIT
  curl -fsSL "$ZIP_URL" -o "$TMP_ZIP"
  unzip -q "$TMP_ZIP" -d "$TMP_DIR"
  rm -rf "$INSTALL_DIR"
  mv "$TMP_DIR/SubmitCheckOSS-main" "$INSTALL_DIR"
fi

cat > "$BIN_DIR/submitcheck" <<'EOF'
#!/usr/bin/env bash
set -euo pipefail

HOME_DIR="${SUBMITCHECK_HOME:-$HOME/.submitcheck}"
CMD="${1:-help}"

resolve_java_home() {
  if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    return
  fi
  for candidate in /usr/lib/jvm/java-21-temurin-jdk /usr/lib/jvm/temurin-21-jdk /usr/lib/jvm/java-21-openjdk /usr/lib/jvm/java-21-openjdk-amd64; do
    if [ -x "$candidate/bin/java" ]; then
      export JAVA_HOME="$candidate"
      return
    fi
  done
}

open_browser() {
  URL="$1"
  if command -v xdg-open >/dev/null 2>&1; then
    xdg-open "$URL" >/dev/null 2>&1 &
  elif command -v open >/dev/null 2>&1; then
    open "$URL" >/dev/null 2>&1 &
  fi
}

case "$CMD" in
  start)
    resolve_java_home
    echo "Starting SubmitCheck (Backend http://localhost:8080 | Frontend http://localhost:5173)..."
    (cd "$HOME_DIR/backend" && mvn spring-boot:run -Dspring-boot.run.profiles=dev) &
    BACK_PID=$!
    trap 'kill "$BACK_PID" 2>/dev/null || true' EXIT INT TERM
    cd "$HOME_DIR/frontend"
    [ -d node_modules ] || npm install
    npm run dev
    ;;
  gui)
    resolve_java_home
    LOG_DIR="$HOME_DIR/logs"
    mkdir -p "$LOG_DIR"
    if ! curl -fsS http://localhost:8080/actuator/health >/dev/null 2>&1; then
      nohup bash -c "cd '$HOME_DIR/backend' && mvn spring-boot:run -Dspring-boot.run.profiles=dev" > "$LOG_DIR/backend.log" 2>&1 &
    fi
    if ! curl -fsS http://localhost:5173 >/dev/null 2>&1; then
      nohup bash -c "cd '$HOME_DIR/frontend' && ([ -d node_modules ] || npm install) && npm run dev" > "$LOG_DIR/frontend.log" 2>&1 &
      for _ in $(seq 1 25); do
        if curl -fsS http://localhost:5173 >/dev/null 2>&1; then break; fi
        sleep 1
      done
    fi
    open_browser "http://localhost:5173"
    ;;
  stop)
    pkill -f "submitcheck-backend" 2>/dev/null || true
    pkill -f "$HOME_DIR/frontend" 2>/dev/null || true
    echo "Stopped background SubmitCheck processes."
    ;;
  docker)
    echo "Starting SubmitCheck full Docker stack at http://localhost:8081 ..."
    cd "$HOME_DIR"
    docker compose --profile full up --build
    ;;
  test)
    resolve_java_home
    (cd "$HOME_DIR/backend" && mvn test)
    (cd "$HOME_DIR/frontend" && npm install && npm test && npm run build)
    ;;
  update)
    if [ -d "$HOME_DIR/.git" ]; then
      git -C "$HOME_DIR" pull --ff-only origin main
    else
      curl -fsSL https://raw.githubusercontent.com/sumpanha/SubmitCheckOSS/main/scripts/install.sh | bash
    fi
    ;;
  path)
    echo "$HOME_DIR"
    ;;
  *)
    cat <<USAGE
SubmitCheck CLI (MIT Licensed)
Usage:
  submitcheck start    Start backend (local H2 dev mode) + frontend in terminal (http://localhost:5173)
  submitcheck gui      Start in background and open SubmitCheck in your browser (used by desktop app icon)
  submitcheck stop     Stop background SubmitCheck processes
  submitcheck docker   Start full Docker Compose stack (PostgreSQL/Redis/MinIO) at http://localhost:8081
  submitcheck test     Run backend and frontend test suites
  submitcheck update   Update SubmitCheck to the latest version on main
  submitcheck path     Show local installation path
USAGE
    ;;
esac
EOF

chmod +x "$BIN_DIR/submitcheck"

# Install Linux desktop application entry & SVG icon so SubmitCheck appears in the App Menu
if [ "$(uname -s)" = "Linux" ]; then
  ICON_DIR="$HOME/.local/share/icons/hicolor/scalable/apps"
  APP_DIR="$HOME/.local/share/applications"
  mkdir -p "$ICON_DIR" "$APP_DIR"
  cp "$INSTALL_DIR/assets/icon.svg" "$ICON_DIR/submitcheck.svg"
  cat > "$APP_DIR/submitcheck.desktop" <<DESKTOP
[Desktop Entry]
Type=Application
Name=SubmitCheck
GenericName=Academic Submission Assistant
Comment=Check smarter. Submit confidently.
Exec=$BIN_DIR/submitcheck gui
Icon=$ICON_DIR/submitcheck.svg
Terminal=false
Categories=Education;Office;Utility;
Keywords=academic;assignment;pdf;docx;citations;presentation;
DESKTOP
  chmod +x "$APP_DIR/submitcheck.desktop"
  command -v update-desktop-database >/dev/null 2>&1 && update-desktop-database "$APP_DIR" 2>/dev/null || true
  echo "  Desktop App Menu  : Installed ($APP_DIR/submitcheck.desktop)"
fi

echo ""
echo "SubmitCheck installed successfully!"
echo "  Install directory : $INSTALL_DIR"
echo "  Launcher command  : $BIN_DIR/submitcheck"
echo ""
case ":$PATH:" in
  *":$BIN_DIR:"*)
    echo "Run 'submitcheck start', 'submitcheck gui', or open SubmitCheck from your Application Menu!"
    ;;
  *)
    echo "Add $BIN_DIR to your PATH to run 'submitcheck' from anywhere:"
    echo "  export PATH=\"$BIN_DIR:\$PATH\""
    echo "Then run: submitcheck start"
    ;;
esac
