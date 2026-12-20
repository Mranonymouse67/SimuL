#!/bin/sh
# Runs every lab-manual experiment script in examples/experiments through the engine and compares each printed
# 'KEY name values' line with an independent NumPy/SciPy calculation (examples/experiments/verify_numpy.py).
# Needs Java 17+ (jdk.compiler) and python3 with numpy and scipy. Usage: tools/check_experiments.sh [--table]
cd "$(dirname "$0")/.." || exit 1
python3 examples/experiments/compare_engine_numpy.py "$@"
