# FRC 5889 robot code, WPILib 2026

Starts from WPILib's Command Robot template, with AdvantageKit for logging. CodeRunner's guides add the parts of the robot.

- `RobotContainer.java` has SLOT lines. Each part keeps its code under its own slots, so parts can
  be added in any order, by several people at once.
- Each part has its own folder under `subsystems/`. Its `...Constants.java` has `kInstalled`. Set it
  to `false` to run the robot without that part: it's pretended, and the dashboard says so.
- Controllers: driver in slot 0, operator in slot 1. The button slots say which buttons are taken.
- Logs: the robot writes them to a USB stick, in a folder named `logs`. Open one in AdvantageScope,
  or set `kReplayLog` in `Constants.java` to play it back through the code on a laptop.
  Untick every box in WPILib's simulation popup when replaying.
