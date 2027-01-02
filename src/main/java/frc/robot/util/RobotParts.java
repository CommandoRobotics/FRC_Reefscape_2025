package frc.robot.util;

import edu.wpi.first.wpilibj.Alert;
import edu.wpi.first.wpilibj.Alert.AlertType;
import frc.robot.Constants;
import frc.robot.Constants.Mode;
import java.util.ArrayList;
import java.util.List;

/**
 * Lets the robot run with parts missing. A part that isn't on the robot is pretended, the same way
 * the simulator does it, so the rest of the code still works.
 */
public final class RobotParts {
  // Alerts stop showing if nothing holds on to them.
  private static final List<Alert> m_alerts = new ArrayList<>();

  private RobotParts() {}

  /**
   * Decides which version of a part's hardware to use.
   *
   * @param name the part's name, for the warning on the dashboard
   * @param installed whether the part is on the robot and plugged in
   * @return REAL for the real part, SIM for the pretend one, or REPLAY for none at all, because the
   *     readings come from a log
   */
  public static Mode chooseHardware(String name, boolean installed) {
    if (Constants.kMode == Mode.REAL && !installed) {
      Alert alert =
          new Alert(name + " is marked as not installed. It won't really move.", AlertType.kWarning);
      alert.set(true);
      m_alerts.add(alert);
      return Mode.SIM;
    }
    return Constants.kMode;
  }
}
