package org.team4153.core.config.fromconfig;

import java.util.List;

import org.wpilib.math.geometry.*;
import org.wpilib.math.kinematics.*;
import org.wpilib.units.measure.Distance;

import org.team4153.core.config.*;
import org.team4153.core.config.ConfigValue.*;

public class TankUtils {
  public static DifferentialDriveOdometry odometryFrom(ConfigObject cfg) {
    Rotation2d gyroAngle = Geometry.rotation2dFrom(cfg.getObject("gyroAngle"));

    if (cfg.hasPath("initialPose")) {
      Pose2d initialPose = Geometry.pose2dFrom(cfg.getObject("initialPose"));

      if (cfg.get("leftDistance").isNumber()) {
        double leftDistance = cfg.getDouble("leftDistance");
        double rightDistance = cfg.getDouble("rightDistance");

        return new DifferentialDriveOdometry(gyroAngle, leftDistance, rightDistance, initialPose);
      }
      else {
        Distance leftDistance = Units.distanceFrom(cfg.getObject("leftDistance"));
        Distance rightDistance = Units.distanceFrom(cfg.getObject("rightDistance"));

        return new DifferentialDriveOdometry(gyroAngle, leftDistance, rightDistance, initialPose);
      }
    }
    else {
      if (cfg.get("leftDistance").isNumber()) {
        double leftDistance = cfg.getDouble("leftDistance");
        double rightDistance = cfg.getDouble("rightDistance");

        return new DifferentialDriveOdometry(gyroAngle, leftDistance, rightDistance);
      }
      else {
        Distance leftDistance = Units.distanceFrom(cfg.getObject("leftDistance"));
        Distance rightDistance = Units.distanceFrom(cfg.getObject("rightDistance"));

        return new DifferentialDriveOdometry(gyroAngle, leftDistance, rightDistance);
      }
    }
  }


  public static DifferentialDriveKinematics kinematicsFrom(ConfigObject cfg) {
    if (cfg.get("trackWidth").isNumber()) {
      return new DifferentialDriveKinematics(cfg.getDouble("trackWidth"));
    }

    Distance trackWidth = Units.distanceFrom(cfg.getObject("trackWidth"));

    return new DifferentialDriveKinematics(trackWidth);
  }
}
