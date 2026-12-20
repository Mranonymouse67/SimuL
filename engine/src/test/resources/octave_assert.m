function assert(obs, expected, tol)
% assert for the Octave test cases: assert(cond), assert(obs,exp), assert(obs,exp,tol). tol>0 absolute, tol<0 relative.
if nargin == 1
  if isempty(obs) || ~all(obs(:)), error('ASSERT: condition failed'); end
  return
end
if ischar(expected) && ~ischar(obs)
  if isempty(obs) || ~all(obs(:)), error('ASSERT: condition failed'); end
  return
end
if nargin < 3, tol = 0; end
if ischar(expected)
  if ~(ischar(obs) && isequal(obs, expected)), error('ASSERT: string mismatch'); end
  return
end
if iscell(expected) || isstruct(expected)
  if ~isequal(obs, expected), error('ASSERT: cell or struct mismatch'); end
  return
end
if ischar(obs) || iscell(obs) || isstruct(obs), error('ASSERT: class mismatch'); end
if ~isequal(size(obs), size(expected)), error('ASSERT: size mismatch'); end
o = obs(:); e = expected(:);
if isempty(o), return; end
mo = isnan(o); me = isnan(e);
if any(mo ~= me), error('ASSERT: NaN mismatch'); end
o = o(~mo); e = e(~me);
io = isinf(o); ie = isinf(e);
if any(io ~= ie), error('ASSERT: Inf mismatch'); end
if any(io) && any(o(io) ~= e(ie)), error('ASSERT: Inf sign mismatch'); end
o = o(~io); e = e(~ie);
if isempty(o), return; end
if tol == 0
  if any(o ~= e), error('ASSERT: value mismatch (exact)'); end
else
  d = abs(o - e);
  if tol < 0
    d = d ./ abs(e); d(e == 0 & o == 0) = 0;
  end
  if any(d > abs(tol)), error('ASSERT: value mismatch (max error %g)', max(d)); end
end
