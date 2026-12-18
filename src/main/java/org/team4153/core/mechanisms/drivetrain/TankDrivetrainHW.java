package org.team4153.core.mechanisms.drivetrain;

import org.wpilib.math.kinematics.*;

import org.team4153.core.config.Conf;
import org.team4153.core.config.ConfigValue.*;
import org.team4153.core.hardware.Hardware;
import org.team4153.core.hardware.Motor;

public class TankDrivetrainHW extends DrivetrainHW<
  DifferentialDriveWheelAccelerations,
  DifferentialDriveWheelVelocities,
  DifferentialDriveWheelPositions,
  DifferentialDriveKinematics,
  DifferentialDriveOdometry,
  DifferentialDriveOdometry3d
> {

  protected final Motor[] left;
  protected final Motor[] right;


  // construct by config
  public TankDrivetrainHW() {
    var c = Conf.config;
    var h = Hardware.hardware;

    double max = c.hasPath("drivetrain.maxSpeedMPS")
      ? c.getDouble("drivetrain.maxSpeedMPS")
      : 7.5;

    double maxRot = c.hasPath("drivetrain.maxAngularSpeedMPS")
      ? c.getDouble("drivetrain.maxAngularSpeedMPS")
      : 4 * Math.PI;


    var leftCfg = c.getList("drivetrain.left");
    var rightCfg = c.getList("drivetrain.right");

    var left = new Motor[leftCfg.size()];
    var right = new Motor[rightCfg.size()];

    for (int i = 0; i < leftCfg.size(); i++) {
      if (leftCfg.get(i) instanceof ConfigNumber cn) {
        left[i] = (Motor) h[cn.intValue()];
      }
    }

    for (int i = 0; i < rightCfg.size(); i++) {
      if (rightCfg.get(i) instanceof ConfigNumber cn) {
        right[i] = (Motor) h[cn.intValue()];
      }
    }

    this(max, maxRot, left, right);
  }


  // construct by parameters
  public TankDrivetrainHW(
    double maxSpeed,
    double maxAngularSpeed,
    Motor[] left,
    Motor[] right
  ) {
    super(
      /*NetworkTableInstance
        .getDefault()
        .getStructArrayTopic(
          "/SmartDashboard/TankVelocities",
          DifferentialDriveWheelVelocities.struct
        ),*/

      maxSpeed,
      maxAngularSpeed
    );

    this.left = left;
    this.right = right;
  }


  public void setDesiredVelocities(DifferentialDriveWheelVelocities vel) {
    vel = vel.desaturate(maxSpeed);

    for (Motor m : left) {
      m.throttle(vel.left);
    }

    for (Motor m : right) {
      m.throttle(vel.right);
    }
  }

  public DifferentialDriveWheelPositions positions() {
    return new DifferentialDriveWheelPositions(
      left[0].distance(),
      right[0].distance()
    );
  }

  public DifferentialDriveWheelVelocities velocities() {
    return new DifferentialDriveWheelVelocities(
      left[0].speed(),
      right[0].speed()
    );
  }
}
