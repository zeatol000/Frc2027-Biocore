package org.team4153.core.hardware.impl.motor;

//import com.revrobotics.ResetMode;
//import com.revrobotics.PersistMode;
//import com.revrobotics.spark.SparkBase.ControlType;
//import com.revrobotics.spark.SparkClosedLoopController;
//import com.revrobotics.spark.SparkLowLevel;
//import com.revrobotics.spark.SparkMax;
//import com.revrobotics.util.CANPorts;
//import com.revrobotics.spark.config.SparkBaseConfig.IdleMode;
//import com.revrobotics.spark.config.SparkMaxConfig;

import org.wpilib.drivers.motor.PWMSparkMax;
//import org.wpilib.hardware.bus.CANPort;
import org.wpilib.math.geometry.Rotation2d;
//import org.wpilib.wpilibj.smartdashboard.SmartDashboard;

import org.team4153.core.config.ConfigValue.ConfigObject;
import org.team4153.core.hardware.Motor;
import org.team4153.core.hardware.MotorFeedback;
import org.team4153.core.util.MathUtils;

public class PWMSparkMaxMotor extends PWMSparkMax implements Motor {
  protected final int id;
  protected final String name;

  protected final boolean brake;

  //protected final boolean rotation;
  protected final MotorFeedback feedback;

  //protected final Encoder encoderOverride;

  public PWMSparkMaxMotor(ConfigObject self) {
    this(
      self.getInt("channel"),
      self.getInt("id"),
      self.getString("name"),

      self.getBoolean("brake"),
      self.hasPath("feedback")
        ? MotorFeedback.fromString(self.getString("feedback"))
        : MotorFeedback.none,

      self.hasPath("inverted")
        && self.getBoolean("inverted")
    );
  }

  /** Primary constructor. Takes all the important arguments and assembles a
   * PWMSparkMaxMotor instance.
   */
  public PWMSparkMaxMotor(
    int channel,
    int id,
    String name,
    boolean brake,
    MotorFeedback feedback,
    boolean inverted
  ) {
    super(channel);
    this.id = id;
    this.name = name;
    this.brake = brake;
    this.feedback = feedback;

    setInverted(inverted);
  }


  // Power motor methods
  public final void throttle(double speed) {
    speed = MathUtils.clamp(speed, -1, 1);
    setThrottle(speed);
  }

  public final void voltage(double voltage) {
    voltage = MathUtils.clamp(voltage, -12, 12);
    setVoltage(voltage);
  }

  public final double speed() {
    return getThrottle();
  }

  public final double distance() {
    return 0d;
  }

  // Power and Rotation
  public final void stop() {
    stopMotor();
  }

  // Rotation motor methods
  public final Rotation2d rawAngle() {
    return Rotation2d.ZERO;
  }

  public final Rotation2d realAngle() {
    return Rotation2d.ZERO;
  }

  public final void rotate(float setpoint) {
  }

  public final double voltage() {
    return getVoltage();
  }




  // General getters
  public final int ID() {
    return id;
  }

  public final String NAME() {
    return name;
  }

  public String CLASS() {
    return "PWMSparkMAX";
  }

  public final float encoderOffset() {
    return 0f;
  }

  public final boolean isRotation() {
    return false;
  }
}
