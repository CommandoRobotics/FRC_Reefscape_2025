// Copyright (c) FIRST and other WPILib contributors.
// Open Source Software; you can modify and/or share it under the terms of
// the WPILib BSD license file in the root directory of this project.

package frc.robot;

import edu.wpi.first.wpilibj2.command.Command;
import edu.wpi.first.wpilibj2.command.Commands;
import edu.wpi.first.wpilibj2.command.button.CommandXboxController;
import frc.robot.Constants.OperatorConstants;

// SLOT: swerve import

// SLOT: vision import

// SLOT: arm import

// SLOT: elevator import

// SLOT: intake import

// SLOT: second-intake import

// SLOT: indexer import

// SLOT: shooter import

// SLOT: climber import

// SLOT: minor-arm import

// SLOT: car-wash import

// SLOT: cameras import

// SLOT: lights import

// SLOT: spare-1 import

// SLOT: spare-2 import

// SLOT: spare-3 import

/**
 * This is where the parts of the robot come together: its subsystems, and the buttons that work
 * them.
 *
 * <p>Each part of the robot has its own SLOT lines. Keep a part's code directly under its own
 * slots. Then several people can add parts at the same time without getting in each other's way.
 * The button slots also say which buttons belong to which part, so two parts never fight over one.
 */
public class RobotContainer {
  private final CommandXboxController m_driverController =
      new CommandXboxController(OperatorConstants.kDriverControllerPort);
  private final CommandXboxController m_operatorController =
      new CommandXboxController(OperatorConstants.kOperatorControllerPort);

  // SLOT: swerve subsystem

  // SLOT: vision subsystem

  // SLOT: arm subsystem

  // SLOT: elevator subsystem

  // SLOT: intake subsystem

  // SLOT: second-intake subsystem

  // SLOT: indexer subsystem

  // SLOT: shooter subsystem

  // SLOT: climber subsystem

  // SLOT: minor-arm subsystem

  // SLOT: car-wash subsystem

  // SLOT: cameras subsystem

  // SLOT: lights subsystem

  // SLOT: spare-1 subsystem

  // SLOT: spare-2 subsystem

  // SLOT: spare-3 subsystem

  /** Sets up the robot once, when its code starts. */
  public RobotContainer() {
    configureBindings();
  }

  /** Connects controller buttons to commands. */
  private void configureBindings() {
    // SLOT: swerve buttons (driver sticks, X, Start, left bumper)

    // SLOT: vision buttons (no buttons)

    // SLOT: arm buttons (operator A, B, Y)

    // SLOT: elevator buttons (operator D-pad)

    // SLOT: intake buttons (operator right trigger, right bumper)

    // SLOT: second-intake buttons (operator left trigger, left bumper)

    // SLOT: indexer buttons (runs by itself)

    // SLOT: shooter buttons (operator X, driver right trigger)

    // SLOT: climber buttons (operator Back and Start together, left stick)

    // SLOT: minor-arm buttons (driver D-pad)

    // SLOT: car-wash buttons (driver A, B)

    // SLOT: cameras buttons (driver Y)

    // SLOT: lights buttons (no buttons)

    // SLOT: spare-1 buttons (driver right bumper, left trigger)

    // SLOT: spare-2 buttons (driver Back, operator right stick)

    // SLOT: spare-3 buttons (none reserved)

    // SLOT: automation (buttons that use more than one part)
  }

  /**
   * Chooses what the robot does by itself at the start of a match.
   *
   * @return the command to run in autonomous
   */
  public Command getAutonomousCommand() {
    // SLOT: autonomous
    return Commands.print("No autonomous yet");
  }
}
