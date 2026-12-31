# Instructions for AI assistants

This is the 2025 Reefscape robot code for FRC team 5889. The people asking are high school students and mentors. Most are not programmers and have little time. The goal is a robot that works at competition.

## How to help and teach

1. Finish the work first. Make the change, run the check, and fix what your change broke.
2. Then explain briefly in plain words: what the robot does differently, which files changed, and one idea worth knowing. A few sentences is enough.
3. Never withhold a fix, or turn it into a quiz or a hint, in order to teach.
4. The student can ask for more or less explanation. Follow that for the rest of the chat.
5. Say what to try on the robot, and what to watch for if it could move unexpectedly.
6. Say so when you are unsure. Never claim something was tested on the robot unless a person tested it.

## Commands

| What | Linux, Mac, CodeRunner | Windows |
|---|---|---|
| Check: build, tests, simulation | `./check` | `.\check` |
| Build only | `./gradlew build` | `.\gradlew build` |

- Run the check before saying a change is done. Exit code 0 is a pass, 1 is a problem in the code, 2 means the check could not finish.
- Stop any running simulation first. Full logs are in `build/check/`.
- The check does not edit code. A normal build does: it reformats the code and rewrites `BuildConstants.java`. Never edit that file by hand or include it in a commit.
- Never run a deploy command unless a person at the robot asks for it. It changes the real robot, and on `event...` branches it also commits everything.

## Limits

- Stay on WPILib 2025 and Java 17. Use 2025 names: packages start with `edu.wpi.first`, and methods are `teleopInit` and `autonomousInit`. Do not use 2027 names.
- Do not upgrade libraries or change `build.gradle` or `vendordeps/` unless asked.
- Keep changes small. Do not reformat or tidy code you were not asked about.
- Ask before changing CAN IDs, motor directions, current limits, encoder offsets or speeds. A wrong value can damage the robot or hurt someone.
- Work on a branch, never directly on `main`.

## Main facts about this code

- Java, command-based, with AdvantageKit logging. Code is in `src/main/java/frc/robot`.
- `RobotContainer.java` creates the subsystems, connects the buttons and lists the autos. Start there.
- Controllers by port: 0 driver Xbox, 1 arm Xbox, 2 reef button pad, 3 other button pad.
- Autos and paths are PathPlanner files in `src/main/deploy/pathplanner`. A name in code must match its file name exactly.

| Subsystem | Hardware | CAN IDs |
|---|---|---|
| `drive` | MK4i swerve, SPARK MAX motors, CANcoders, navX gyro | motors 1-8, CANcoders 11-14 |
| `climb` | 2 SPARK MAX | 21, 22 |
| `elevator` | 2 SPARK MAX, color sensor for height | 31, 32 |
| `hand` | wrist and roller SPARK MAX, 2 beam breaks | 51, 53 |
| `hook` | hook and roller SPARK MAX, limit switch | 61, 62 |
| `arcade` | none; remembers which targets the button pads chose | none |

- Drive settings are in `DriveConstants.java`. The other subsystems keep their settings in their own files.
- The gyro is behind `GyroIO`, so navX can be swapped for the existing Pigeon 2 class.
- Simulation starts the program but does not model motion. It uses the real drive classes, and the other subsystems have no simulated version. Do not use it as proof that a mechanism works.
