#!/bin/sh
# Workspace panel rows (Session.workspace) against what the R2010a Workspace window showed in the lab photographs.
cd "$(dirname "$0")/.." || exit 1
java tools/CompileRun.java com.labscript.engine.WorkspaceCheck "$@"
