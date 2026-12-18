package org.team4153.core.config.impl;

import org.team4153.core.config.ConfigValue;
import org.team4153.core.config.impl.ConfigException.*;

// caching and invokevirtual do actually outweigh the benefits of record optimization
// when these will likely end up going onto the heap before being resolved.
public abstract sealed class Computable implements ConfigValue {
  public final Type type() {return null;}
  public final String stringValue() {return null;}
  public final boolean isIntermediate() {return true;}

  private ConfigValue cache;

  // this one isn't final because of Splice needing to handle null output
  public ConfigValue compute() {
    if (cache == null) {
      cache = computeImpl();
    }
    return cache;
  }

  protected abstract ConfigValue computeImpl();



  /** Splice in another path
   */
  public static final class Splice extends Computable {
    private byte cached = 0; // 0 for not cached, 1 for cached, -1 for not found
    public final String path;
    public final boolean optional;
    public ConfigObject root;
    public String thisPath;

    /** Constructor.
     * @param path The path to splice in.
     * @param optional If the path is not found, should null be placed (false) or ignored (true)?
     */
    public Splice(String path, boolean optional) {
      this.path = path;
      this.optional = optional;
    }

    @Override
    public ConfigValue compute() {
      if (cached == -1) return null;
      return super.compute();
    }

    /** Resolve the path. Returns null if not found. */
    protected ConfigValue computeImpl() {
      cached = 1;
      ConfigValue v = root.get(path);

      return switch (v) {
        case null -> { // we actually can't handle optional here
          cached = -1;
          yield null;
        }

        case Splice s -> {
          if (s.path.equals(thisPath)) { // NOTE: this is assuming that the root is the same
            throw new UnresolvedSubstitution(path, s.path);
          }

          yield s.compute();
        }
        case Computable c -> c.compute();
        default -> v;
      };
    }
  }


  /** Concatenate two values together. */
  public static final class Concat extends Computable {
    public final ConfigValue left, right;

    public Concat(ConfigValue left, ConfigValue right) {
      this.left = left;
      this.right = right;
    }

    protected ConfigValue computeImpl() {
      ConfigValue left = this.left, right = this.right;

      if (left instanceof Splice s) {
        var l = s.compute();
        if (l == null)
          if (s.optional) return right;
          else left = ConfigNull;
        else left = l;
      }
      else if (left instanceof Computable c) left = c.compute();

      if (right instanceof Splice s) {
        var r = s.compute();
        if (r == null)
          if (s.optional) return left;
          else right = ConfigNull;
        else right = r;
      }
      else if (right instanceof Computable c) right = c.compute();

      return concat(left, right);
    }

    // this method is used by multiple other places so it is static
    public static ConfigValue concat(ConfigValue left, ConfigValue right) {
      Type lt = left.type(), rt = right.type();

      // merge objects
      if (lt == Type.OBJECT) {
        if (rt != Type.OBJECT) throw new ConcatMismatch("object", rt.toString); // concat mismatch

        return ObjectBuilder.merge((ConfigObject) left, (ConfigObject) right);
      }
      // append lists
      else if (lt == Type.LIST) {
        if (rt != Type.LIST) throw new ConcatMismatch("list", rt.toString);

        return ObjectBuilder.merge((ConfigList) left, (ConfigList) right);
      }
      // string concat by default
      else {
        return new ConfigString(left.stringValue() + right.stringValue());
      }
    }
  }



  /** Any simple mathematical operator. Does not factor in optional splices.
   * Null operations will always produce another null.
   * + addition
   * - subtraction
   * * multiplication
   * / division
   * % modulo
   * ^ exponentiation or bitwise xor
   *
   * < less than
   * > greater than
   * = equality
   * L less than or equal to
   * G greater than or equal to
   *
   * & and (logical or bitwise)
   * | or  (logical or bitwise)
   */
  public static final class Expr extends Computable {
    private final ConfigValue left, right;
    private final char op;

    /**
     * @param left the left operand.
     * @param right the right operand.
     * @param op the operator. One of: +, -, *, /, %, ^, <, >, =, L, G, &, |
     */
    public Expr(ConfigValue left, ConfigValue right, char op) {
      this.left = left;
      this.right = right;
      this.op = op;
    }

    protected ConfigValue computeImpl() {
      ConfigValue left = this.left, right = this.right;

      if (left instanceof Computable c) left = c.compute();
      if (right instanceof Computable c) right = c.compute();

      // extra null checks as Splice.compute may return null, not config null
      if (left == null || left.isNull() ||
         right == null || right.isNull()) return ConfigNull;

      Type lt = left.type(), rt = right.type();

      return switch (lt) {
        case Type.OBJECT, Type.LIST, Type.STRING -> { // try to concatenate
          if (op != '+') throw new IllegalOperator(String.valueOf(op), lt.toString);
          yield Concat.concat(left, right);
        }
        case Type.NUMBER -> {
          if (rt != Type.NUMBER) yield Concat.concat(left, right);

          double l = ((ConfigNumber) left).doubleValue();
          double r = ((ConfigNumber) right).doubleValue();

          yield switch (op) {
            case '+' -> ConfigNumber.of(l + r);
            case '-' -> ConfigNumber.of(l - r);
            case '*' -> ConfigNumber.of(l * r);
            case '/' -> ConfigNumber.of(l / r);
            case '%' -> ConfigNumber.of(l % r);
            case '^' -> ConfigNumber.of(Math.pow(l, r));

            case '=' -> ConfigBoolean.of(l == r);
            case '<' -> ConfigBoolean.of(l < r);
            case '>' -> ConfigBoolean.of(l > r);
            case 'L' -> ConfigBoolean.of(l <= r);
            case 'G' -> ConfigBoolean.of(l >= r);

            default -> throw new IllegalOperator(String.valueOf(op), lt.toString);
          };
        }
        case Type.BOOLEAN -> {
          if (rt != Type.BOOLEAN) throw new Other("boolean operators must have a boolean on the right operand");

          boolean l = ((ConfigBoolean) left).booleanValue();
          boolean r = ((ConfigBoolean) right).booleanValue();

          yield switch (op) {
            case '^' -> ConfigBoolean.of(l ^ r);
            case '&' -> ConfigBoolean.of(l & r);
            case '|' -> ConfigBoolean.of(l | r);

            default -> throw new IllegalOperator(String.valueOf(op), lt.toString);
          };
        }
        case Type.NULL -> Concat.concat(left, right);
      };
    }
  }


  /** A prefix-esque operator. Does not factor in optional splices.
   * Null operations will always produce another null.
   * + identity
   * - negation
   * ~ bitwise not
   * ! logical not
   */
  public static final class UnaryExpr extends Computable {
    public final ConfigValue value;
    public final char op;

    /**
     * @param value The x to operate on.
     * @param op The operator to apply. One of: +, -, ~, !
     */
    public UnaryExpr(ConfigValue value, char op) {
      this.value = value;
      this.op = op;
    }

    protected ConfigValue computeImpl() {
      ConfigValue value = this.value;
      if (value instanceof Computable c) value = c.compute();
      if (value == null || value.isNull()) return ConfigNull;

      return switch (value) {
        case ConfigInt(long v) -> switch (op) {
          case '+' -> value;
          case '-' -> ConfigNumber.of(-v);
          case '~' -> ConfigNumber.of(~v);
          case '!' -> ConfigBoolean.of(v == 0);
          default -> throw new IllegalOperator(String.valueOf(op), "number");
        };

        case ConfigFloat(double v) -> switch (op) {
          case '+' -> value;
          case '-' -> ConfigNumber.of(-v);
          case '~' -> ConfigNumber.of(~(long)v);
          case '!' -> ConfigBoolean.of(v == 0);
          default -> throw new IllegalOperator(String.valueOf(op), "number");
        };

        case ConfigBoolean b -> switch (op) {
          case '!' -> b.negate();
          case '+' -> b.booleanValue()? ConfigInt.ONE: ConfigInt.ZERO;     // boolean to int promotion
          case '-' -> b.booleanValue()? ConfigInt.ZERO: ConfigInt.ONE;     // inverted boolean to int promotion
          case '~' -> b.booleanValue()? ConfigInt.NEG_ONE: ConfigInt.ZERO; // negated boolean to int promotion
          default -> throw new IllegalOperator(String.valueOf(op), "boolean");
        };
        default -> throw new IllegalOperator(String.valueOf(op), value.toString());
      };
    }
  }


  /*
  ** Represents a function that can be computed such as sin(x). *
  public interface Function {
    final class Abs extends Computable {
      private ConfigValue strVal;

      public Abs(ConfigValue strVal) {
        this.strVal = strVal;
      }

      protected ConfigValue computeImpl() {
        if (strVal instanceof Computable c) strVal = c.compute();
        if (strVal == null || strVal.isNull()) return ConfigNull;

        return switch (strVal) {
          case ConfigInt(long v) -> ConfigNumber.of(Math.abs(v));
          case ConfigFloat(double v) -> ConfigNumber.of(Math.abs(v));
          default -> throw new IllegalOperator("abs", strVal.toString());
        };
      }
    }

    final class Acos extends Computable {
      private ConfigValue strVal;

      public Acos(ConfigValue strVal) {
        this.strVal = strVal;
      }

      protected ConfigValue computeImpl() {
        if (strVal instanceof Computable c) strVal = c.compute();
        if (strVal == null || strVal.isNull()) return ConfigNull;

        if (strVal instanceof ConfigNumber n)
          return ConfigNumber.of(Math.acos(n.doubleValue()));

        else throw new IllegalOperator("acos", strVal.toString());
      }
    }

    final class Asin extends Computable {
      private ConfigValue strVal;

      public Asin(ConfigValue strVal) {
        this.strVal = strVal;
      }

      protected ConfigValue computeImpl() {
        if (strVal instanceof Computable c) strVal = c.compute();
        if (strVal == null || strVal.isNull()) return ConfigNull;

        if (strVal instanceof ConfigNumber n)
          return ConfigNumber.of(Math.asin(n.doubleValue()));

        else throw new IllegalOperator("asin", strVal.toString());
      }
    }

    final class Atan extends Computable {
      private ConfigValue y, x;

      public Atan(ConfigValue y, ConfigValue x) {
        this.y = y;
        this.x = x;
      }

      protected ConfigValue computeImpl() {
        if (y instanceof Computable c) y = c.compute();
        if (x instanceof Computable c) x = c.compute();
        if (y == null || y.isNull() || x == null || x.isNull()) return ConfigNull;

        if (y instanceof ConfigNumber ny && x instanceof ConfigNumber nx)
          return ConfigNumber.of(Math.atan2(ny.doubleValue(), nx.doubleValue()));

        else throw new IllegalOperator("atan2",
          ((y instanceof ConfigNumber)? x: y).toString());
      }
    }

    final class Cbrt extends Computable {
      public ConfigValue strVal;

      public Cbrt(ConfigValue strVal) {
        this.strVal = strVal;
      }

      protected ConfigValue computeImpl() {
        ConfigValue strVal = this.strVal;
        if (strVal instanceof Computable c) strVal = c.compute();
        if (strVal == null || strVal.isNull()) return ConfigNull;

        if (strVal instanceof ConfigNumber n)
          return ConfigNumber.of(Math.cbrt(n.doubleValue()));

        else throw new IllegalOperator("cbrt", strVal.toString());
      }
    }

    final class Ceil extends Computable {
      private ConfigValue strVal;

      public Ceil(ConfigValue strVal) {
        this.strVal = strVal;
      }

      protected ConfigValue computeImpl() {
        if (strVal instanceof Computable c) strVal = c.compute();
        if (strVal == null || strVal.isNull()) return ConfigNull;

        if (strVal instanceof ConfigNumber n)
          return ConfigNumber.of(Math.ceil(n.doubleValue()));

        else throw new IllegalOperator("ceil", strVal.toString());
      }
    }

    final class Cos extends Computable {
      private ConfigValue strVal;

      public Cos(ConfigValue strVal) {
        this.strVal = strVal;
      }

      protected ConfigValue computeImpl() {
        if (strVal instanceof Computable c) strVal = c.compute();
        if (strVal == null || strVal.isNull()) return ConfigNull;

        if (strVal instanceof ConfigNumber n)
          return ConfigNumber.of(Math.cos(n.doubleValue()));

        else throw new IllegalOperator("cos", strVal.toString());
      }
    }

    final class Cosh extends Computable {
      private ConfigValue strVal;

      public Cosh(ConfigValue strVal) {
        this.strVal = strVal;
      }

      protected ConfigValue computeImpl() {
        if (strVal == null || strVal.isNull()) return ConfigNull;

        if (strVal instanceof ConfigNumber n)
          return ConfigNumber.of(Math.cosh(n.doubleValue()));

        else throw new IllegalOperator("cosh", strVal.toString());
      }
    }

    final class Exp extends Computable {
      private ConfigValue strVal;

      public Exp(ConfigValue strVal) {
        this.strVal = strVal;
      }

      protected ConfigValue computeImpl() {
        if (strVal == null || strVal.isNull()) return ConfigNull;

        if (strVal instanceof ConfigNumber n)
          return ConfigNumber.of(Math.exp(n.doubleValue()));

        else throw new IllegalOperator("exp", strVal.toString());
      }
    }

    final class Floor extends Computable {
      private ConfigValue strVal;

      public Floor(ConfigValue strVal) {
        this.strVal = strVal;
      }

      protected ConfigValue computeImpl() {
        if (strVal instanceof Computable c) strVal = c.compute();
        if (strVal == null || strVal.isNull()) return ConfigNull;

        if (strVal instanceof ConfigNumber n)
          return ConfigNumber.of(Math.floor(n.doubleValue()));

        else throw new IllegalOperator("floor", strVal.toString());
      }
    }

    final class Hypot extends Computable {
      private ConfigValue x;
      private ConfigValue y;

      public Hypot(ConfigValue x, ConfigValue y) {
        this.x = x;
        this.y = y;
      }

      protected ConfigValue computeImpl() {
        if (x instanceof Computable c) x = c.compute();
        if (y instanceof Computable c) y = c.compute();
        if (x == null || x.isNull() || y == null || y.isNull()) return ConfigNull;

        if (x instanceof ConfigNumber nx && y instanceof ConfigNumber ny)
          return ConfigNumber.of(Math.hypot(nx.doubleValue(), ny.doubleValue()));

        else throw new IllegalOperator("hypot", x.toString());
      }
    }

    final class LogE extends Computable {
      private ConfigValue strVal;

      public LogE(ConfigValue strVal) {
        this.strVal = strVal;
      }

      protected ConfigValue computeImpl() {
        if (strVal instanceof Computable c) strVal = c.compute();
        if (strVal == null || strVal.isNull()) return ConfigNull;

        if (strVal instanceof ConfigNumber n)
          return ConfigNumber.of(Math.log(n.doubleValue()));

        else throw new IllegalOperator("log", strVal.toString());
      }
    }

    final class Log10 extends Computable {
      private ConfigValue strVal;

      public Log10(ConfigValue strVal) {
        this.strVal = strVal;
      }

      protected ConfigValue computeImpl() {
        if (strVal instanceof Computable c) strVal = c.compute();
        if (strVal == null || strVal.isNull()) return ConfigNull;

        if (strVal instanceof ConfigNumber n)
          return ConfigNumber.of(Math.log10(n.doubleValue()));

        else throw new IllegalOperator("log10", strVal.toString());
      }
    }


    final class LogB extends Computable {
      private ConfigValue base, strVal;

      public LogB(ConfigValue base, ConfigValue strVal) {
        this.base = base;
        this.strVal = strVal;
      }

      protected ConfigValue computeImpl() {
        if (base instanceof Computable c) base = c.compute();
        if (strVal instanceof Computable c) strVal = c.compute();
        if (base == null || base.isNull() || strVal == null || strVal.isNull()) return ConfigNull;

        if (base instanceof ConfigNumber nb && strVal instanceof ConfigNumber nv)
          return ConfigNumber.of(Math.log(nv.doubleValue()) / Math.log(nb.doubleValue()));

        else throw new IllegalOperator("logb", base.toString());
      }
    }


    final class Max extends Computable {
      private ConfigValue a, b;

      public Max(ConfigValue a, ConfigValue b) {
        this.a = a;
        this.b = b;
      }

      protected ConfigValue computeImpl() {
        if (a instanceof Computable c) a = c.compute();
        if (b instanceof Computable c) b = c.compute();
        if (a == null || a.isNull() || b == null || b.isNull()) return ConfigNull;

        if (a instanceof ConfigNumber na && b instanceof ConfigNumber nb)
          return ConfigNumber.of(Math.max(na.doubleValue(), nb.doubleValue()));

        else throw new IllegalOperator("max", a.toString());
      }
    }

    final class Min extends Computable {
      private ConfigValue a, b;

      public Min(ConfigValue a, ConfigValue b) {
        this.a = a;
        this.b = b;
      }

      protected ConfigValue computeImpl() {
        if (a instanceof Computable c) a = c.compute();
        if (b instanceof Computable c) b = c.compute();
        if (a == null || a.isNull() || b == null || b.isNull()) return ConfigNull;

        if (a instanceof ConfigNumber na && b instanceof ConfigNumber nb)
          return ConfigNumber.of(Math.min(na.doubleValue(), nb.doubleValue()));

        else throw new IllegalOperator("min", a.toString());
      }
    }
  }
  // */
}