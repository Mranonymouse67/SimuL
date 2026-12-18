#!/bin/sh
# Regression cases for the lab-driven additions (complex linear algebra, place/lqr/initial/stepinfo/allmargin/bandwidth, zpk, nichols, fzero, ...).
# Expected outputs are snapshots of results first checked against NumPy/SciPy (see docs/LAB_COVERAGE.md). Same case format as goldens.txt.
# Usage: tools/check_extras.sh [quiet]
cd "$(dirname "$0")/.." || exit 1
java tools/CompileRun.java com.labscript.engine.GoldenRunner engine/src/test/resources/extras.txt "$@"
