package org.team4153.core.hardware.impl.input;

import org.wpilib.driverstation.XboxController;

import org.team4153.core.config.ConfigValue.ConfigObject;
import org.team4153.core.hardware.Controller;
import org.team4153.core.mechanisms.input.InputSource;

/** Controller wrapper class for the {@link org.wpilib.driverstation.XboxController}.
 */
public class XboxInputSource implements InputSource, Controller {

	public final int id;
	public final int port;
	public final String name;
	public final XboxController controller;


	public XboxInputSource(ConfigObject config) {
		this.id = config.getInt("id");
		this.port = config.getInt("port");
		this.name = config.getString("name");

		this.controller = new XboxController(port);
	}

	public XboxInputSource(int id, String name, int port) {
		this.id = id;
		this.name = name;
		this.port = port;

		this.controller = new XboxController(port);
	}

	protected XboxInputSource(String name) {
		this.id = -1;
		this.port = -1;
		this.name = name;
		this.controller = null;
	}


	public boolean a() {
		return controller.getAButton();
	}
	public boolean south() {
		return controller.getAButton();
	}

	public boolean b() {
		return controller.getBButton();
	}
	public boolean east() {
		return controller.getBButton();
	}

	public boolean x() {
		return controller.getXboxButton();
	}
	public boolean west() {
		return controller.getXButton();
	}

	public boolean y() {
		return controller.getYButton();
	}
	public boolean north() {
		return controller.getYButton();
	}


	public boolean dPadDown() {
		return controller.getDpadDownButton();
	}

	public boolean dPadLeft() {
		return controller.getDpadLeftButton();
	}

	public boolean dPadRight() {
		return controller.getDpadRightButton();
	}

	public boolean dPadUp() {
		return controller.getDpadUpButton();
	}


	public boolean leftBumper() {
		return controller.getLeftBumperButton();
	}

	public boolean rightBumper() {
		return controller.getRightBumperButton();
	}


	public boolean leftStick() {
		return controller.getLeftStickButton();
	}

	public boolean rightStick() {
		return controller.getRightStickButton();
	}


	public boolean menu() {
		return controller.getMenuButton();
	}
  public boolean start() {
    return controller.getMenuButton();
  }

	public boolean view() {
		return controller.getViewButton();
	}
  public boolean back() {
    return controller.getViewButton();
  }

	public boolean xbox() {
		return controller.getXboxButton();
	}
	public boolean guide() {
		return controller.getXboxButton();
	}


	public float leftX() {
		return (float) controller.getLeftX();
	}

	public float leftY() {
		return (float) controller.getLeftY();
	}

	public float rightX() {
		return (float) controller.getRightX();
	}

	public float rightY() {
		return (float) controller.getRightY();
	}


	public float leftTrigger() {
		return (float) controller.getLeftTrigger();
	}

	public float rightTrigger() {
		return (float) controller.getRightTrigger();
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
    return "XBox";
  }
}
