#!/bin/sh
# Compile the Java engine and compare its numeric/control/plot kernels with the Python reference (kernels.txt).
# Usage: tools/check_kernels.sh [quiet]
cd "$(dirname "$0")/.." || exit 1
if grep -rnE '\b(List|Map|Set)\.(of|copyOf)\(|\.repeat\(|\.isBlank\(|\.strip(Leading|Trailing)?\(\)|\.lines\(\)|Files\.(readString|writeString)|\.toList\(\)|Optional\.[a-z]+\(\)\.isEmpty|\.takeWhile\(|\.dropWhile\(' engine/src/main; then
  echo "API lint failed: the lines above use APIs missing on Android API 26"; exit 3
fi
java tools/CompileRun.java com.labscript.engine.KernelCheck engine/src/test/resources/kernels.txt "$@"
