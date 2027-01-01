package frc.robot.subsystems.testguidenewarm;

import org.littletonrobotics.junction.AutoLog;

/**
 * What the test_guide_new_arm code needs from its hardware. There are two versions: {@link
 * TestGuideNewArmIOSpark} talks to the real motor and {@link TestGuideNewArmIOSim} pretends to be
 * one.
 */
public interface TestGuideNewArmIO {
  @AutoLog
  public static class TestGuideNewArmIOInputs {
    public double angleDeg = TestGuideNewArmConstants.kStartAngleDeg;
    public double velocityDegPerSec = 0.0;
    public double appliedVolts = 0.0;
    public double currentAmps = 0.0;
  }

  /** Reads the sensors. Called once per loop. */
  public default void updateInputs(TestGuideNewArmIOInputs inputs) {}

  /** Runs the motor. Positive volts raise the arm. */
  public default void setVoltage(double volts) {}
}
