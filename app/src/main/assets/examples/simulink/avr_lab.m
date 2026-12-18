% PS 8 style run: AVR loop in examples/simulink/avr.mdl (load the .mdl file into the app's folder first)
Ka = 10; Ta = 0.1; Te = 0.4; Tg = 1; Tr = 0.05;   % block parameters are read from the workspace
sim('avr');                                       % draws the "avr/Terminal Voltage" scope, writes tout and vt
figure; plot(tout, vt); grid on; xlabel('t (s)'); ylabel('V_t (pu)');
fprintf('final value %.4f, peak %.4f\n', vt(end), max(vt));
