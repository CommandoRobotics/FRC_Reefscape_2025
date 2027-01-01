package frc.robot.util;

import edu.wpi.first.wpilibj.Alert;
import edu.wpi.first.wpilibj.Alert.AlertType;
import edu.wpi.first.wpilibj.RobotBase;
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
   * Decides whether to use a part's real motors and sensors.
   *
   * @param name the part's name, for the warning on the dashboard
   * @param installed whether the part is on the robot and plugged in
   * @return true for the real part, false for the pretend one
   */
  public static boolean useRealHardware(String name, boolean installed) {
    if (RobotBase.isReal() && !installed) {
      Alert alert =
          new Alert(name + " is marked as not installed. It won't really move.", AlertType.kWarning);
      alert.set(true);
      m_alerts.add(alert);
    }
    return RobotBase.isReal() && installed;
  }
}
