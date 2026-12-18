# Reference engine

The working Python implementation and executable specification for the Java port. It is not shipped on the device. It needs Python and NumPy.

- `labscript/`: the engine (see `labscript/FUNCTIONALITY.md`).
- `run_tests.py`: 12 test groups covering display, column wrapping, R2010a error text, language, function files, polynomials and linear algebra, transfer functions, time response, frequency response and margins, root locus, the plotting model, ODE and miscellaneous. Run `python3 reference-python/run_tests.py` (12/12 pass).
