package org.team4153.core.hardware;

import org.wpilib.math.geometry.Rotation2d;

import org.team4153.core.config.ConfigValue.ConfigObject;
import org.team4153.core.config.impl.ConfigException;
import org.team4153.core.hardware.impl.motor.SparkMaxMotor;
import org.team4153.core.hardware.impl.motor.PWMSparkMaxMotor;
import org.team4153.core.config.Prelog;

/** Physical motors attached to the CAN system.
 *
 * Note: for computation times, we use floats for rotation angles such as
 * encoder offsets. But we use doubles for large values such as speed.
 */
public interface Motor extends Hardware, Output<Motor> {
	/** Encoder offsets. Set to 0 if the motor is used for movement instead of
	 * specific rotation.
	 */
	float encoderOffset();

	/** Is this motor used for rotation instead of general power? */
	boolean isRotation();

  default String TYPE() {
    return "motor";
  }


	/** Internal method for assembling motors by config */
	static Motor unsafeMakeMotor(ConfigObject self) {
		String cls = self.getString("class").trim().toLowerCase();

		return switch (cls) {
			case "sparkmax" -> new SparkMaxMotor(self);
      case "pwmsparkmax" -> new PWMSparkMaxMotor(self);

			default -> {
				String msg = "Unknown motor type: "+cls+"\nCannot continue execution";
				Prelog.error(msg);
				throw new ConfigException.Other(msg);
			}
		};

		//return el;
	}

	/** Set the current throttle. Power motors */
	void throttle(double speed);

  /** Set the voltage of the motor */
  void voltage(double voltage);

	/** ???. Power motors */
	double distance();

	/** Get the raw angle of the encoder. Rotation motors */
	Rotation2d rawAngle();

	/** Get the angle of the encoder, considering offset. Rotation motors */
	Rotation2d realAngle();

	/** Set the angle of rotation. Rotation motors */
	void rotate(float setpoint);

	/** Stop movement or return to the default rotation. Either power or rotation */
	void stop();

	/** Get the current speed. Either power or rotation */
	double speed();

  /** Get the current voltage */
  double voltage();

	/* Get the current acceleration. Either power or rotation *
	double acc();*/


	//void log(String key);
}
