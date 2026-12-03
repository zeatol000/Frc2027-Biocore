package org.team4153.core.mechanisms.drivetrain;

import java.util.function.DoubleSupplier;

import org.wpilib.math.controller.PIDController;
import org.wpilib.math.filter.SlewRateLimiter;
import org.wpilib.math.kinematics.*;

import static org.team4153.core.config.Conf.config;
import org.team4153.core.config.Log;
public class TankDrivetrainAPI extends DrivetrainAPI<
  DifferentialDriveWheelAccelerations,
  DifferentialDriveWheelVelocities,
  DifferentialDriveWheelPositions,
  DifferentialDriveKinematics,
  DifferentialDriveOdometry,
  DifferentialDriveOdometry3d,
  TankDrivetrainHW
> {

  /** Suppliers of joystick inputs */
  public final DoubleSupplier leftSupplier, rightSupplier, triggerSupplier;

  /** Limiters of joystick inputs */
  public final SlewRateLimiter leftLimiter, rightLimiter, turnLimiter;

  public final boolean boostEnabled;

  public TankDrivetrainAPI(
    DifferentialDriveOdometry odometry,
    DifferentialDriveKinematics kinematics,
    DoubleSupplier leftSupplier,
    DoubleSupplier rightSupplier,
    DoubleSupplier triggerSupplier
  ) {
    super(
      new TankDrivetrainHW(),
      odometry,
      kinematics,
      new PIDController(
        config.hasPath("drivetrain.pid.kp")
          ? config.getDouble("drivetrain.pid.kp")
          : 1.8,
        config.hasPath("drivetrain.pid.ki")
          ? config.getDouble("drivetrain.pid.ki")
          : 0,
        config.hasPath("drivetrain.pid.kd")
          ? config.getDouble("drivetrain.pid.kd")
          : 0
      ),
      config.hasPath("drivetrain.maxAcceleration")
        ? config.getDouble("drivetrain.maxAcceleration")
        : 5,
      config.hasPath("drivetrain.maxAngularAcceleration")
        ? config.getDouble("drivetrain.maxAngularAcceleration")
        : 10
    );

    this.leftSupplier = leftSupplier;
    this.rightSupplier = rightSupplier;
    this.triggerSupplier = triggerSupplier;

    this.leftLimiter = new SlewRateLimiter(maxAcceleration);
    this.rightLimiter = new SlewRateLimiter(maxAcceleration);
    this.turnLimiter = new SlewRateLimiter(maxAngularAcceleration);

    boostEnabled = config.hasPath("drivetrain.boost")
      && config.getBoolean("drivetrain.boost");
  }


  public void drive() {
    double leftSpeed = leftSupplier.getAsDouble();
    double rightSpeed = rightSupplier.getAsDouble();
    double boost = triggerSupplier.getAsDouble();

    if (boostEnabled) {
      leftSpeed /= 2;
      leftSpeed += leftSpeed * boost;
      rightSpeed /= 2;
      rightSpeed += rightSpeed * boost;
    }

    leftSpeed = leftLimiter.calculate(leftSpeed * maxSpeed);
    rightSpeed = rightLimiter.calculate(rightSpeed * maxSpeed);

    DifferentialDriveWheelVelocities velocities
      = new DifferentialDriveWheelVelocities(leftSpeed, rightSpeed);

    drivetrain.setDesiredVelocities(velocities);
  }
}
