package org.team4153.core.config.fromconfig;

import java.util.List;

import org.wpilib.math.geometry.*;
import org.wpilib.math.kinematics.*;
import org.wpilib.units.measure.Distance;

import org.team4153.core.config.*;
import org.team4153.core.config.ConfigValue.*;

public class SwerveUtils {
  public static SwerveDriveOdometry odometryFrom(ConfigObject cfg) {
    SwerveDriveKinematics kinematics =
      kinematicsFrom(cfg.getList("kinematics"));

    Rotation2d gyroAngle = Geometry.rotation2dFrom(cfg.getObject("gyroAngle"));

    Pose2d initialPose = null;


    ConfigList modulePositionList = cfg.getList("modulePositions");
    SwerveModulePosition[] modulePositions = new SwerveModulePosition[modulePositionList.size()];

    for (int i = 0; i < modulePositions.length; i++) {
      modulePositions[i] = positionFrom(
        (ConfigObject) modulePositionList.get(i)
      );
    }

    if (cfg.hasPath("initialPose")) {
      initialPose = Geometry.pose2dFrom(cfg.getObject("initialPose"));
    }

    return (initialPose == null)
      ? new SwerveDriveOdometry(kinematics, gyroAngle, modulePositions)
      : new SwerveDriveOdometry(kinematics, gyroAngle, modulePositions, initialPose);
  }


  public static SwerveDriveKinematics kinematicsFrom(ConfigList cs) {
    final int len = cs.size();
    Translation2d[] arr = new Translation2d[len];

    for (int i = 0; i < len; i++) {
      arr[i] = Geometry.translation2dFrom(
        (ConfigObject) cs.get(i)
      );
    }

    return new SwerveDriveKinematics(arr);
  }

  public static SwerveModulePosition positionFrom(ConfigObject cfg) {
    if (!cfg.hasPath("angle"))
      return new SwerveModulePosition();

    Rotation2d angle = Geometry.rotation2dFrom(cfg.getObject("angle"));

    if (cfg.get("distance").isNumber()) {
      double distance = cfg.getDouble("distance");

      return new SwerveModulePosition(distance, angle);
    }
    else {
      Distance distance = Units.distanceFrom(cfg.getObject("distance"));

      return new SwerveModulePosition(distance, angle);
    }
  }
}
