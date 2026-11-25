package org.team4153.core.config;

import java.util.List;

import com.typesafe.config.Config;
import com.typesafe.config.ConfigFactory;

import org.team4153.core.hardware.Hardware;

/** The HOCON configuration class  */
public class Conf {
	/** The underlying {@link com.typesafe.config.Config}. */
	public static final Config config;

	/** How big the {@link org.team4153.core.hardware.Hardware#hardware} array
	 * should be.
	 */
	public static final int hardwareArraySize;


	static {
		config = ConfigFactory.load();

		List<? extends Config>
			can = config.getConfigList("can"),
			input = config.getConfigList("input");

		// IMPORTANT!! load the hardware array size before touching the Hardware class.
		// if you don't do this, the hardware array will be created as a 0-element array!
		if (config.hasPath("hardwareArraySize"))
			hardwareArraySize = config.getInt("hardwareArraySize");
		else
			hardwareArraySize = 0x1000;

		can.forEach(Hardware::unsafeMakeHardware);
		input.forEach(Hardware::unsafeMakeHardware);
	}
}
