# Syllabus: Power System Lab (S6, EEE)

Source: `S6.pdf`, "Semester S6, Power System Lab", pages 58 to 62. Text is copied from the syllabus; the **LabScript** column is added.
Scope key: **S** = software experiment, run in LabScript. **H** = hardware experiment, out of scope. The PDF lists experiments 1 to 10 under "Software" and 11 to 20 under "Hardware".

| Item | Value |
|---|---|
| Course code | PCEEL609 |
| Teaching hours/week (L:T:P:R) | 0:0:2:0 |
| Credits | 1 |
| CIE marks | 50 |
| ESE marks | 50 |
| Exam hours | 2 Hrs. 30 Min. |
| Prerequisites | PCEET501 |
| Course type | Lab |

## Course objectives
1. To encourage students learn through analytical problem solving and practical implementation.
2. To motivate the students for self-learning.
3. To make them ready for practical implementation of the knowledge that they have gained from theory.

## Experiments
### Software
| No. | Experiment | LabScript |
|---|---|---|
| 1 | **Y-Bus formulation.** Aim: (i) To formulate the bus admittance matrix of the given power system from its single line diagram, using basic MATLAB programming. (ii) To incorporate changes in basic topology. | S |
| 2 | **Transmission Line Modelling: ABCD constants.** Aim: (i) To model the given medium transmission line using nominal T and nominal pi representation and to derive the ABCD constants using basic MATLAB programming. | S |
| 3 | **Load Flow Analysis: Gauss-Siedel Method, Newton-Raphson Method, Fast Decoupled Method.** Aim: (i) To conduct load flow analysis using Gauss-Siedel method, Newton-Raphson method, Fast Decoupled method and to study the effect of change in load/generation schedule. | S |
| 4 | **Load Flow Analysis: Gauss-Siedel Method, Newton-Raphson Method, Fast Decoupled Method.** Aim: (i) To conduct load flow analysis using Gauss-Siedel method, Newton-Raphson method, Fast Decoupled method and to study the effect of change in real power/reactive power limits. | S |
| 5 | **Short Circuit Analysis: Symmetrical Faults and Unsymmetrical Faults.** Aim: (i) To conduct short circuit analysis for symmetrical and unsymmetrical faults. | S |
| 6 | **Transient Stability Analysis.** Aim: To conduct transient stability analysis of a given system and plot suitable graphs using MATLAB Simulink or dedicated software (if available). | S (Simulink not supported) |
| 7 | **Automatic Generation Control: Single Area, Two Area.** Aim: To implement Automatic Generation Control in MATLAB Simulink. | S (Simulink not supported) |
| 8 | **Automatic Voltage Regulator.** Aim: To implement Automatic Voltage Regulator in MATLAB Simulink. | S (Simulink not supported) |
| 9 | **Ferranti Effect and Reactive Power Compensation.** Aim: (i) To exhibit Ferranti effect in a lightly loaded long transmission line in MATLAB Simulink and to show the effect of reactive power compensation. (ii) To calculate Surge Impedance Loading of the line. | S (Simulink not supported) |
| 10 | **Plot the IV characteristics of a PV module and determine Maximum Power Point.** Aim: To plot the IV characteristics of a PV module in MATLAB Simulink and determine the Maximum Power Point. | S (Simulink not supported) |

### Hardware
| No. | Experiment | LabScript |
|---|---|---|
| 11 | High Voltage Testing: Power frequency / impulse. | H |
| 12 | High Voltage Testing: DC. | H |
| 13 | **Relay Testing: Over current Relay / Earth Fault (Electromechanical / Static / Numerical).** Aim: To draw the characteristics of the given relay. | H |
| 14 | **Relay Testing: Voltage relay / Impedance Relay (Electromechanical / Static / Numerical).** Aim: To draw the characteristics of the given relay. | H |
| 15 | **Insulation Testing: LT & HT Cable.** Aim: To determine the insulation resistance of the given LT & HT cable. | H |
| 16 | **Testing of CT and PT.** Aim: To conduct ratio test of the given CT and PT. | H |
| 17 | **Testing of transformer oil.** Aim: To determine the dielectric strength of the given sample of transformer oil. | H |
| 18 | **Testing of dielectric strength of solid insulating materials.** Aim: To determine the dielectric strength of the solid insulating material given. | H |
| 19 | **Testing of dielectric strength of air.** Aim: To determine the dielectric strength of air. | H |
| 20 | **Power factor improvement.** Aim: To calculate the power factor of the given RL series circuit (transmission line) and design the capacitance required to improve the power factor to the desired value. | H |

## Course assessment method (CIE 50 marks, ESE 50 marks)
**Continuous Internal Evaluation (50):** attendance 5; preparation/pre-lab work, experiments, viva and timely completion of lab reports/record (continuous assessment) 25; internal examination 20.

**End Semester Examination (50):** procedure/preparatory work/design/algorithm 10; conduct of experiment/execution of work/troubleshooting/programming 15; result with valid inference/quality of output 10; viva voce 10; record 5.

- Submission of record: students are allowed for the end semester examination only upon submitting the duly certified record.
- Endorsement by external examiner: the external examiner shall endorse the record.

**Continuous assessment (25 marks):** preparation and pre-lab work 7 (pre-lab assignments or quizzes; understanding of theory). Conduct of experiments 7 (procedure and execution; skill proficiency; teamwork). Lab reports and record keeping 6 (quality of reports; timely submission). Viva voce 5 (oral examination). The final marks for preparation, conduct of experiments, viva and record are the average over all the specified experiments.

**End semester evaluation (50 marks):** procedure/preliminary work/design/algorithm 10 (procedure understanding and description; preliminary work and planning; algorithm development; creativity and logic). Conduct of experiment/execution of work/programming 15 (setup and execution). Result with valid inference/quality of output 10 (accuracy of results; analysis and interpretation). Viva voce 10. Record 5 (completeness, clarity and accuracy).

## Course outcomes
| CO | Outcome | Bloom's level |
|---|---|---|
| CO1 | Develop mathematical models and conduct steady state and transient analysis of power system networks using standard / dedicated software. | K3 |
| CO2 | Conduct appropriate tests for any power system component as per standards to analyse their performance. | K3 |

K1 Remember, K2 Understand, K3 Apply, K4 Analyse, K5 Evaluate, K6 Create.

The CO-PO mapping table (CO1 and CO2 each correlate "3" with nine program outcomes) is left out: its blank cells are lost in the PDF text, so the columns cannot be matched reliably.

## Engine coverage
See `LAB_COVERAGE.md` for how each software experiment (1 to 10) runs in the engine.
