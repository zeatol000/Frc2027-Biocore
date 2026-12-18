package org.team4153.core.config.impl;

public sealed interface ConfigException {

  final class InvalidType extends RuntimeException implements ConfigException {
    public InvalidType(String path, String expected, String actual) {
      super("Invalid type at path '"+path+"': expected "+expected+", got "+actual);
    }

    public InvalidType(String path, String expected, String actual, Throwable cause) {
      super("Invalid type at path '"+path+"': expected "+expected+", got "+actual, cause);
    }
  }

  final class Null extends RuntimeException implements ConfigException {
    public Null(String path, String expected) {
      super("Null at path '"+path+"': expected "+expected);
    }

    public Null(String path, String expected, Throwable cause) {
      super("Null at path '"+path+"': expected "+expected, cause);
    }
  }

  final class ConcatMismatch extends RuntimeException implements ConfigException {
    public ConcatMismatch(String expected, String actual) {
      super("Concatenation type mismatch: expected "+expected+", got "+actual);
    }

    public ConcatMismatch(String expected, String actual, Throwable cause) {
      super("Concatenation type mismatch: expected "+expected+", got "+actual, cause);
    }
  }

  final class BadValue extends RuntimeException implements ConfigException {
    public BadValue(String path) {
      super("Bad value at path '"+path+"'");
    }

    public BadValue(String path, Throwable cause) {
      super("Bad value at path '"+path+"'", cause);
    }

    public BadValue(String path, String message) {
      super("Bad value at path '"+path+"', "+message);
    }
  }

  final class IO extends RuntimeException implements ConfigException {
    public IO(String message) {
      super(message);
    }

    public IO(String message, Throwable cause) {
      super(message, cause);
    }
  }

  final class Missing extends RuntimeException implements ConfigException {
    public Missing(String path) {
      super("Missing x at path: '"+path+"'");
    }
  }

  final class Parse extends RuntimeException implements ConfigException {
    public Parse(String message) {
      super(message);
    }
  }

  final class UnresolvedSubstitution extends RuntimeException implements ConfigException {
    public UnresolvedSubstitution(String first, String second) {
      super("Path '"+first+"' is trying to substitute '"+second+"', but second is trying to substitute '"+first+"'");
    }
  }

  final class IllegalOperator extends RuntimeException implements ConfigException {
    public IllegalOperator(String operator, String type) {
      super("Illegal operator: '"+operator+"' for type '"+type+"'");
    }

    public IllegalOperator(String operator) {
      super("Illegal operator: '"+operator+"'");
    }
  }

  final class Other extends RuntimeException implements ConfigException {
    public Other(String message) {
      super(message);
    }

    public Other(String message, Throwable cause) {
      super(message, cause);
    }
  }
}

// object
// list
// number
// boolean
// null
// string
