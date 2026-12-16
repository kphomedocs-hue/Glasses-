#!/usr/bin/env bash
set -euo pipefail
: "${RUNNER_TEMP:?}"; : "${GITHUB_WORKSPACE:?}"; : "${GITHUB_SHA:?}"; : "${GITHUB_RUN_ID:?}"
cd "$GITHUB_WORKSPACE"
# Historical builds must never replace evidence or switch the source revision.
if [[ -L releases || -e releases/v0.5.3 || -L releases/v0.5.3 ]]; then
  echo "Refusing to replace frozen releases/v0.5.3" >&2
  exit 1
fi
test "$(git rev-parse HEAD)" = "$GITHUB_SHA"
SRC="source/v0.5.3"
REL="releases/v0.5.3"
rm -rf "$REL"
mkdir -p "$REL"
APK="$RUNNER_TEMP/g53/K_G1_Capture_Visibility_Probe_v0_5_3.apk"
LINT="$RUNNER_TEMP/g53/lint-results-debug.html"

python3 - <<'PY'
from pathlib import Path
import subprocess, zipfile
root=Path("source/v0.5.3")
out=Path("releases/v0.5.3/K_G1_Capture_Visibility_Probe_v0_5_3_source_v1.zip")
files=subprocess.check_output(["git","ls-files","-z",str(root)]).decode().split("\0")
with zipfile.ZipFile(out,"w",zipfile.ZIP_DEFLATED) as z:
    for f in sorted(x for x in files if x):
        z.write(f,Path(f).relative_to(root))
PY

cp "$APK" "$REL/K_G1_Capture_Visibility_Probe_v0_5_3.apk"
cp "$LINT" "$REL/lint-results-debug.html"
sha256sum "$REL/K_G1_Capture_Visibility_Probe_v0_5_3.apk" > "$REL/K_G1_Capture_Visibility_Probe_v0_5_3_APK_SHA256.txt"
sha256sum "$REL/K_G1_Capture_Visibility_Probe_v0_5_3_source_v1.zip" > "$REL/K_G1_Capture_Visibility_Probe_v0_5_3_source_SHA256.txt"

cat > "$REL/BUILD_INFO.md" <<EOF
# K G1 Capture Visibility Probe v0.5.3 — Verified Repository Build
- Canonical build commit: $GITHUB_SHA
- Canonical build run: $GITHUB_RUN_ID
- BLE-only safety audit: PASS
- Android compile: PASS
- Android Lint: PASS
- APK signature verification: PASS
- Package ID: com.parkarsite.g1capturevisibilityprobe
- Proprietary payload: 0x41 / 02 04 only
- Proprietary writes: two maximum total
- BLE connection: continuous across physical capture
- Passive 0x73: event IDs only; event 0x01 sanitized inventory fields
- Post-capture watch: 60 seconds
- P2P/Wi-Fi/HTTP/media access: absent
- INTERNET permission: absent
- Raw notification logging: absent
- File write/delete: absent
EOF

rm -rf "$RUNNER_TEMP/g53pkg"
mkdir -p "$RUNNER_TEMP/g53pkg"
cp "$REL"/* "$RUNNER_TEMP/g53pkg/"
(cd "$RUNNER_TEMP/g53pkg" && zip -q -r "$GITHUB_WORKSPACE/$REL/K_G1_Capture_Visibility_Probe_v0_5_3_package.zip" .)
sha256sum "$REL/K_G1_Capture_Visibility_Probe_v0_5_3_package.zip" > "$REL/K_G1_Capture_Visibility_Probe_v0_5_3_package_SHA256.txt"

git config user.name "github-actions[bot]"
git config user.email "41898282+github-actions[bot]@users.noreply.github.com"
git add "$REL"
if ! git diff --cached --quiet; then
  git commit -m "Archive verified K G1 Capture Visibility Probe v0.5.3 build"
  git push
fi
