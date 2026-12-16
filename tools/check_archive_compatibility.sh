#!/usr/bin/env bash
# Requires the pinned historical Git object. No fetch, package installation or network access.
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
base=58147d22dbb5175161171b5562aa0c41bda50a94
store=source/g1-shared-workflow/src/com/parkarsite/g1/workflow/MixedMediaRecoveryStore.java
git show "$base:$store" > "$work/MixedMediaRecoveryStore.java"
echo "0ce427f50473031e8f49d6aefdd096029579088797e0ec77156b6db48e6d6b92  $work/MixedMediaRecoveryStore.java" | sha256sum -c -
if command -v javac >/dev/null; then
  compiler=(javac --release 17)
else
  compiler=(java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17)
fi
"${compiler[@]}" -d "$work/mm2" "$work/MixedMediaRecoveryStore.java" tools/ArchiveCompatibilityCheck.java
"${compiler[@]}" -d "$work/current" "$store" tools/ArchiveCompatibilityCheck.java
java -cp "$work/mm2" ArchiveCompatibilityCheck write "$work/archive"
java -cp "$work/current" ArchiveCompatibilityCheck upgrade "$work/archive"
snapshot() {
  find "$work/archive" -type f -print0 | sort -z | xargs -0 sha256sum
}
snapshot > "$work/before"
java -cp "$work/mm2" ArchiveCompatibilityCheck downgrade "$work/archive"
snapshot > "$work/after"
diff -u "$work/before" "$work/after"
echo "PASS 24 historical MM2 cases, cross-zone recovery, MM3 coexistence and tested downgrade rejection"
