package org.team4153.core.config;

import static java.lang.System.out;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Logging utilities that do not interact with the config. This class puts an
 * extra '!' after the format to mark that it was not printed with the nomral
 * Log class. This is to allow for simple message reporting before the config's
 * static constructor has been invoked as accessing static fields without it
 * causes issues.
 *
 * Eg:
 * robot accesses Conf for the first time
 * -> Conf invokes the static constructor
 * -> static constructor creates hardware elements
 * -> hardware elements attempt to access the normal Log class
 * -> Log class's static constructor runs
 * -> the Log static constructor tries to access logging fields in Conf.config
 * -> since the Conf static constructor has not finished, this accessing may
 *    cause issues.
 * -> Logging can no longer happen.
 *
 * However with Prelog, it ignores the Conf class so static construction can
 * happen properly.
 *
 * 90% of the time, this will not happen.
 */
public final class Prelog {
  private Prelog() {}

	public static final DateTimeFormatter format =
		DateTimeFormatter.ofPattern("yyyy-MM-dd/HH:mm:ss.n"); // S for fraction-of-second or n for nano-of-second.

  public static String now() {
    return LocalDateTime.now().format(format);
  }

	/** Log a raw message */
	public static void print(String message) {
		out.println(message);
	}

	/** Log a message with info formatting */
	public static void info(String message) {
		message = "INF! " + now() + " " + message;
		out.println(message);
	}

	/** Log a message with warning formatting */
	public static void warn(String message) {
		message = "WRN! " + now() + " " + message;
		out.println(message);
	}

	/** Log a message with error formatting */
	public static void error(String message) {
		message = "ERR! " + now() + " " + message;
		out.println(message);
	}
}
