# Syllabus: Control System Lab (S6, EEE)

Source: `S6.pdf`, "Semester S6, Control System Lab (EE Branch)", pages 50 to 57. Text is copied from the syllabus; the **LabScript** column is added.
Scope key: **S** = software experiment, run in LabScript. **H** = hardware experiment, out of scope.

| Item | Value |
|---|---|
| Course code | PCEEL607 |
| Teaching hours/week (L:T:P:R) | 0:0:3:0 |
| Credits | 2 |
| CIE marks | 50 |
| ESE marks | 50 |
| Exam hours | 2 Hrs. 30 Min. |
| Prerequisites | PCEET302 / PCEET601 |
| Course type | Lab |

## Course objectives
1. To make the students learn how to determine the parameters experimentally and model the given system.
2. To make the students learn the experimental determination of responses of dynamic systems and analyse its behaviour.
3. To make the students learn the different analysis and controller design tools using appropriate simulation software.

## Experiments
**Note:** 1. A minimum of 12 experiments are compulsory. 2. Experiment No. 11, 12, and 13 are mandatory.

| No. | Experiment | LabScript |
|---|---|---|
| 1 | **Transfer Function and State Space Modelling of Armature and Field Controlled DC Motor.** Objective: Obtain the transfer function and state space model of the armature and field-controlled DC motor by experiment. | H |
| 2 | **Transfer function of A.C. Servo motor.** Objective: Obtain the transfer function of AC Servo motor by experiment. | H |
| 3 | **Synchro Transmitter and Receiver for open loop position control.** Objective: a) Plot the characteristics of synchro. Error study of the synchro transmitter and receiver pair as a simple open loop position control in Direct mode and Differential mode. | H |
| 4 | **Step response and frequency response of a second order system realised using passive components.** Objective: Design a second order (RLC network) system to analyse the following: a. The effect of damping factor (0<ξ<1, ξ=1, ξ>1) for a step input. b. Verification of the delay time, rise time, peak overshoot and settling time with the theoretical values for 0<ξ<1. c. Effect of damping ratio on frequency response. d. Verification of resonant peak, resonant frequency and bandwidth for 0<ξ<1. | H |
| 5 | **Realisation of lead compensator.** Objective: Design, set up and analyse the gain and phase plots of a lead compensator by hardware experimentation using i) passive elements and ii) active components. | H |
| 6 | **Realisation of lag compensator.** Objective: Design, set up and analyse the gain and phase plots of a lag compensator by hardware experimentation using: i) passive elements and ii) active components. | H |
| 7 | **Performance of a typical process control system.** Objective: Study of performance characteristics and response analysis of a typical temperature/Flow/Level control system. | H |
| 8 | **System Identification and Modeling.** Objective: Obtain the frequency response and identify the transfer function of the given system (black box). | H |
| 9 | **Step response and frequency response of a second order system using simulation.** Objective: To analyse the response of the second order system (in experiment 1) using (MATLAB/SCILAB/similar softwares): a. The effect of damping factor (0<ξ<1, ξ=1, ξ>1) for a step input. b. Comparison of the delay time, rise time, peak overshoot and settling time with the experimental values for 0<ξ<1. c. The effect of damping ratio on frequency response. d. Comparison of resonant peak, resonant frequency and bandwidth with the experimental values for 0<ξ<1. | S |
| 10 | **Performance Analysis using Root-Locus and frequency Response Methods in MATLAB/SCILAB/similar softwares.** Objective: 1. Plot the i) root locus ii) Bode plot and iii) Nyquist plot and iv) Nichols chart for the given transfer functions and analyse the following. *Root Locus:* a. Determine the critical gain, frequency of oscillation at critical gain. b. The effect of gain, K on the stability. c. Determine the gain corresponding to a given damping ratio and obtain the step response of the system for the corresponding gain. d. The effect of the addition of poles and zeros on the given system. *Frequency response:* e. Determination of Gain Margin and Phase Margin (stable and unstable, minimum/non-minimum phase system). f. The effect of controller gain K on the stability margin. g. The effect of the addition of poles and zeros on the given system (especially the poles at origin). h. Determine the stability of a given minimum and non-minimum phase system using Nyquist stability criterion. i. Determine the bandwidth of a given system from open loop frequency response using Nichols chart. | S |
| 11 | **Design of lag, lead and lag-lead compensator using root locus.** Objective: Design a suitable compensator for the given system to satisfy the given time domain specifications using MATLAB/SCILAB/similar software. **(Mandatory)** | S |
| 12 | **Design of lag, lead and lag-lead compensator using frequency response.** Objective: Design a suitable compensator for the given system to satisfy the given frequency domain specifications using MATLAB/SCILAB/similar software. **(Mandatory)** | S |
| 13 | **State Space Model, Analysis and Controller Design.** Objective: Analyse the given system (eg. DC Servo motor modelled in experiment no. 1 for speed control) in state space and design a controller by pole-placement technique using MATLAB/SCILAB/similar software. a. Determine the open loop stability, controllability and observability. b. Design a state-feedback controller by pole-placement technique for a given specification. **(Mandatory)** | S |
| 14 | **PID Controller Design.** Objective: Design a PID controller for the given system (eg. DC Servo motor modelled in experiment no. 1 for position control) using SIMULINK/MATLAB based tool boxes. a. Design of P, PI, PD, PID controller using the Ziegler-Nichols method. b. Design of a suitable controller (P/PI/PD/PID) to meet the desired specifications using root locus/frequency response. | S (Simulink part not supported) |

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
| CO1 | Identify and conduct suitable experiments to determine the parameters to model a physical system. | K3 |
| CO2 | Conduct suitable experiments and determine the performance specifications. | K3 |
| CO3 | Analyse a linear continuous time system model using simulation tools. | K3 |
| CO4 | Design suitable controllers/compensators to meet the performance requirements using simulation tools. | K5 |

K1 Remember, K2 Understand, K3 Apply, K4 Analyse, K5 Evaluate, K6 Create.

### CO-PO mapping (1 slight, 2 moderate, 3 substantial)
| | PO1 | PO2 | PO3 | PO4 | PO5 | PO6 | PO7 | PO8 | PO9 | PO10 | PO11 | PO12 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| CO1 | 3 | 3 | 2 | 2 | 2 | 3 | 3 | 3 | 3 | 2 | 3 | 2 |
| CO2 | 3 | 3 | 2 | 2 | 2 | 3 | 3 | 3 | 3 | 2 | 3 | 2 |
| CO3 | 3 | 3 | 2 | 2 | 2 | 3 | 3 | 3 | 3 | 2 | 3 | 2 |
| CO4 | 3 | 3 | 3 | 3 | 3 | 3 | 3 | 3 | 3 | 2 | 3 | 2 |

## Books
**Text books**
1. Modern Control Engineering, Katsuhiko Ogata, Pearson, 5th edition, 2009.
2. Control Systems Engineering, Norman S. Nise, Wiley, 5th edition, 2009.
3. Control Systems Engineering, I. J. Nagrath and M. Gopal, New Age, 5th edition, 2009.

**Reference books**
1. Automatic Control Systems, Kuo B. C., Prentice Hall of India.
2. Control Systems Principles and Design, Gopal M., Tata McGraw Hill.
3. Modern Control Systems, Dorf R. C. and Bishop R. H., Pearson Education India.

## Engine coverage
See `LAB_COVERAGE.md` for how each software experiment (9 to 14) runs in the engine.
