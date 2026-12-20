function lc_run(lc_code)
% Runs one capture case in this function's own workspace. Errors print as the Command Window shows them: '??? ' + message + blank line.
format short; format loose; warning('on','all');
eval(lc_code, 'fprintf(''??? %s\n\n'', lasterr)');
