#!/bin/sh
# Regression cases for the lab-driven additions (complex linear algebra, place/lqr/initial/stepinfo/allmargin/bandwidth, zpk, nichols, fzero, ...).
# Expected outputs are snapshots of results first checked against NumPy/SciPy (see docs/LAB_COVERAGE.md). Same case format as goldens.txt.
# Runs engine/src/test/resources/extras.txt and every extras_*.txt (one per work session, so sessions never edit the same file).
# Usage: tools/check_extras.sh [quiet]
cd "$(dirname "$0")/.." || exit 1
rc=0
for f in engine/src/test/resources/extras.txt engine/src/test/resources/extras_*.txt; do
  [ -f "$f" ] || continue
  printf '%s: ' "$(basename "$f")"
  java tools/CompileRun.java com.labscript.engine.GoldenRunner "$f" "$@" || rc=1
done
exit $rc
