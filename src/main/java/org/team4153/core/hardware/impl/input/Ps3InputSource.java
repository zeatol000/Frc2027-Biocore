package org.team4153.core.hardware.impl.input;

import java.util.EnumSet;
import java.util.Objects;

import org.wpilib.event.BooleanEvent;
import org.wpilib.event.EventLoop;
import org.wpilib.driverstation.DriverStation;
import org.wpilib.driverstation.HIDDevice;
import org.wpilib.driverstation.GenericHID;
import org.wpilib.math.util.MathUtil;
import org.wpilib.telemetry.TelemetryLoggable;
import org.wpilib.telemetry.TelemetryTable;
import org.wpilib.util.UsageReporting;

import org.team4153.core.config.ConfigValue.ConfigObject;
import org.team4153.core.hardware.Controller;
import org.team4153.core.mechanisms.input.InputSource;

/** An input class for PS3 controllers. This also serves as an example for
 * anyone who wants to use a controller that WPILib does not natively
 * provide a driverstation class for.
 */
public class Ps3InputSource
  implements
    HIDDevice,
    TelemetryLoggable,
    InputSource,
    Controller
{
  protected static final double MAX_DEADBAND = Math.nextDown(1d);

  public static final int TOUCHPAD_COUNT = 0;
  public static final boolean SUPPORTS_RUMBLE = true;
  public static final boolean SUPPORTS_TRIGGER_RUMBLE = false;
  public static final boolean SUPPORTS_MONO_LED = false;
  public static final boolean SUPPORTS_RGB_LED = false;

  public final int id;
  public final int port;
  public final String name;
  public final GenericHID hid;

  protected double leftXDeadband = 0.1;
  protected double leftYDeadband = 0.1;
  protected double rightXDeadband = 0.1;
  protected double rightYDeadband = 0.1;
  protected double leftTriggerDeadband = 0.01;
  protected double rightTriggerDeadband = 0.01;


  public enum Button {
    X(0, "XButton"),               // south
    CIRCLE(1, "CircleButton"),     // east
    SQUARE(2, "SquareButton"),     // west
    TRIANGLE(3, "TriangleButton"), // north
    SELECT(4, "SelectButton"),     // back
    PS3(5, "PS3Button"),           // guide
    START(6, "StartButton"),
    LEFT_STICK(7, "LeftStickButton"),      // L3
    RIGHT_STICK(8, "RightStickButton"),    // R3
    LEFT_BUMPER(9, "LeftBumperButton"),    // L1
    RIGHT_BUMPER(10, "RightBumperButton"), // R1
    DPAD_UP(11, "DpadUpButton"),
    DPAD_DOWN(12, "DpadDownButton"),
    DPAD_LEFT(13, "DpadLeftButton"),
    DPAD_RIGHT(14, "DpadRightButton");

    public final int value;
    public final String name;

    Button(int value, String name) {
      this.value = value;
      this.name = name;
    }

    public String toString() {return name;}
  }


  public enum Axis {
    LEFT_X(0, "LeftX"),
    LEFT_Y(1, "LeftY"),
    RIGHT_X(2, "RightX"),
    RIGHT_Y(3, "RightY"),
    LEFT_TRIGGER(4, "LeftTrigger"),
    RIGHT_TRIGGER(5, "RightTrigger");

    public final int value;
    public final String name;

    Axis(int value, String name) {
      this.value = value;
      this.name = name;
    }

    public String toString() {return name;}
  }



  public Ps3InputSource(ConfigObject config) {
    this(
      config.getInt("id"),
      config.getString("name"),
      config.getInt("port")
    );
  }

  public Ps3InputSource(int id, String name, int port) {
    this.id = id;
    this.name = name;
    this.port = port;
    this.hid = DriverStation.getGenericHID(port);

    UsageReporting.reportUsage("HID", port, "Ps3Controller");
  }

  /** Only for usage by Playback tools */
  protected Ps3InputSource() {
    id = -1;
    port = -1;
    name = "";
    hid = null;
  }



  public static EnumSet<GenericHID.SupportedOutput> getSupportedOutputCapabilities() {
    return EnumSet.of(
      GenericHID.SupportedOutput.RUMBLE
    );
  }

  protected static double clampDeadband(double deadband) {
    if (Double.isNaN(deadband)) return 0d;

    return Math.clamp(deadband, 0d, MAX_DEADBAND);
  }



  public boolean getButton(Button button) {
    return hid.getRawButton(button.value);
  }

  public double getAxis(Axis axis) {
    return hid.getRawAxis(axis.value);
  }


  public boolean x() {
    return getButton(Button.X);
  }

  public boolean south() {
    return getButton(Button.X);
  }

  public boolean circle() {
    return getButton(Button.CIRCLE);
  }

  public boolean east() {
    return getButton(Button.CIRCLE);
  }

  public boolean square() {
    return getButton(Button.SQUARE);
  }

  public boolean west() {
    return getButton(Button.SQUARE);
  }

  public boolean triangle() {
    return getButton(Button.TRIANGLE);
  }

  public boolean north() {
    return getButton(Button.TRIANGLE);
  }


  public boolean dPadDown() {
    return getButton(Button.DPAD_DOWN);
  }

  public boolean dPadLeft() {
    return getButton(Button.DPAD_LEFT);
  }

  public boolean dPadRight() {
    return getButton(Button.DPAD_RIGHT);
  }

  public boolean dPadUp() {
    return getButton(Button.DPAD_UP);
  }


  public boolean leftBumper() {
    return getButton(Button.LEFT_BUMPER);
  }

  public boolean rightBumper() {
    return getButton(Button.RIGHT_BUMPER);
  }


  public boolean leftStick() {
    return getButton(Button.LEFT_STICK);
  }

  public boolean rightStick() {
    return getButton(Button.RIGHT_STICK);
  }


  public boolean start() {
    return getButton(Button.START);
  }

  public boolean select() {
    return getButton(Button.SELECT);
  }

  public boolean back() {
    return getButton(Button.SELECT);
  }

  public boolean ps3() {
    return getButton(Button.PS3);
  }

  public boolean guide() {
    return getButton(Button.PS3);
  }


  public float leftX() {
    return (float) MathUtil.applyDeadband(getAxis(Axis.LEFT_X), leftXDeadband);
  }

  public float leftY() {
    return (float) MathUtil.applyDeadband(getAxis(Axis.LEFT_Y), leftYDeadband);
  }

  public float rightX() {
    return (float) MathUtil.applyDeadband(getAxis(Axis.RIGHT_X), rightXDeadband);
  }

  public float rightY() {
    return (float) MathUtil.applyDeadband(getAxis(Axis.RIGHT_Y), rightYDeadband);
  }


  public float leftTrigger() {
    return (float) MathUtil.applyDeadband(getAxis(Axis.LEFT_TRIGGER), leftTriggerDeadband);
  }

  public float rightTrigger() {
    return (float) MathUtil.applyDeadband(getAxis(Axis.RIGHT_TRIGGER), rightTriggerDeadband);
  }




  public int ID() {
    return id;
  }

  public String NAME() {
    return name;
  }

  public int PORT() {
    return port;
  }

  public String CLASS() {
    return "PS3";
  }

  public GenericHID getHID() {
    return hid;
  }

  public boolean isConnected() {
    return hid.isConnected();
  }

  @Override
  public String getTelemetryType() {
    return "HID:PS3";
  }

  public void logTo(TelemetryTable table) {
    table.log("LeftX", leftX());
    table.log("LeftY", leftY());
    table.log("RightX", rightX());
    table.log("RightY", rightY());
    table.log("LeftTrigger", leftTrigger());
    table.log("RightTrigger", rightTrigger());
    table.log("X", south());
    table.log("Circle", east());
    table.log("Square", west());
    table.log("Triangle", north());
    table.log("Select", back());
    table.log("Ps3", guide());
    table.log("Start", start());
    table.log("LeftStick", leftStick());
    table.log("RightStick", rightStick());
    table.log("LeftBumper", leftBumper());
    table.log("RightBumper", rightBumper());
    table.log("DpadUp", dPadUp());
    table.log("DpadDown", dPadDown());
    table.log("DpadLeft", dPadLeft());
    table.log("DpadRight", dPadRight());
  }
}
