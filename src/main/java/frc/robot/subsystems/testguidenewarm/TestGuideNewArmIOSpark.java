package frc.robot.subsystems.testguidenewarm;

import static frc.robot.subsystems.testguidenewarm.TestGuideNewArmConstants.*;

import com.revrobotics.spark.SparkBase.PersistMode;
import com.revrobotics.spark.SparkBase.ResetMode;
import com.revrobotics.spark.SparkLowLevel.MotorType;
import com.revrobotics.spark.SparkMax;
import com.revrobotics.spark.config.SparkMaxConfig;

/** The real test_guide_new_arm: one SPARK MAX with a brushless motor. */
public class TestGuideNewArmIOSpark implements TestGuideNewArmIO {
  private final SparkMax motor = new SparkMax(kMotorCanId, MotorType.kBrushless);

  public TestGuideNewArmIOSpark() {
    SparkMaxConfig config = new SparkMaxConfig();

    // If the real arm moves down when it should move up, change false to true.
    config.inverted(false);

    config.smartCurrentLimit(kCurrentLimitAmps);

    config.idleMode(SparkMaxConfig.IdleMode.kBrake);

    config.softLimit.forwardSoftLimit(kMaxAngleDeg).forwardSoftLimitEnabled(true);
    config.softLimit.reverseSoftLimit(kMinAngleDeg).reverseSoftLimitEnabled(true);

    // Makes the encoder report the arm's angle instead of motor turns.
    config.encoder.positionConversionFactor(360.0 / kGearRatio);
    config.encoder.velocityConversionFactor(360.0 / kGearRatio / 60.0);

    motor.configure(config, ResetMode.kResetSafeParameters, PersistMode.kPersistParameters);
    motor.getEncoder().setPosition(kStartAngleDeg);
  }

  @Override
  public void updateInputs(TestGuideNewArmIOInputs inputs) {
    inputs.angleDeg = motor.getEncoder().getPosition();
    inputs.velocityDegPerSec = motor.getEncoder().getVelocity();
    inputs.appliedVolts = motor.getAppliedOutput() * motor.getBusVoltage();
    inputs.currentAmps = motor.getOutputCurrent();
  }

  @Override
  public void setVoltage(double volts) {
    motor.setVoltage(volts);
  }
}
