package org.team4153.core.config;

import java.util.Arrays;

import org.team4153.core.config.impl.ConfigException.*;

public interface ConfigValue {

  /// Return the {@link Type} of this ConfigValue
  Type type();

  /// Is this ConfigValue a key-value object?
  default boolean isObject() {
    return false;
  }

  /// Is this ConfigValue a list?
  default boolean isList() {
    return false;
  }

  /// Is this ConfigValue a number?
  default boolean isNumber() {
    return false;
  }

  /// Is this ConfigValue a boolean?
  default boolean isBoolean() {
    return false;
  }

  /// Is this ConfigValue null?
  default boolean isNull() {
    return false;
  }

  /// Is this ConfigValue a string?
  default boolean isString() {
    return false;
  }

  /** Is this ConfigValue used as an intermediate between parsing
   * and the final config?
   *
   * HOCON is a bit annoying of a configuration language because it
   * contains advanced features such as splicing, list appending,
   * concatenation, and so on. These features cannot be resolved in
   * the parser and need to be represented in intermediate trees,
   * which get erased before the user sees them.
   *
   * If this returns true, then {@link #type()} and
   * {@link #stringValue()} return null.
   */
  default boolean isIntermediate() {
    return false;
  }

  /// The value of this ConfigValue as a string.
  String stringValue();

// -----------------------------------------------------------------------------------------
  /** This enum represents the type of data of a ConfigValue.
   * It is a constant value that is retrieved by {@link type()}.
   */
  enum Type {
    OBJECT("object"),
    LIST("list"),
    NUMBER("number"),
    BOOLEAN("boolean"),
    NULL("null"),
    STRING("string");

    public final String toString;

    Type(String str) {
     this.toString = str;
    }

    public String toString() {
     return toString;
    }
  }

  record ConfigString(String stringValue) implements ConfigValue {
    public Type type() {
      return Type.STRING;
    }

    public boolean isString() {
      return true;
    }

    public String toString() {
      return stringValue;
    }
  }


  ConfigValue ConfigNull = new ConfigValue() {
    public Type type() {
      return Type.NULL;
    }

    @Override
    public boolean isNull() {
      return true;
    }

    public String stringValue() {
      return "null";
    }

    public String toString() {
      return "null";
    }
  };


  interface ConfigBoolean extends ConfigValue {
    boolean booleanValue();

    static ConfigBoolean of(boolean value) {
      return value ? ConfigTrue : ConfigFalse;
    }

    default ConfigBoolean negate() {
      return booleanValue() ? ConfigFalse : ConfigTrue;
    }

    default Type type() {
      return Type.BOOLEAN;
    }

    default String stringValue() {
      return Boolean.toString(booleanValue());
    }

    default boolean isBoolean() {
      return true;
    }
  }


  ConfigBoolean ConfigTrue = new ConfigBoolean() {
    public ConfigBoolean negate() {
      return ConfigFalse;
    }

    public boolean booleanValue() {
      return true;
    }

    public String stringValue() {
      return "true";
    }

    public String toString() {
      return "true";
    }
    
    public boolean equals(Object that) {
      if (that instanceof ConfigBoolean cb) return !cb.booleanValue();
      else return false;
    }
  };

  ConfigBoolean ConfigFalse = new ConfigBoolean() {
    public ConfigBoolean negate() {
      return ConfigTrue;
    }

    public boolean booleanValue() {
      return false;
    }

    public String stringValue() {
      return "false";
    }

    public String toString() {
      return "false";
    }
    
    public boolean equals(Object that) {
      if (that instanceof ConfigBoolean cb) return cb.booleanValue();
      else return false;
    }
  };


  interface ConfigNumber extends ConfigValue {
    ConfigInt
      ZERO = new ConfigInt(0),
      ONE = new ConfigInt(1),
      NEG_ONE = new ConfigInt(-1);
    ConfigFloat
      PI = new ConfigFloat(Math.PI),
      E = new ConfigFloat(Math.E),
      NaN = new ConfigFloat(Double.NaN),
      Infinity = new ConfigFloat(Double.POSITIVE_INFINITY),
      NEG_INFINITY = new ConfigFloat(Double.NEGATIVE_INFINITY)
    ;

    double doubleValue();
    long longValue();

    // preferable over the constructor as allocation is really slow and bad
    static ConfigNumber of(double value) {
      if (Double.isNaN(value)) return NaN;
      if (Double.isInfinite(value)) return value > 0 ? Infinity : NEG_INFINITY;
      if (value == Math.PI) return PI;
      if (value == Math.E) return E;

      if (value == 0D) return ZERO;
      if (value == 1D) return ONE;
      if (value == -1D) return NEG_ONE;
      
      return new ConfigFloat(value);
    }

    static ConfigNumber of(long value) {
      return switch ((int) value) {
        case 0 -> ZERO;
        case 1 -> ONE;
        case -1 -> NEG_ONE;
        default -> new ConfigInt(value);
      };
    }

    default Type type() {
      return Type.NUMBER;
    }

    default int intValue() {
      return (int) longValue();
    }

    default float floatValue() {
      return (float) doubleValue();
    }

    default short shortValue() {
      return (short) longValue();
    }

    default byte byteValue() {
      return (byte) longValue();
    }

    default boolean isNumber() {
      return true;
    }
  }

  record ConfigFloat(double doubleValue) implements ConfigNumber {
    public long longValue() {
      return (long) doubleValue;
    }

    public int intValue() { // simplify jumps for faster invokes
      return (int) doubleValue;
    }

    public short shortValue() {
      return (short) doubleValue;
    }

    public byte byteValue() {
      return (byte) doubleValue;
    }

    public String stringValue() {
      return Double.toString(doubleValue);
    }
  }

  record ConfigInt(long longValue) implements ConfigNumber {
    public double doubleValue() {
      return (double) longValue;
    }

    public float floatValue() {
      return (float) longValue;
    }

    public String stringValue() {
      return Long.toString(longValue);
    }
  }


  record ConfigList(ConfigValue[] values) implements ConfigValue {
    public static ConfigList empty = new ConfigList(new ConfigValue[0]);

    public int length() {
      return values.length;
    }

    public int size() {
      return values.length;
    }

    public ConfigValue get(int index) {
      return values[index];
    }

    @Override
    public ConfigValue[] values() {
      return values.clone();
    }

    public ConfigValue[] unsafeValues() {
      return values;
    }

    public Type type() {
      return Type.LIST;
    }

    public String stringValue() {
      return Arrays.toString(values);
    }

    public boolean isList() {
      return true;
    }

    public String toString() {
      return "ConfigList(" + values.length + " elements)";
    }
  }


  record ConfigObject(ConfigValue[] values, String[] keys) implements ConfigValue {
    public static ConfigObject empty = new ConfigObject(new ConfigValue[0], new String[0]);

    public int length() {
      return keys.length;
    }

    @Override
    public ConfigValue[] values() {
      return values.clone();
    }

    public ConfigValue[] unsafeValues() {
      return values;
    }

    @Override
    public String[] keys() {
      return keys.clone();
    }

    public String[] unsafeKeys() {
      return keys;
    }

    // call this a lot to maximize C1 chances. C2 is unlikely since config is mostly in init
    public ConfigValue get(String key) {
      int split = key.indexOf('.');

      if (split < 0) {
        int idx = Arrays.binarySearch(keys, key);
        return idx >= 0 ? values[idx] : null;
      }

      String first = key.substring(0, split);
      int idx = Arrays.binarySearch(keys, first);
      if (idx < 0) {
        return null;
      }

      ConfigValue v = values[idx];
      if (v instanceof ConfigObject o) {
        return o.get(key.substring(split + 1));
      }
      else {
        return null;
      }
    }

    public boolean hasPath(String key) {
      int split = key.indexOf('.');

      if (split < 0) {
        return Arrays.binarySearch(keys, key) >= 0;
      }

      String first = key.substring(0, split);
      int idx = Arrays.binarySearch(keys, first);
      if (idx < 0) {
        return false;
      }

      ConfigValue v = values[idx];
      if (v instanceof ConfigObject o) {
        return o.hasPath(key.substring(split + 1));
      }
      else {
        throw new InvalidType(key, Type.OBJECT.toString, v.type().toString);
      }
    }

    public ConfigObject getObject(String key) {
      ConfigValue v = get(key);
      if (v instanceof ConfigObject o) {
        return o;
      }
      else if (v == null) {
        throw new Null(key, Type.OBJECT.toString);
      }
      else {
        throw new InvalidType(key, Type.OBJECT.toString, v.type().toString);
      }
    }

    public ConfigList getList(String key) {
      ConfigValue v = get(key);
      if (v instanceof ConfigList l) {
        return l;
      }
      else if (v == null) {
        throw new Null(key, Type.LIST.toString);
      }
      else {
        throw new InvalidType(key, Type.LIST.toString, v.type().toString);
      }
    }

    public ConfigNumber getNumber(String key) {
      ConfigValue v = get(key);
      if (v instanceof ConfigNumber n) {
        return n;
      }
      else if (v == null) {
        throw new Null(key, Type.NUMBER.toString);
      }
      else {
        throw new InvalidType(key, Type.NUMBER.toString, v.type().toString);
      }
    }

    public double getDouble(String key) {
      return getNumber(key).doubleValue();
    }

    public long getLong(String key) {
      return getNumber(key).longValue();
    }

    public float getFloat(String key) {
      return getNumber(key).floatValue();
    }

    public int getInt(String key) {
      return getNumber(key).intValue();
    }

    public short getShort(String key) {
      return getNumber(key).shortValue();
    }

    public byte getByte(String key) {
      return getNumber(key).byteValue();
    }

    public boolean getBoolean(String key) {
      ConfigValue v = get(key);
      if (v instanceof ConfigBoolean b) {
        return b.booleanValue();
      }
      else if (v == null) {
        throw new Null(key, Type.BOOLEAN.toString);
      }
      else {
        throw new InvalidType(key, Type.BOOLEAN.toString, v.type().toString);
      }
    }

    public boolean getNull(String key) {
      ConfigValue v = get(key);
      return v == null || v.type() == Type.NULL;
    }

    public String getString(String key) {
      ConfigValue v = get(key);
      if (v instanceof ConfigString(String stringValue)) {
        return stringValue;
      }
      else if (v == null) {
        throw new Null(key, Type.STRING.toString);
      }
      else {
        throw new InvalidType(key, Type.STRING.toString, v.type().toString);
      }
    }

    public Type type() {
      return Type.OBJECT;
    }

    public String stringValue() {
      var sb = new StringBuilder("{");

      for (int i = 0; i < values.length; i++) {
        sb.append(keys[i])
          .append(": ")
          .append(values[i].stringValue())
          .append(", ");
      }

      return sb.append("}").toString();
    }

    public boolean isObject() {
      return true;
    }

    public String toString() {
      return "ConfigObject(" + values.length + " elements)";
    }
  }
}
