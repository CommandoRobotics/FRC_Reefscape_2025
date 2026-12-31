# The robot check

Run `./check` in CodeRunner or on Linux or Mac, and `.\check` on Windows. GitHub runs the same thing on every pull request and on `main`.

It builds the code, runs any tests, starts the robot program in simulation, then runs auto and teleop for 4 seconds each. It ends with PASS, FAIL or COULD NOT CHECK, and says what to do.

- Auto runs whichever auto is the default on the dashboard, not every auto. Teleop runs with nobody touching the controllers.
- It cannot notice code that freezes after startup, such as a loop that never ends in teleop. It does notice one in startup code.
- On a Mac, the robot program may wait for camera permission, because `Robot.java` starts a camera. The check then says COULD NOT CHECK. Allow the camera and run it again.
- Warnings are errors the robot program reported without crashing. They do not fail the check.
- It never reformats code, and it puts `BuildConstants.java` back as it was.

## Copying it to the 2027 robot repo

Copy these files, keeping their folders: `check`, `check.bat`, `tools/RobotCheck.java`, `tools/README.md`, `.gitattributes`, `.github/workflows/robot-check.yml` and `AGENTS.md`.
On a Mac or Linux computer, run `git update-index --chmod=+x check` after adding them.

The 2027 values below come from comparing WPILib 2027 beta files. None have been run with this check yet.

| File | Line | 2025 | 2027 |
|---|---|---|---|
| `check` and `check.bat` | `WPILIB_YEAR` | 2025 | 2027 (confirm the installer's folder name) |
| `check` and `check.bat` | `JAVA_VERSION` | 17 | 25 |
| `robot-check.yml` | `java-version` | 17 | 25 |
| `RobotCheck.java` | `SIM_TASK` | `simulateExternalJavaRelease` | `simulateExternalJava` |
| `RobotCheck.java` | `NATIVE_LIBS` | `build/jni/release` | look in `build/jni` after a build |
| `RobotCheck.java` | `AUTO`, `TELEOP`, `DISABLED` | `>autonomous` true or false | `>robotMode` (a number) and `>opMode`; `confirmed` must change to match |
| `RobotCheck.java` | `STARTED_MESSAGE` and crash messages | WPILib 2025 wording | confirm by testing a crash on purpose |
| `RobotCheck.java` | `GENERATED_FILE` | tracked in Git | better not tracked at all in 2027 |
| `RobotCheck.java` | `spotlessApply` | used by this repo | remove if the new project has no Spotless |
| `AGENTS.md` | Limits, Main facts | this robot | rewrite, and list the 2027 names such as `teleopStart` |

After copying, test it three ways before trusting it: on good code, with a missing semicolon, and with a crash in `RobotContainer`. A check that cannot fail is worse than none.
