package org.team4153.core.config.impl;

import org.team4153.core.config.ConfigValue;
import static org.team4153.core.config.ConfigValue.*;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static org.team4153.core.config.impl.Scanners.*;

public class Parsers {
  public static final class Parser {
    public final Scanner in;
    public final Function<String, Resolution> resolver;

    public Parser(char[] buf, int startFrom, Function<String, Resolution> resolver) {
      this.in = new Scanner(buf, startFrom);
      this.resolver = resolver;
    }

    public Parser(char[] buf, Function<String, Resolution> resolver) {
      this.in = new Scanner(buf, 0);
      this.resolver = resolver;
    }

    public ConfigValue parse() {
      var t = compilationUnit();
      accept(EOF);
      return t;
    }

// TOKEN CLASSES ---------------------------------------------------------

    public boolean isStatSeqEnd() {
      return in.token == RBRACE || in.token == RBRACKET || in.token == EOF;
    }

// ERROR HANDLING --------------------------------------------------------
    /** The offset where the last syntax error was reported */
    private int lastErrorOffset = - 1;

    /** The StringBuilder to write errors to */
    private final StringBuilder errorStringBuilder = new StringBuilder();
    private String errorStringCache = null;

    /** How many errors have occurred */
    private int errorCount = 0;

    public void syntaxError(String msg) {
      syntaxError(msg, in.offset);
    }

    /** Issue an error at a given offset if beyond the last error offset
     * and update lastErrorOffset. */
    public void syntaxError(String msg, int offset) {
      if (offset > lastErrorOffset) {
        int length = (offset == in.offset && in.strVal != null)
          ? in.strVal.length() : 0;

        syntaxError(msg, offset, offset + length);
        lastErrorOffset = in.offset;
      }
    }

    /** Unconditionally issue an error at a given span, without
     *  updating the lastErrorOffset. */
    public void syntaxError(String msg, int start, int end) {
      errorCount++;
      errorStringBuilder.append(msg);
      if (!msg.endsWith("\n")) errorStringBuilder.append(", ");

      errorStringBuilder
        .append("start offset: 0x").append(Integer.toHexString(start))
        .append(", end offset: 0x").append(Integer.toHexString(end))
        .append(", buf:\n");

      in.printBuffer(errorStringBuilder, start - 10, end + 10);

      errorStringBuilder.append('\n');
    }

    public String finishErrors() {
      if (errorStringCache != null) return errorStringCache;

      errorStringCache = (errorCount == 0)? ""
        : errorStringBuilder
        .append("Finished parsing with ")
        .append(errorCount)
        .append(" errors")
        .toString();

      return errorStringCache;
    }

    public void skip() {
      in.skip();
      lastErrorOffset = in.offset;
    }

    public int accept(int token) {
      int off = in.offset;
      if (in.token != token) {
        syntaxError("expected " + showToken(token) + " but found " + showToken(in.token));
        in.nextToken();
      }
      if (in.token == token)
        in.nextToken();
      return off;
    }

    public int acceptColon() {
      int off = in.offset;
      if (in.token == COLON || in.token == EQUALS) {
        in.nextToken();
        return off;
      }
      else if (in.token == LBRACE) {
        return off;
      }
      else {
        syntaxError("expected colon but found " + showToken(in.token));
        return off;
      }
    }

    public boolean statSepOrEnd(
      ArrayList<ConfigValue> stats,
      boolean noPrevStat,
      String what,
      int altEnd
    ) {
      return statSepOrEndRecur(false, false, noPrevStat, what, altEnd);
    }

    private boolean statSepOrEndRecur(
      boolean sepSeen,
      boolean endSeen,
      boolean noPrevStat,
      String what,
      int altEnd
    ) {
      if (in.isStatSep()) {
        in.nextToken();
        return statSepOrEndRecur(true, endSeen, noPrevStat, what, altEnd);
      }
      else if (isStatSeqEnd() || in.token == altEnd) {
        return false;
      }
      else if (sepSeen || endSeen) {
        return true;
      }
      else {
        int found = in.token;

        syntaxError(
            noPrevStat? "illegal start of "+what+" found"
            : "end of "+what+" expected but "+showToken(found)+" found"
        );

        in.nextToken(); // needed to ensure progress; otherwise we might cycle forever
        skip();
        return true;
      }
    }

// COMBINATORS ----------------------------------------------------------

    public <T> List<T> commaSeparated(Function<ArrayList<T>, T> part) {
      ArrayList<T> ts = new ArrayList<>();
      T leading = part.apply(ts);

      if (in.token == COMMA || in.token == NEWLINE) {
        ts.add(leading);

        while (in.token == COMMA || in.token == NEWLINE) {
          in.nextToken();
          T x = part.apply(ts);

          if (x != null)
            ts.add(x);
        }
      }
      return ts;
    }

    public void voidCommaSeparated(Runnable part) {
      part.run();
      while (in.token == COMMA || in.token == NEWLINE) {
        in.nextToken();
        if (in.token == NEWLINE) in.nextToken();
        part.run();
      }
    }


// ////////////////////////////////////////////////////////////////////////////
    public ConfigValue compilationUnit() {
      if (in.token == LBRACKET) {
        in.nextToken();
        return list();
      }
      else {
        return objectRest();
      }
    }

    public ConfigList list() {
      if (in.token == RBRACKET) {
        in.nextToken();
        return ConfigList.empty;
      }

      List<ConfigValue> ts = listRest();
      accept(RBRACKET);
      ConfigValue[] arr = ts.toArray(ObjectBuilder.EMPTY_CV);
      return new ConfigList(arr);
    }

    public List<ConfigValue> listRest() {
      return commaSeparated(ts -> {
        if (in.token == INCLUDE) {
          in.nextToken();
          addInclude(ts, include());
          return null;
        }
        else {
          return value();
        }
      });
    }


    public ConfigObject object() {
      ConfigObject ob = objectRest();
      accept(RBRACE);
      return ob;
    }

    public ConfigObject objectRest() {
      if (in.token == RBRACE) return ConfigObject.empty;

      ObjectBuilder ob = new ObjectBuilder();

      voidCommaSeparated(() -> {
        if (in.token == INCLUDE) {
          in.nextToken();
          addInclude(ob, include());
        }
        else {
          String key = value(false).stringValue();
          if (in.token == PLUSEQ) {
            in.nextToken();
            ConfigValue val = value();

            objectAdd(ob, key, val, true);
          }
          else {
            acceptColon();
            ConfigValue val = value();

            objectAdd(ob, key, val);
          }
        }
      });

      return ob.build();
    }

    private ConfigValue include() {
      var val = value(false);

      if (val.stringValue() == null || val instanceof Computable) {
        syntaxError("""
          Includes must have a statically known path at parse time, meaning more complicated
          features such as splicing are not allowed. This includes concatenation. To remove
          the uncertainty of inclusion, try using a string literal such as:
              include "required(file(foo.txt))"
          or keep the entire include unquoted:
              include required(file(foo.txt))
          """);
      }
      String str = val.stringValue();

      Resolution res = resolver.apply(str);

      if (res.valid()) {
        char[] buf = res.buf();
        Parser p2 = new Parser(buf, resolver);
        return p2.parse();
      }
      else if (res.required()) {
        syntaxError("failed to resolve include with message: " + res.message());
      }
      return ConfigObject.empty;
    }

    private void objectAdd(ObjectBuilder ob, String key, ConfigValue val) {objectAdd(ob, key, val, false);}
    private void objectAdd(ObjectBuilder ob, String key, ConfigValue val, boolean listAppend) {
      int idx = key.indexOf('.');
      if (idx == -1) {
        ob.add(key, val, listAppend);
      }
      else {
        String part = key.substring(0, idx);
        String rest = key.substring(idx + 1);

        ob.add(part, objectAdd(rest, val), listAppend);
      }
    }

    private ConfigObject objectAdd(String key, ConfigValue val) {
      int idx = key.indexOf('.');
      if (idx == -1) {
        return new ConfigObject(
          new ConfigValue[] {val},
          new String[] {key}
        );
      }
      else {
        String part = key.substring(0, idx);
        String rest = key.substring(idx + 1);

        return new ConfigObject(
          new ConfigValue[] {objectAdd(rest, val)},
          new String[] {part}
        );
      }
    }

    private void addInclude(ObjectBuilder ob, ConfigValue included) {
      if (included instanceof ConfigObject object) {
        ConfigValue[] values = object.unsafeValues();
        String[] keys = object.unsafeKeys();

        for (int i = 0; i < values.length; i++) {
          ob.add(keys[i], values[i]);
        }
      }
      else {
        syntaxError("tried to include config of type "
          + included.type().toString
          + " but an object was required because the include is in an object\n"
        );
      }
    }

    private void addInclude(ArrayList<ConfigValue> ob, ConfigValue included) {
      if (included instanceof ConfigList list) {
        ConfigValue[] values = list.unsafeValues();

        for (int i = 0; i < values.length; i++) {
          ob.add(values[i]);
        }
      }
      else {
        syntaxError("tried to include config of type "
          + included.type().toString
          + " but a list was required because the include is in a list\n"
        );
      }
    }


    public ConfigValue value() {return value(true);} // C1 inline type shizzle
    public ConfigValue value(boolean canConcat) {
      ConfigValue v;
      //boolean canContinue = true;

      if (in.token == NEWLINE) in.nextToken();
      switch (in.token) {
        case QUOTED: case UNQUOTED:
          v = new ConfigString(in.strVal);
          in.nextToken();
          break;
        case SPLICE: case OPTSPLICE:
          boolean opt = in.token == OPTSPLICE;
          in.nextToken();
          v = splice(opt);
          break;
        case LBRACE:
          in.nextToken();
          v = object();
          break;
        case LBRACKET:
          in.nextToken();
          v = list();
          break;
        case TRUE:
          in.nextToken();
          v = ConfigTrue;
          break;
        case FALSE:
          in.nextToken();
          v = ConfigFalse;
          break;
        case NULL:
          in.nextToken();
          v = ConfigNull;
          break;
        case INTLIT: case FLOATLIT: case EXPOLIT:
          v = number();
          break;
        case INCLUDE:
          in.nextToken();
          v = include();
          break;
        default:
          v = ConfigNull;
          syntaxError("Expected value, found " + showToken(in.token));
          in.nextToken();
      }

      if (canConcat) {
        return switch (in.token) {
          case RBRACE, RBRACKET, COMMA, NEWLINE, EOF -> v;
          default -> new Computable.Concat(v, value(true));
        };
      }
      else return v;
    }


    public ConfigValue number() {
      ConfigValue v;
      if (in.token == INTLIT) {
        v = new ConfigInt(Long.parseLong(in.strVal));
      }
      else {
        v = new ConfigFloat(Double.parseDouble(in.strVal));
      }
      in.nextToken();
      return v;
    }


    public Computable.Splice splice(boolean optional) {
      if (in.token == SPLICE || in.token == OPTSPLICE) in.nextToken();

      Computable.Splice s = new Computable.Splice(in.strVal, optional);
      in.nextToken();

      accept(SPLICEEND);
      return s;
    }
  }
}
