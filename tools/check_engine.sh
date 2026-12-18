#!/bin/sh
# Compile the Java engine and run all golden cases. Needs only a Java 17+ runtime that includes jdk.compiler.
# Usage: tools/check_engine.sh [quiet]
cd "$(dirname "$0")/.." || exit 1
# Android API 26 lacks many post-Java-8 library methods; the engine must not use them (language features are fine).
if grep -rnE '\b(List|Map|Set)\.(of|copyOf)\(|\.repeat\(|\.isBlank\(|\.strip(Leading|Trailing)?\(\)|\.lines\(\)|Files\.(readString|writeString)|\.toList\(\)|Optional\.[a-z]+\(\)\.isEmpty|\.takeWhile\(|\.dropWhile\(' engine/src/main; then
  echo "API lint failed: the lines above use APIs missing on Android API 26"; exit 3
fi
java tools/CompileRun.java com.labscript.engine.GoldenRunner engine/src/test/resources/goldens.txt "$@"
