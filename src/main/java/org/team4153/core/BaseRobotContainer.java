package org.team4153.core;

import org.team4153.core.mechanisms.drivetrain.TankDrivetrainAPI;
import org.wpilib.command3.Command;
import org.wpilib.command3.Trigger;
import org.wpilib.math.kinematics.DifferentialDriveOdometry;
import org.wpilib.math.kinematics.Odometry;
import org.wpilib.math.kinematics.SwerveDriveOdometry;
//import org.wpilib.hardware.imu.OnboardIMU; // gyro


import org.team4153.core.config.Conf;
import org.team4153.core.config.fromconfig.SwerveUtils;
import org.team4153.core.config.fromconfig.TankUtils;
import org.team4153.core.hardware.Hardware;
import org.team4153.core.mechanisms.drivetrain.DrivetrainAPI;
import org.team4153.core.mechanisms.drivetrain.SwerveDrivetrainAPI;
import org.team4153.core.mechanisms.input.InputProxy;
import org.team4153.core.mechanisms.input.InputSource;
import org.team4153.core.hardware.impl.input.XboxInputSource;
import org.team4153.core.util.Tuples.Tuple2;

/** Default implementation of a robot container.
 * A robot container is what manages high-level APIs that make it so your life
 * isn't painful. The general idea is: the Robot handles low-level API and
 * calls commands on the container.
 *
 * Why we do this instead of having one huge class is straightforward: so you don't
 * have a 5-thousand-line file, which are nightmares to debug.
 */
public class BaseRobotContainer implements RobotContainer {
	//public static final String RECORDING_FILE = "recording.csv";

  /// The actual controller.
	public final InputSource controller;

  // / The playback for autonomous recording to read from.
  // / May be null if this class does not use auto recording.
  //public final LiveDriverInputSource liveInputs;

  /** The input proxy that delegates to the controller or playback.
   * May be null if this class does not need input swapping.
   */
  public final InputProxy<?> inputs;

	//public final InputRecorder recorder;

	//public final Vision vision
	public final DrivetrainAPI<?, ?, ?, ?, ?, ?, ?> drive;
	public final Odometry<?> odometry;


  /// Default constructor
	public BaseRobotContainer() {
		int controllerId = Conf.config.getInt("drivetrain.inputId");
		controller = (InputSource) Hardware.hardware[controllerId];

		inputs = new InputProxy<>(controller);

    drive = DrivetrainAPI.getDrivetrain(inputs);
    odometry = drive.odometry;

    drive.drivetrain.setDefaultCommand(drive.driveCommand());

		configureBindings();
	}

  /** Contructor for more-complex robot containers.
   * The odometry is fetched from the drivetrain API.
   */
  public BaseRobotContainer(
    InputSource controller,
    InputProxy<?> inputs,
    DrivetrainAPI<?, ?, ?, ?, ?, ?, ?> drive
  ) {
    this.controller = controller;
    this.inputs = inputs;
    this.drive = drive;
    this.odometry = drive.odometry;
  }


	public void configureBindings() {
    //new Trigger()
	}

	public Command auto() {
		return null;
	}
}
