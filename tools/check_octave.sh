#!/bin/sh
# Run the Octave-derived cases (engine/src/test/resources/octave and pkgcontrol).
# Usage: tools/check_octave.sh [fn=NAME] [v]
# Cases that passed when last recorded are in engine/src/test/resources/octave_pass/ (one file per function, so sessions do
# not edit the same file). The run exits 1 if one of them stops passing.
# After fixing a function, record its new passes:  tools/check_octave.sh fn=NAME write-baseline=engine/src/test/resources/octave_pass
cd "$(dirname "$0")/.." || exit 1
BASE=engine/src/test/resources/octave_pass
[ -d "$BASE" ] && B="baseline=$BASE"
java tools/CompileRun.java com.labscript.engine.OctaveRunner engine/src/test/resources/octave engine/src/test/resources/pkgcontrol $B "$@"
