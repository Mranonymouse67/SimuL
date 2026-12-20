#!/bin/sh
# Cases copied from photographs of a real MATLAB 7.10.0 (R2010a) Command Window: the only real-MATLAB reference in the project.
# See docs/R2010A_CAPTURES.md. Same case format as goldens.txt.
# Also runs captures_lab.txt (written by tools/ingest_capture.py from a real lab capture; absent until one is ingested).
# Usage: tools/check_captures.sh [quiet]
cd "$(dirname "$0")/.." || exit 1
rc=0
for f in engine/src/test/resources/captures.txt engine/src/test/resources/captures_lab.txt; do
  [ -f "$f" ] || continue
  printf "%s: " "$(basename "$f")"
  java tools/CompileRun.java com.labscript.engine.GoldenRunner "$f" "$@" || rc=1
done
exit $rc
