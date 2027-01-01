package frc.robot.subsystems.testguidenewarm;

import static frc.robot.subsystems.testguidenewarm.TestGuideNewArmConstants.*;

import edu.wpi.first.math.MathUtil;
import edu.wpi.first.math.geometry.Pose3d;
import edu.wpi.first.math.geometry.Rotation3d;
import edu.wpi.first.math.trajectory.TrapezoidProfile;
import edu.wpi.first.math.util.Units;
import edu.wpi.first.wpilibj.DriverStation;
import edu.wpi.first.wpilibj.RobotBase;
import edu.wpi.first.wpilibj.util.Color;
import edu.wpi.first.wpilibj.util.Color8Bit;
import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.SubsystemBase;
import org.littletonrobotics.junction.Logger;
import org.littletonrobotics.junction.mechanism.LoggedMechanism2d;
import org.littletonrobotics.junction.mechanism.LoggedMechanismLigament2d;
import org.littletonrobotics.junction.networktables.LoggedNetworkNumber;

/** The test_guide_new_arm: moves to an angle and holds it there. */
public class TestGuideNewArm extends SubsystemBase {
  private final TestGuideNewArmIO io;
  private final TestGuideNewArmIOInputsAutoLogged inputs = new TestGuideNewArmIOInputsAutoLogged();

  // These start at the numbers in TestGuideNewArmConstants. In AdvantageScope's tuning mode they
  // can be
  // changed while the robot runs, but the changes are forgotten when it restarts.
  private final LoggedNetworkNumber tuneG =
      new LoggedNetworkNumber("/Tuning/TestGuideNewArm/kG", kG);
  private final LoggedNetworkNumber tuneV =
      new LoggedNetworkNumber("/Tuning/TestGuideNewArm/kV", kV);
  private final LoggedNetworkNumber tuneP =
      new LoggedNetworkNumber("/Tuning/TestGuideNewArm/kP", kP);
  private final LoggedNetworkNumber tuneD =
      new LoggedNetworkNumber("/Tuning/TestGuideNewArm/kD", kD);

  // Plans a smooth move: speed up, cruise, slow down.
  private final TrapezoidProfile profile =
      new TrapezoidProfile(
          new TrapezoidProfile.Constraints(kMaxSpeedDegPerSec, kMaxAccelDegPerSecSq));
  private TrapezoidProfile.State planned = new TrapezoidProfile.State(kStartAngleDeg, 0.0);
  private double targetDeg = kStartAngleDeg;

  // The placeholder drawing for AdvantageScope: a post with a line that swings.
  private final LoggedMechanism2d drawing = new LoggedMechanism2d(2.0, 2.0);
  private final LoggedMechanismLigament2d drawnArm =
      drawing
          .getRoot("TestGuideNewArmPivot", 1.0, 0.6)
          .append(
              new LoggedMechanismLigament2d(
                  "TestGuideNewArm",
                  Units.inchesToMeters(kArmLengthInches),
                  kStartAngleDeg,
                  8.0,
                  new Color8Bit(Color.kOrange)));

  public TestGuideNewArm(TestGuideNewArmIO io) {
    this.io = io;
  }

  /** Makes the real test_guide_new_arm on the robot, or the pretend one in the simulator. */
  public static TestGuideNewArm create() {
    return new TestGuideNewArm(
        RobotBase.isReal() ? new TestGuideNewArmIOSpark() : new TestGuideNewArmIOSim());
  }

  @Override
  public void periodic() {
    io.updateInputs(inputs);
    Logger.processInputs("TestGuideNewArm", inputs);

    if (DriverStation.isDisabled()) {
      // Start from wherever the arm is, so it doesn't jump when the robot is enabled.
      planned = new TrapezoidProfile.State(inputs.angleDeg, 0.0);
      targetDeg = MathUtil.clamp(inputs.angleDeg, kMinAngleDeg, kMaxAngleDeg);
      io.setVoltage(0.0);
    } else {
      planned = profile.calculate(0.02, planned, new TrapezoidProfile.State(targetDeg, 0.0));
      io.setVoltage(volts());
    }

    drawnArm.setAngle(inputs.angleDeg);
    Logger.recordOutput("TestGuideNewArm/Drawing", drawing);
    // Where a real 3D model of the arm should be. Replaces the drawing once there is one.
    Logger.recordOutput(
        "TestGuideNewArm/Pose3d",
        new Pose3d(0.0, 0.0, 0.6, new Rotation3d(0.0, -Math.toRadians(inputs.angleDeg), 0.0)));
    Logger.recordOutput("TestGuideNewArm/TargetDeg", targetDeg);
    Logger.recordOutput("TestGuideNewArm/PlannedDeg", planned.position);
    Logger.recordOutput("TestGuideNewArm/ActualDeg", inputs.angleDeg);
    Logger.recordOutput("TestGuideNewArm/ErrorDeg", planned.position - inputs.angleDeg);
  }

  /** How hard to push right now. */
  private double volts() {
    // Gravity pulls hardest when the arm points straight out, and not at all straight up.
    double gravity = tuneG.get() * Math.cos(Math.toRadians(inputs.angleDeg));
    double speed = tuneV.get() * planned.velocity;
    double correction =
        tuneP.get() * (planned.position - inputs.angleDeg)
            + tuneD.get() * (planned.velocity - inputs.velocityDegPerSec);
    return MathUtil.clamp(gravity + speed + correction, -12.0, 12.0);
  }

  /** Moves to an angle and stays there, even after the command ends. */
  public Command goTo(double angleDeg) {
    return runOnce(() -> targetDeg = MathUtil.clamp(angleDeg, kMinAngleDeg, kMaxAngleDeg));
  }

  /** Tucks the arm in for driving. */
  public Command stow() {
    return goTo(kStowAngleDeg);
  }

  public Command intake() {
    return goTo(kIntakeAngleDeg);
  }

  public Command score() {
    return goTo(kScoreAngleDeg);
  }
}
