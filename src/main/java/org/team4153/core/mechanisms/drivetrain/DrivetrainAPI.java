package org.team4153.core.mechanisms.drivetrain;

import java.util.Set;
import java.util.function.DoubleSupplier;

import org.wpilib.command3.Command;
import org.wpilib.math.controller.PIDController;
import org.wpilib.math.filter.SlewRateLimiter;
import org.wpilib.math.kinematics.Kinematics;
import org.wpilib.math.kinematics.Odometry;
import org.wpilib.math.kinematics.Odometry3d;

import org.team4153.core.config.Conf;
import org.team4153.core.config.fromconfig.SwerveUtils;
import org.team4153.core.config.fromconfig.TankUtils;
import org.team4153.core.mechanisms.input.InputSource;
import org.team4153.core.mechanisms.MechanismHighLevel;
import org.team4153.core.util.CMD;

/** The class that connects inputs from the user (i.e., the controller) and
 * routes it to the DrivetrainHW.
 */
public abstract class DrivetrainAPI<
	A,
	V,
	P,
	K  extends Kinematics<?, ?, ?>,
	O  extends Odometry<?>,
	O3 extends Odometry3d<?>,
	HW extends DrivetrainHW<A, V, P, K, O, O3>
> implements MechanismHighLevel {
	public final HW drivetrain;

	/** Odometry */
	public final O odometry;

	/** Kinematics */
	public final K kinematics;

	/** The PID controller */
	public final PIDController pid;

	public final double maxSpeed;
	public final double maxAngularSpeed;
	public final double maxAcceleration;
	public final double maxAngularAcceleration;

	public DrivetrainAPI(
		HW drivetrain,
		O odometry,
		K kinematics,
		PIDController pid,
		double maxAcceleration,
		double maxAngularAcceleration
	) {
		this.drivetrain = drivetrain;
		this.odometry = odometry;
		this.kinematics = kinematics;
		this.maxSpeed = drivetrain.maxSpeed;
		this.maxAngularSpeed = drivetrain.maxAngularSpeed;
		this.maxAcceleration = maxAcceleration;
		this.maxAngularAcceleration = maxAngularAcceleration;
		this.pid = pid;
		pid.enableContinuousInput(-Math.PI, Math.PI);
	}

	public Command driveCommand() {
		return CMD.of(
			this::drive,
			"DrivetrainDriveCommand",
			Set.of(drivetrain)
		);
	}

	public abstract void drive();



  public static DrivetrainAPI<?, ?, ?, ?, ?, ?, ?> getDrivetrain(InputSource inputs) {
    final String type = Conf.config
      .getString("drivetrain.type")
      .trim()
      .toLowerCase();

    return switch (type) {
      case "tank" -> new TankDrivetrainAPI(
        TankUtils.odometryFrom(
          Conf.config.getConfig("drivetrain.odometry")
        ),
        TankUtils.kinematicsFrom(
          Conf.config.getConfig("drivetrain.odometry.kinematics")
        ),
        () -> -inputs.leftY(),
        () -> -inputs.rightY(),
        inputs::rightTrigger
      );

      case "swerve" -> new SwerveDrivetrainAPI(
        SwerveUtils.odometryFrom(
          Conf.config.getConfig("drivetrain.odometry")
        ),
        SwerveUtils.kinematicsFrom(
          Conf.config.getConfigList("drivetrain.odometry.kinematics")
        ),
        () -> -inputs.leftX(),
        () -> -inputs.leftY(),
        inputs::rightX,
        inputs::rightTrigger
      );

      default ->
        throw new com.typesafe.config.ConfigException
          .BadValue("drivetrain.type", "Invalid drivetrain type: " + type);
    };
  }
}
