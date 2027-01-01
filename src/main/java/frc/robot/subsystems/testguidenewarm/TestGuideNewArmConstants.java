package frc.robot.subsystems.testguidenewarm;

/**
 * Every number that describes the test_guide_new_arm lives here, so nothing has to be hunted down later.
 *
 * <p>Angles are in degrees. 0 is the arm pointing straight out, 90 is straight up, and negative
 * angles are below horizontal.
 */
public final class TestGuideNewArmConstants {
  private TestGuideNewArmConstants() {}

  // GUIDE: motor-id
  /** CAN ID of the SPARK MAX that turns the arm. */
  public static final int kMotorCanId = 0;

  // GUIDE: gear-ratio
  /** Motor turns for one full turn of the arm. */
  public static final double kGearRatio = 0.0;

  // GUIDE: arm-size
  /** From the pivot to the far end of the arm, in inches. */
  public static final double kArmLengthInches = 0.0;

  /** Weight of everything that swings, in pounds. */
  public static final double kArmWeightPounds = 0.0;

  // GUIDE: limits
  /** Lowest angle the arm may go to. The motor controller stops it there. */
  public static final double kMinAngleDeg = 0.0;

  /** Highest angle the arm may go to. */
  public static final double kMaxAngleDeg = 0.0;

  // GUIDE: start-angle
  /** Where the arm rests when the robot is switched on. The code can't check this. */
  public static final double kStartAngleDeg = 0.0; // not set

  // GUIDE: positions
  /** Tucked inside the robot for driving. */
  public static final double kStowAngleDeg = 0.0; // not set

  // GUIDE: current-limit
  /** Most current the motor may draw, in amps. Lower is gentler when something jams. */
  public static final int kCurrentLimitAmps = 20;

  // GUIDE: speed
  /** Fastest the arm may turn, in degrees per second. */
  public static final double kMaxSpeedDegPerSec = 90.0;

  /** How quickly it may speed up and slow down, in degrees per second, per second. */
  public static final double kMaxAccelDegPerSecSq = 180.0;

  // GUIDE: gains
  /** Volts that hold the arm still when it points straight out. */
  public static final double kG = 0.0;

  /** Volts for each degree per second of speed. */
  public static final double kV = 0.0;

  /** Volts for each degree the arm is away from where it should be. */
  public static final double kP = 0.0;

  /** Volts for each degree per second of speed error. Damps bouncing. */
  public static final double kD = 0.0;
}
