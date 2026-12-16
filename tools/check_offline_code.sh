#!/usr/bin/env bash
# Developer checks only. Never discover and run arbitrary suites or install packages.
set -euo pipefail
cd "$(dirname "$0")/.."
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
mkdir "$work/classes"
roots=(modules apps/site-capture/src source/g1-shared-workflow source/g6a-core
       source/g6a-recovery-core source/g6a-identity-core
       lab/virtual-aimb-g1/src lab/virtual-aimb-g1/selftest)
mapfile -d '' -t sources < <(find "${roots[@]}" -type f -name '*.java' -print0)
sources+=(source/v0.6.8.5/app/src/main/java/com/parkarsite/g6ap2pdiag685/DiagnosticSafetyRules.java
          source/v0.6.8.6/app/src/main/java/com/parkarsite/g6apeerdiag686/DiagnosticSafetyRules.java)
if command -v javac >/dev/null; then
  javac --release 17 -d "$work/classes" "${sources[@]}"
else
  # Some modular JDK images include jdk.compiler without javac or ct.sym.
  java -m jdk.compiler/com.sun.tools.javac.Main -source 17 -target 17 -d "$work/classes" "${sources[@]}"
fi
suites=(
  g1.protocol.AimbG1ProtocolSelfTest g1.storage.DailyNumberingSelfTest
  g1.network.LocalNetworkPolicySelfTest g1.diagnostics.DiagnosticSanitizerSelfTest
  g1.ledger.SyncLedgerSelfTest g1.workflow.ContractSelfTest g1.workflow.ControllerSelfTest
  g1.workflow.HostSharedWorkflowSelfTest g1.workflow.MixedMediaRecoverySelfTest
  g1.sitecapture.OfflineCoreSelfTest g6a.CoreSelfTest g6a.recovery.RecoveryImportSelfTest
  g6a.identity.PeerIdentitySelfTest g6ap2pdiag685.LegacyV685ComparisonSelfTest
  g6apeerdiag686.LegacyV686ComparisonSelfTest g1.virtual.VirtualScenarioSelfTest
  g1.virtual.VirtualRemainingScenarioSelfTest g1.virtual.VirtualRedTeamSelfTest
  g1.virtual.VirtualPhase2RedTeamSelfTest
)
for suite in "${suites[@]}"; do
  java -Djava.io.tmpdir="$work" -cp "$work/classes" "com.parkarsite.$suite" | tee -a "$work/log"
done
python3 - "$work/log" <<'PY'
from pathlib import Path
import sys
expected = [f'VGL-{group:02d}-{case:02d} OFFLINE_ASSERTIONS_PASS'
            for group in range(1, 13) for case in range(1, 9)]
actual = sorted(line for line in Path(sys.argv[1]).read_text().splitlines()
                if 'OFFLINE_ASSERTIONS_PASS' in line)
if expected != actual:
    sys.exit("Missing, extra or duplicate simulator results")
PY
python3 -B tools/test_g6a_consumptive_recovery_lab.py
python3 -B tools/test_validate_g1_report.py
echo "Offline checks passed for ${#suites[@]} JVM suites, 96 scenario IDs and both Python suites."
