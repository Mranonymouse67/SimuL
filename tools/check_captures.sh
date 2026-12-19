#!/bin/sh
# Cases copied from photographs of a real MATLAB 7.10.0 (R2010a) Command Window: the only real-MATLAB reference in the project.
# See docs/R2010A_CAPTURES.md. Same case format as goldens.txt.
# Usage: tools/check_captures.sh [quiet]
cd "$(dirname "$0")/.." || exit 1
java tools/CompileRun.java com.labscript.engine.GoldenRunner engine/src/test/resources/captures.txt "$@"
