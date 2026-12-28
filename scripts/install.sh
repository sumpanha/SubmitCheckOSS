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

case "$CMD" in
  start)
    echo "Starting SubmitCheck (Backend http://localhost:8080 | Frontend http://localhost:5173)..."
    (cd "$HOME_DIR/backend" && mvn spring-boot:run -Dspring-boot.run.profiles=dev) &
    BACK_PID=$!
    trap 'kill "$BACK_PID" 2>/dev/null || true' EXIT INT TERM
    cd "$HOME_DIR/frontend"
    [ -d node_modules ] || npm install
    npm run dev
    ;;
  docker)
    echo "Starting SubmitCheck full Docker stack at http://localhost:8081 ..."
    cd "$HOME_DIR"
    docker compose --profile full up --build
    ;;
  test)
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
  submitcheck start    Start backend (local H2 dev mode) + frontend at http://localhost:5173
  submitcheck docker   Start full Docker Compose stack (PostgreSQL/Redis/MinIO) at http://localhost:8081
  submitcheck test     Run backend and frontend test suites
  submitcheck update   Update SubmitCheck to the latest version on main
  submitcheck path     Show local installation path
USAGE
    ;;
esac
EOF

chmod +x "$BIN_DIR/submitcheck"

echo ""
echo "SubmitCheck installed successfully!"
echo "  Install directory : $INSTALL_DIR"
echo "  Launcher command  : $BIN_DIR/submitcheck"
echo ""
case ":$PATH:" in
  *":$BIN_DIR:"*)
    echo "Run 'submitcheck start' (no Docker) or 'submitcheck docker' (Docker Compose) to launch."
    ;;
  *)
    echo "Add $BIN_DIR to your PATH to run 'submitcheck' from anywhere:"
    echo "  export PATH=\"$BIN_DIR:\$PATH\""
    echo "Then run: submitcheck start"
    ;;
esac
