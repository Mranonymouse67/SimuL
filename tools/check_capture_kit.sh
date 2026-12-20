#!/bin/sh
# Self-test of the lab capture kit: runs tools/lab_capture/lab_capture.m in the engine, then ingests the text it produced into a temp folder.
# The text is ENGINE output, not real R2010a output, so every case must reproduce (any diff means the kit or the ingest tool is broken).
# It never writes into the project's resources. Usage: tools/check_capture_kit.sh
cd "$(dirname "$0")/.." || exit 1
python3 tools/lab_capture/build_kit.py >/dev/null || exit 1
git diff --quiet tools/lab_capture/lab_capture.m 2>/dev/null || true
rm -f tools/lab_capture/capture.txt
java tools/CompileRun.java com.labscript.engine.RunScript tools/lab_capture lab_capture strict >/dev/null 2>&1
n=$(grep -c '^@@CASE' tools/lab_capture/capture.txt 2>/dev/null); e=$(grep -c '^@@END' tools/lab_capture/capture.txt 2>/dev/null)
grep -q '^@@DONE' tools/lab_capture/capture.txt || { echo "kit run did not finish (no @@DONE)"; rm -f tools/lab_capture/capture.txt; exit 1; }
tmp=$(mktemp -d)
python3 tools/ingest_capture.py tools/lab_capture/capture.txt --out "$tmp" | tail -2
rm -f tools/lab_capture/capture.txt
ok=$(grep -c '^@@CASE' "$tmp/captures_lab.txt"); bad=$(grep -c '^@@CASE' "$tmp/captures_lab_todo.txt")
echo "kit cases $n, ends $e, ingested ok $ok, differing $bad"
rm -rf "$tmp"
[ "$n" = "$e" ] && [ "$bad" = "0" ] && [ "$ok" = "$n" ] && echo "capture kit self-test passes" || { echo "capture kit self-test FAILED"; exit 1; }
