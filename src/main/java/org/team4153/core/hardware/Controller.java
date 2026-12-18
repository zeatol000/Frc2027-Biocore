package org.team4153.core.hardware;


import org.team4153.core.config.ConfigValue.ConfigObject;
import org.team4153.core.config.Prelog;
import org.team4153.core.config.impl.ConfigException;
import org.team4153.core.hardware.impl.input.*;
import org.team4153.core.util.SDLController;

/** Controller inputs such as an XBox controller. */
public interface Controller
	extends
		Hardware,
		Input<Controller>,
		SDLController
{
	
	/** The port of which this controller resides */
	int PORT();

  default String TYPE() {
    return "controller";
  }


	/*static Controller getBy(byte canId) {
		if (CAN.elements[canId] instanceof Controller c)
			return c;

		else
			return null;
	}*/


	/** Internal method for assembling motors by config */
	static Controller unsafeMakeController(ConfigObject self) {
		String cls = self.getString("class").trim().toLowerCase();

		return switch (cls) {
			case "xbox" -> new XboxInputSource(self);
			case "ps3"  -> new Ps3InputSource(self);

			default -> {
				String msg = "Unknown controller type: "+cls+"\nCannot continue execution";
				Prelog.error(msg);
				throw new ConfigException.Other(msg);
			}
		};

		//return el;
	}
}
