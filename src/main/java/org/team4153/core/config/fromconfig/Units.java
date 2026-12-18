package org.team4153.core.config.fromconfig;

import org.wpilib.units.BaseUnits;
import org.wpilib.units.measure.Angle;
import org.wpilib.units.measure.Distance;

import org.team4153.core.config.*;
import org.team4153.core.config.ConfigValue.*;

public class Units {

  public static Angle angleFrom(ConfigObject cfg) {
    double magnitude = cfg.getDouble("magnitude");
    double baseUnitMagnitude = cfg.getDouble("baseUnitMagnitude");

    return new Angle(
      magnitude,
      baseUnitMagnitude,
      BaseUnits.AngleUnit
    );
  }

  public static Distance distanceFrom(ConfigObject cfg) {
    double magnitude = cfg.getDouble("magnitude");
    double baseUnitMagnitude = cfg.getDouble("baseUnitMagnitude");

    return new Distance(
      magnitude,
      baseUnitMagnitude,
      BaseUnits.DistanceUnit
    );
  }
}
