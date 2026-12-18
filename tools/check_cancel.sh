#!/bin/sh
# Compile the engine and check that a running command can be cancelled (loops, ode45) and the session survives.
cd "$(dirname "$0")/.." || exit 1
java tools/CompileRun.java com.labscript.engine.CancelCheck "$@"
