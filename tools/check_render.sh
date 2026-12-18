#!/bin/sh
# Compile the engine and run the figure-renderer checks (geometry of every kernel-suite figure, transforms, zoom, pick, text).
cd "$(dirname "$0")/.." || exit 1
java tools/CompileRun.java com.labscript.engine.RenderCheck engine/src/test/resources/kernels.txt "$@"
