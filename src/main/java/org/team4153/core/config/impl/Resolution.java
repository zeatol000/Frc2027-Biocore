package org.team4153.core.config.impl;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.sql.ResultSet;
import java.util.EnumSet;

public record Resolution(
  EnumSet<Modifier> modifiers,
  boolean valid,
  char[] buf,
  String message,
  String source
) {
  public EnumSet<Modifier> modifiers() {
    return modifiers.clone();
  }

  public enum Modifier {
    REQUIRED,
    FILE,
    URL,
    RESOURCE,
    ;

    public static boolean compatible(Modifier a, Modifier b) {
      if (a == b) return true;

      return switch (a) {
        case REQUIRED -> true;
        case FILE     -> !(b == URL || b == RESOURCE);
        case URL      -> !(b == FILE || b == RESOURCE);
        case RESOURCE -> !(b == FILE || b == URL);
      };
    }

    public static boolean compatible(EnumSet<Modifier> mods) {
      for (Modifier a : mods) { // garbage code but whatever
        for (Modifier b : mods) {
          if (!compatible(a, b))
            return false;
        }
      }
      return true;
    }

    /// USE THIS INSTEAD OF valueOf
    public static Modifier of(String str) {
      if (str.equalsIgnoreCase("required")) return REQUIRED; 
      else if (str.equalsIgnoreCase("resource")
          || str.equalsIgnoreCase("classpath")) return RESOURCE;
      else if (str.equalsIgnoreCase("url")) return URL;
      else if (str.equalsIgnoreCase("file")) return FILE;
      //else if (str.equalsIgnoreCase("")) 
      else return null;
    }
  }

  public boolean required() {return modifiers.contains(Modifier.REQUIRED);}

  public boolean isFile() {return modifiers.contains(Modifier.FILE);}
  public boolean isUrl() {return modifiers.contains(Modifier.URL);}
  public boolean isResource() {return modifiers.contains(Modifier.RESOURCE);}


  /** Try to get a Resolution from a String that contains the modifiers and path. */
  public static Resolution resolve(final String str) {
    EnumSet<Modifier> modifiers = EnumSet.noneOf(Modifier.class);

    String leftOver = str;
    for (int index = leftOver.indexOf('(');
         index >= 0;
         index = leftOver.indexOf('(')
    ) {
      String mod = leftOver.substring(0, index);
      leftOver   = leftOver.substring(index + 1);

      mod = mod.trim().toUpperCase();

      Modifier m = Modifier.of(mod);
      if (m != null) modifiers.add(m);
    }
    if (leftOver.indexOf(')') != -1) {
      leftOver = leftOver.substring(0, leftOver.indexOf(')'));
    }

    return resolve(modifiers, leftOver);
  }


  /** Try to get a Resolution from given modifiers and path */
  public static Resolution resolve(EnumSet<Modifier> modifiers, String path) {
    if (!Modifier.compatible(modifiers))
      return new Resolution(modifiers, false, null, "incompatible modifiers", null);

    try (
      InputStream is =
        (modifiers.contains(Modifier.URL))  ? URI.create(path).toURL().openStream()
       :(modifiers.contains(Modifier.FILE)) ? new FileInputStream(path)
       : ClassLoader.getSystemResourceAsStream(path)
    ) {
      if (is == null) {
        return new Resolution(modifiers, false, null,
          "Could not get InputStream. Does '"+path+"' exist?", path);
      }

      byte[] bs = is.readAllBytes();

      char[] cs = new char[bs.length];
      for (int i = 0; i < bs.length; i++) {
        cs[i] = (char) bs[i];
      }

      return new Resolution(modifiers, true, cs, null, path);
    }
    catch (Exception e) {
      return new Resolution(modifiers, false, null, "Exception: " + e.getMessage(), path);
    }
  }


  /** Get a Resolution from a string */
  public static Resolution fromString(String str, boolean required) {
    EnumSet<Modifier> modifiers = required
      ? EnumSet.of(Modifier.REQUIRED)
      : EnumSet.noneOf(Modifier.class);

    char[] cs = str.toCharArray();

    return new Resolution(modifiers, true, cs, null, "");
  }
}
