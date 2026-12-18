package org.team4153.core.config;

import java.util.List;

import org.team4153.core.config.ConfigValue.*;
import org.team4153.core.config.impl.*;
import org.team4153.core.hardware.Hardware;
import org.team4153.core.util.Either;
import org.team4153.core.util.Either.Left;
import org.team4153.core.util.Either.Right;

/** The HOCON configuration class  */
public final class Conf {
  private Conf() {}

	/** The config. */
	public static final ConfigObject config;

	/** How big the {@link org.team4153.core.hardware.Hardware#hardware} array
	 * should be.
	 */
	public static final int hardwareArraySize;


	static {
		config = switch (fromResource("application.conf")) {
      case Left(ConfigValue c) when c instanceof ConfigObject obj -> obj;
      case Left(ConfigValue c) -> {
        Prelog.error("config from application.conf is not a ConfigObject");
        throw new Error("""
            Initialization of ConfigObject config in class org.team4153.core.config.Conf
            failed when the target resoultion (application.conf) did not parse as
            a ConfigObject
            """);
      }
      case Right(Either<String, ConfigException> either) -> throw switch (either) {
        case Left(String str) -> {
          Prelog.error(str);
          yield new RuntimeException("""
              Initialization of ConfigObject config in class org.team4153.core.config.Conf
              failed with an error.
              """);
        }
        case Right(ConfigException c) -> (RuntimeException) c;
      };
    };


		
    ConfigList hw = config.getList("hardware");

		// IMPORTANT!! load the hardware array size before touching the Hardware class.
		// if you don't do this, the hardware array will be created as a 0-element array!
		if (config.hasPath("hardwareArraySize"))
			hardwareArraySize = config.getInt("hardwareArraySize");
		else
			hardwareArraySize = 0x1000;

    for (int i = 0; i < hw.length(); i++) {
      if (hw.get(i) instanceof ConfigObject obj) {
		    Hardware.unsafeMakeHardware(obj);
      }
    }
	}




  /** Get either a valid config value or an error from a String.
   * Errors are either the string message or an exception.
   */
  public static Either<ConfigValue, Either<String, ConfigException> >
    fromString(String str) {
    var res = Resolution.fromString(str, true);
    return fromResolution(res);
  } 


  /** Get either a valid config value or an error from a classpath resource.
   * Errors are either the string message or an exception.
   */
  public static Either<ConfigValue, Either<String, ConfigException> >
    fromResource(String str) {
    var res = Resolution.resolve(str);
    return fromResolution(res);
  }
  
  /** Get either a valid config value or an error from a Resolution.
   * Errors are either the string message or an exception.
   */
  public static Either<ConfigValue, Either<String, ConfigException> >
    fromResolution(Resolution res) {
    try {
      var parser = new Parsers.Parser(res.buf(), Resolution::resolve);

      var tree = parser.parse();

      var err = parser.finishErrors();

      if (err.isEmpty()) {
        // TODO: transform
        return new Left<>(tree);
      }
      else {
        return new Right<>(new Left<>(err));
      }
    }
    catch (RuntimeException e) {
      if (e instanceof ConfigException ce) {
        return new Right<>(new Right<>(ce));
      }
      throw e;
    }
  }
}
