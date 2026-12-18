package org.team4153.core.config.fromconfig;

import org.wpilib.math.geometry.*;
import org.wpilib.math.kinematics.*;

import org.team4153.core.config.*;
import org.team4153.core.config.ConfigValue.*;

public class OdometryUtils {
  public static Odometry<?> odometryFrom(ConfigObject cfg) {
    return switch (cfg.getString("class").toLowerCase()) {
      case "twodeadwheel" -> null;
      case "swerve" -> SwerveUtils.odometryFrom(cfg);
      case "mecanum" -> null;
      case "differential" -> null;
      default -> null;
    };
  }


  //public static <T> Odometry3d<T> odometry3dFrom(ConfigObject cfg) {
  //  return null;
  //}
}
