package frc.robot.subsystems.testguidenewarm;

import static frc.robot.subsystems.testguidenewarm.TestGuideNewArmConstants.*;

import edu.wpi.first.math.MathUtil;
import edu.wpi.first.math.system.plant.DCMotor;
import edu.wpi.first.math.util.Units;
import edu.wpi.first.wpilibj.simulation.SingleJointedArmSim;

/** A pretend test_guide_new_arm with real gravity and motor behavior, for the simulator. */
public class TestGuideNewArmIOSim implements TestGuideNewArmIO {
  private static final double kLengthMeters = Units.inchesToMeters(kArmLengthInches);
  private static final double kMassKg = Units.lbsToKilograms(kArmWeightPounds);

  private final SingleJointedArmSim sim =
      new SingleJointedArmSim(
          DCMotor.getNEO(1),
          kGearRatio,
          SingleJointedArmSim.estimateMOI(kLengthMeters, kMassKg),
          kLengthMeters,
          Units.degreesToRadians(kMinAngleDeg),
          Units.degreesToRadians(kMaxAngleDeg),
          true,
          Units.degreesToRadians(kStartAngleDeg));
  private double volts = 0.0;

  @Override
  public void updateInputs(TestGuideNewArmIOInputs inputs) {
    sim.setInputVoltage(volts);
    sim.update(0.02);
    inputs.angleDeg = Units.radiansToDegrees(sim.getAngleRads());
    inputs.velocityDegPerSec = Units.radiansToDegrees(sim.getVelocityRadPerSec());
    inputs.appliedVolts = volts;
    inputs.currentAmps = sim.getCurrentDrawAmps();
  }

  @Override
  public void setVoltage(double volts) {
    this.volts = MathUtil.clamp(volts, -12.0, 12.0);
  }
}
