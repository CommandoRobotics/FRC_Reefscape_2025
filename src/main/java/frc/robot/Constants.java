// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot;

import edu.wpi.first.wpilibj.RobotBase;

/**
 * Numbers the whole robot shares. Numbers about one part of the robot go in that part's own file,
 * such as {@code subsystems/arm/ArmConstants.java}.
 */
public final class Constants {
  private Constants() {}

  /** Change to true to play back a log from a match on a laptop, instead of simulating. */
  private static final boolean kReplayLog = false;

  /** How the code is running. */
  public static final Mode kMode =
      RobotBase.isReal() ? Mode.REAL : kReplayLog ? Mode.REPLAY : Mode.SIM;

  /** The ways the code can run. */
  public enum Mode {
    /** On a real robot. */
    REAL,

    /** In the simulator. */
    SIM,

    /** Playing back a log. */
    REPLAY
  }

  /** Which USB slot in the Driver Station each controller uses. */
  public static class OperatorConstants {
    /** The person who drives the robot around. */
    public static final int kDriverControllerPort = 0;

    /** The person who works the arm, intake, shooter and so on. */
    public static final int kOperatorControllerPort = 1;
  }
}
