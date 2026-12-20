# S3 requests for files S3 does not own

- `Ops.cat` (vertcat/horzcat): allow multi-row char arrays (several Octave cases build expected values with `['ab';'cd']`). Many S3 cases (num2str#219, strtrim#88, int2str#109, isequal#367...) stop at `vertcat: Multi-row char arrays are not supported`. The engine itself can hold multi-row char (num2str now returns it).
- `Ops`/`Values`: N-dimensional arrays (repmat, fliplr, flipud, cat cases): not needed by the syllabus, keep unsupported.
