package org.team4153.core.config.fromconfig;

import java.util.List;

import com.typesafe.config.Config;
import com.typesafe.config.ConfigValueType;

import org.wpilib.math.geometry.*;
import org.wpilib.math.kinematics.*;
import org.wpilib.units.measure.Distance;

public class TankUtils {
  public static DifferentialDriveOdometry odometryFrom(Config cfg) {
    Rotation2d gyroAngle = Geometry.rotation2dFrom(cfg.getConfig("gyroAngle"));

    if (cfg.hasPath("initialPose")) {
      Pose2d initialPose = Geometry.pose2dFrom(cfg.getConfig("initialPose"));

      if (cfg.getValue("leftDistance").valueType() == ConfigValueType.NUMBER) {
        double leftDistance = cfg.getDouble("leftDistance");
        double rightDistance = cfg.getDouble("rightDistance");

        return new DifferentialDriveOdometry(gyroAngle, leftDistance, rightDistance, initialPose);
      }
      else {
        Distance leftDistance = Units.distanceFrom(cfg.getConfig("leftDistance"));
        Distance rightDistance = Units.distanceFrom(cfg.getConfig("rightDistance"));

        return new DifferentialDriveOdometry(gyroAngle, leftDistance, rightDistance, initialPose);
      }
    }
    else {
      if (cfg.getValue("leftDistance").valueType() == ConfigValueType.NUMBER) {
        double leftDistance = cfg.getDouble("leftDistance");
        double rightDistance = cfg.getDouble("rightDistance");

        return new DifferentialDriveOdometry(gyroAngle, leftDistance, rightDistance);
      }
      else {
        Distance leftDistance = Units.distanceFrom(cfg.getConfig("leftDistance"));
        Distance rightDistance = Units.distanceFrom(cfg.getConfig("rightDistance"));

        return new DifferentialDriveOdometry(gyroAngle, leftDistance, rightDistance);
      }
    }
  }


  public static DifferentialDriveKinematics kinematicsFrom(Config cfg) {
    if (cfg.getValue("trackWidth").valueType() == ConfigValueType.NUMBER) {
      return new DifferentialDriveKinematics(cfg.getDouble("trackWidth"));
    }

    Distance trackWidth = Units.distanceFrom(cfg.getConfig("trackWidth"));

    return new DifferentialDriveKinematics(trackWidth);
  }
}
