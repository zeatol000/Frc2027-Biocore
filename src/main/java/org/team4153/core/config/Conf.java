package org.team4153.core.config;

import java.util.List;

import com.typesafe.config.*;
import com.typesafe.config.ConfigException.*;

import org.team4153.core.hardware.Hardware;

/** The HOCON configuration class  */
public final class Conf {
  private Conf() {}

	/** The underlying {@link com.typesafe.config.Config}. */
	public static final Config config;

	/** How big the {@link org.team4153.core.hardware.Hardware#hardware} array
	 * should be.
	 */
	public static final int hardwareArraySize;


	static {
		config = ConfigFactory.load();

		List<? extends Config>
			hw = config.getConfigList("hardware");

		// IMPORTANT!! load the hardware array size before touching the Hardware class.
		// if you don't do this, the hardware array will be created as a 0-element array!
		if (config.hasPath("hardwareArraySize"))
			hardwareArraySize = config.getInt("hardwareArraySize");
		else
			hardwareArraySize = 0x1000;

		hw.forEach(Hardware::unsafeMakeHardware);
	}
}
