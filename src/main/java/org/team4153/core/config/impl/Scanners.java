package org.team4153.core.config.impl;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntPredicate;

public class Scanners {

  /// Token int identifiers
  public static final byte
    EMPTY = 0,
    ERROR = 1,
    EOF = 2,

    NEWLINE = 3,     // newline
    IGNOREDWS = 4,   // ignored whitespace (`foo = bar baz` becomes foo = "bar baz", not "barbaz")

    QUOTED = 5,      // quoted strings, including tripple quotes
    UNQUOTED = 6,    // unquoted string
                     // invalid characters: $ " { } [ ] : = , + # ` ^ ? ! @ * & \ whitespace
                     // invalid strings:    "true" "false" "null" numbers

    SPLICE = 7,      // ${foo}
    OPTSPLICE = 8,   // ${?foo}
    SPLICEEND = 9,

    LBRACE = 10,     // {
    RBRACE = 11,     // }
    LBRACKET = 12,   // [
    RBRACKET = 13,   // ]

    COMMA = 14,      // ,
    COLON = 15,      // :
    EQUALS = 16,     // =
    PLUSEQ = 17,     // +=  array append operator... what if we just didn't use this?

    TRUE = 18,       // normally, HOCON doesn't want you to have these as tokens due to unquoted concats,
    FALSE = 19,      // but we just need to make sure that we can understand whitespace in tokens
    NULL = 20,       // owie
    INTLIT = 21,
    FLOATLIT = 22,
    EXPOLIT = 23,
    INCLUDE = 24
    ;

  public static String showToken(int token) {
    return switch (token) {
      case EMPTY -> "empty";
      case ERROR -> "erroneous token";
      case EOF -> "eof";
      case NEWLINE -> "newline";
      case IGNOREDWS -> "ignored whitespace";
      case QUOTED -> "quoted string literal";
      case UNQUOTED -> "unquoted string";
      case SPLICE -> "start of splice";
      case OPTSPLICE -> "start of optional splice";
      case SPLICEEND -> "end of splice";
      case LBRACE -> "'{'";
      case RBRACE -> "'}'";
      case LBRACKET -> "'['";
      case RBRACKET -> "']'";
      case COMMA -> "','";
      case COLON -> "':'";
      case EQUALS -> "'='";
      case PLUSEQ -> "'+='";
      case TRUE -> "true";
      case FALSE -> "false";
      case INTLIT -> "integer literal";
      case FLOATLIT -> "decimal literal";
      case EXPOLIT -> "exponential literal";
      case INCLUDE -> "include";
      default -> "invalid token";
    };
  }



  /// Stores a token and its associated data
  public static sealed class TokenData {
    /// The actual token int identifier
    public int token = EMPTY;

    /// The offset of the first character of this token
    public int offset = 0;

    /// The offset of the character following the token preceeding this one
    public int lastOffset = 0;

    /// The line offset of this token
    public int lineOffset = -1;

    /// The string strVal of the token
    public String strVal = "";

    // The base of a number
    //public int base = 10;

    public void copyFrom(TokenData other) {
      this.token = other.token;
      this.offset = other.offset;
      this.lastOffset = other.lastOffset;
      this.strVal = other.strVal;
      //this.base = other.base;
    }

    public boolean isNewLine() {return token == NEWLINE;}
    public boolean isStatSep() {return isNewLine() || token == COMMA;}

    public boolean isNestedStart() {return token == LBRACE || token == LBRACKET;}
    public boolean isNestedEnd() {return token == RBRACE || token == RBRACKET;}

    public boolean isColon() {return token == EQUALS || token == COLON;} // key {} must be handled by the parser

    public boolean isAfterLineEnd() {return lineOffset >= 0;}
  }



  /** Stores the current region of a scanner and parser within a recursive class.
   * For example, to model the region of `{ [ "foo" ] }`, would be:
   * ```
   * InString(false, InBrackets(InBraces( ... )))
   * ```
   * The outermost region is usually InBraces, unless the first token of the file
   * is an open bracket, in which it will be InBrackets.
   */
  public interface Region {
    /// The outer region to this one. Will be null if this is the outermost region.
    Region outer();

    /// What this region is closed by.
    int closedBy();

    /// Is this one outermost?
    default boolean isOutermost() {return outer() == null;}

    /// Convert this region to a list of regions, starting with this one and ending with the outermost region.
    default List<Region> toList() {
      Region current = this;
      ArrayList<Region> list = new ArrayList<>();

      while (current != null) {
        list.add(current);
        current = current.outer();
      }

      return list;
    }
  }

  public record InBraces(Region outer) implements Region {
    public int closedBy() {return '}';}
  }

  public record InBrackets(Region outer) implements Region {
    public int closedBy() {return ']';}
  }

  public record InString(boolean multiline, Region outer) implements Region {
    public int closedBy() {return '"';}
  }

  public record InSplice(boolean optional, Region outer) implements Region {
    public int closedBy() {return '}';}
  }




  // How many times now have I remade the Scanner from the Scala compiler?
  public static sealed class Scanner extends TokenData {
    public static final boolean tokenStream = false;

    public static final char
      LF = 0x000A, // line feed, \n
      FF = 0x000C, // form feed
      CR = 0x000D, // carriage return, \r
      SU = 0x001A; // the "substitute" character, used for EOF and such



    public final char[] buf;
    public final int startFrom;

    public char ch;
    public int charOffset;
    public int lastCharOffset;
    public int lineStartOffset;
    private static final int lastUnicodeOffset = -1;

    public Scanner(char[] buf, int startFrom) {
      this.buf = buf;
      this.startFrom  = startFrom;
      charOffset      = startFrom;
      lastCharOffset  = startFrom;
      lineStartOffset = startFrom;

      // init: read first char, then token, then setup region
      nextChar();
      do nextToken(); while (token == NEWLINE);
      currentRegion = (token == LBRACKET)? new InBrackets(null) : new InBraces(null);
    }

// CharArrayReader:
    public final void nextChar() {
      final int idx = charOffset;
      lastCharOffset = idx;
      charOffset = idx + 1;
      if (idx >= buf.length) {
        ch = SU;
      }
      else {
        final char c = buf[idx];
        ch = c;
        if (c < ' ') {
          skipCR();
          potentialLineEnd();
        }
      }
    }

    public boolean isUnicodeEscape() {
      return charOffset == lastUnicodeOffset;
    }

    public final char getc() {
      nextChar();
      return ch;
    }

    public final void nextRawChar() {
      final int idx = charOffset;
      lastCharOffset = idx;
      charOffset = idx + 1;
      if (idx >= buf.length) {
        ch = SU;
      }
      else {
        final char c = buf[idx];
        ch = c;
      }
    }

    private void skipCR() {
      if (ch == CR && charOffset < buf.length && buf[charOffset] == LF) {
        charOffset++;
        ch = LF;
      }
    }

    private void potentialLineEnd() {
      if (ch == LF || ch == FF) lineStartOffset = charOffset;
    }

    public final boolean isAtEnd() {
      return charOffset >= buf.length;
    }

    /// Convert the character to an integer in the given base, or -1 if it is not a valid digit.
    public static int digit2int(char ch, int base) {
      int num = (ch <= '9')
        ? ch - '0'
        : (ch >= 'a' && ch <= 'z')
        ? ch - 'a' + 10
        : (ch >= 'A' && ch <= 'Z')
        ? ch - 'A' + 10
        : -1;

      if (0 <= num && num < base) return num;
      return -1;
    }

    /// Is the character a line break character?
    public static boolean isLineBreakChar(char ch) {
      return switch (ch) {
        case LF, FF, CR, SU -> true;
        default -> false;
      };
    }

    /// Is the character whitespace, but not a newline?
    public static boolean isWhitespace(char ch) {
      return ch == ' ' || ch == '\t' || ch == CR;
    }

    /** Is the character a valid unquoted string character?
     * NOTE: this does NOT factor in "//" comments, or whether or not the initial characters
     * parse as "true", "false", "null", or a number.
     */
    public static boolean isUnquotedChar(char ch) {
      return switch (ch) {
        case '$', '"', '{', '}', '[', ']', ':', '=',
             ',', '+', '#', '`', '^', '?', '!', '@',
             '*', '&', '\\',
             ' ', '\t', LF, FF, CR, SU -> false;
        default -> true;
      };
    }

    public final char lookaheadChar() {
      final int idx = charOffset + 1; // new idx
      if (idx >= buf.length) {
        return SU;
      }
      else {
        return buf[idx];
      }
    }

    public final class Lookahead extends Scanner {
      public Lookahead() {
        super(Scanner.this.buf, Scanner.this.startFrom);
        charOffset = Scanner.this.charOffset;
        ch = Scanner.this.ch;
      }
    }


// ScannerCommon:
    public final void error(String msg) {error(msg, offset);}
    public final void error(String msg, int off) { // jsoniter-scala style error messages bc I don't car
      var sb = new StringBuilder(msg);
      if (!msg.endsWith("\n")) sb.append(", ");

      sb.append("offset: 0x").append(Integer.toHexString(off))
        .append(", buf:\n");

      printBuffer(sb, off - 20, off + 20);

      throw new ConfigException.Parse(sb.toString());
    }

    public final void printBuffer(StringBuilder sb, int difStart, int difEnd) {
      sb.append("         | 0  1  2  3  4  5  6  7  8  9  a  b  c  d  e  f  | 0123456789abcdef\n")
        .append("-----------------------------------------------------------------------------\n");

      final char[] line = new char[16];
      final int start = Math.max(0, (difStart/16)*16);
      final int end   = Math.min(buf.length, difEnd + ((difEnd % 16 == 0)? 16 : 16 - (difEnd % 16)));

      for (int i = start; i < end; i += 16) {
        var str = Integer.toHexString(i);
        sb.repeat('0', 8 - str.length())
          .append(str)
          .append(" | ");

        for (int j = 0; j < 16; j++) {
          if (i + j >= buf.length) {
            sb.append((i + j == buf.length)? "EOF" : "   ");
            continue;
          }
          char val = buf[i + j];
          line[j] = val;

          String str2 = Integer.toHexString(val);
          sb.repeat('0', 2 - str2.length())
            .append(str2)
            .append(' ');
        }

        sb.append("| ");

        for (int j = 0; j < 16; j++) {
          if (i + j >= buf.length) {
            sb.append('.');
            continue;
          }
          char val = line[j];
          if (Character.isISOControl(val)) val = '.';
          sb.append(val);
        }
        sb.append('\n');

        if (i + 16 >= buf.length) break;
      }
    }


    protected char[] litBuf = new char[256];
    protected int litBufPos = 0;

    protected final void putChar(char ch) {
      if (litBufPos+1 >= litBuf.length) {
        char[] newBuf = new char[litBuf.length * 2];
        System.arraycopy(litBuf, 0, newBuf, 0, litBuf.length);
        litBuf = newBuf;
      }
      litBuf[litBufPos++] = ch;
    }

    protected final void clearLitBuf() {
      litBufPos = 0;
      Arrays.fill(litBuf, (char) 0);
    }


    public final void finishNamed() { // finishNamedToken(IDENTIFIER, this)
      this.strVal = new String(litBuf, 0, litBufPos);
      clearLitBuf();
      this.token = UNQUOTED; // closest we have to identifiers

      //int converted = toToken(this.strVal);
      //if (converted != EOF) this.token = converted;
    }

    public final void finishNamedToken(int idtoken, TokenData target) {
      target.strVal = new String(litBuf, 0, litBufPos);
      clearLitBuf();
      target.token = idtoken;
    }

    /*public final int toToken(String s) {
      if (s == null) return EOF;
      return switch (s) {
        case "true" -> TRUE;
        case "false" -> FALSE;
        case "null" -> NULL;
        default -> UNQUOTED;
      };
    }*/

    public final void setStrVal() {
      trimStrVal();
      strVal = new String(litBuf, 0, litBufPos + 1);
      clearLitBuf();
    }

    protected final void setStrValSaved() {
      trimStrVal();
      strVal = new String(litBuf, 0, ++litBufPos);
    }

    public final void trimStrVal() {
      char c;
      while (litBufPos >= 0 && (
        (c = litBuf[litBufPos]) == '\0'
          || c == ' '
          || c == '\t'
          || c == LF
          || c == FF
        )
      ) litBuf[litBufPos--] = 0;
    }


// Scanner:
    /// One lookahead token
    public final TokenData next = new TokenData();
    /// One history token
    private final TokenData prev = new TokenData();

    /** The current region described as a recursive class.
     * This defaults to {@link InBraces}, unless the first token is a bracket,
     * in which it is a {@link InBrackets}.
     */
    public Region currentRegion; // initialized in constructor

    private boolean skipping = false;

    public final void skip() {
      final Region lastRegion = currentRegion;
      final List<Region> lastRegionList = lastRegion.toList();
      skipping = true;

      int noProgress = 0, prevOffset = offset;

      // I am very sorry for this condition
      // stop skipping if it's EOF, if not, then skip over nested regions.
      while (!(
        token == EOF
        || (currentRegion == lastRegion)
          && (isStatSep()
          || ((token == RBRACE | token == RBRACKET)
            && lastRegionList.stream().anyMatch((Region x) -> x.closedBy() == token))
          //|| (token == COMMA && lastRegionList.stream().anyMatch(x -> x.commasExpected()))
          )
      ) && noProgress < 3) {
        nextToken();
        if (offset <= prevOffset) noProgress++;
        else {
          prevOffset = offset;
          noProgress = 0;
        }
      }

      skipping = false;
    }


    public final int skipToken() {
      int off = offset;
      nextToken();
      return off;
    }


    // This could be useful?
    //private inline def dropUntil(inline matches: Region => Boolean): Unit =
    //  while !matches(currentRegion) && !currentRegion.isOutermost do
    //    currentRegion = currentRegion.enclosing

    public final void adjustSepRegions(int lastToken) {
      switch (lastToken) {
        case LBRACKET -> currentRegion = new InBrackets(currentRegion);
        case LBRACE -> currentRegion = new InBraces(currentRegion);
        case RBRACE -> {
          while (!(currentRegion instanceof InBraces) && !currentRegion.isOutermost())
            currentRegion = currentRegion.outer();

          if (!currentRegion.isOutermost())
            currentRegion = currentRegion.outer();
        }
        case RBRACKET -> {
          if (currentRegion instanceof InBrackets)
            currentRegion = currentRegion.outer();
        }
        case SPLICE -> currentRegion = new InSplice(false, currentRegion);
        case OPTSPLICE -> currentRegion = new InSplice(true, currentRegion);
        case SPLICEEND -> currentRegion = currentRegion.outer();
        case QUOTED, UNQUOTED -> {
          if (currentRegion instanceof InString)
            currentRegion = currentRegion.outer();
        }
        default -> {}
      }
    }


    public static boolean canEndStatToken(int tok) {
      return switch (tok) {
        case QUOTED, UNQUOTED, SPLICEEND, TRUE, FALSE,
             NULL, INTLIT, FLOATLIT, EXPOLIT, RBRACE,
             RBRACKET -> true;
        default -> false;
      };
    }

    public static boolean canStartStatToken(int tok) {
      return switch (tok) {
        case QUOTED, UNQUOTED, TRUE, FALSE, NULL, INTLIT,
             FLOATLIT, EXPOLIT, LBRACE, LBRACKET, INCLUDE -> true;
        default -> false;
      };
    }

    /// Read a token or copy it from `next` tokenData
    private void getNextToken(int lastToken) {
      if (next.token == EMPTY) {
        lastOffset = lastCharOffset;
        fetchToken();
        if (token == ERROR) adjustSepRegions(QUOTED);
      }
      else {
        this.copyFrom(next);
        next.token = EMPTY;
      }
    }

    /// Produce next token
    public final void nextToken() {
      final int lastToken = token;
      //final String lastStr = strVal;
      adjustSepRegions(lastToken);
      getNextToken(lastToken);
      if (isAfterLineEnd()) handleNewLine(lastToken);
      //postProcessToken(lastToken , lastStr);

      if (tokenStream && !(this instanceof Lookahead)) {
        System.out.print('[' + show() + ']');

        debugTokensPrintedInThisLine++;
        if (debugTokensPrintedInThisLine > 10) {
          System.out.println();
          debugTokensPrintedInThisLine = 0;
        }
      }
    }
    private int debugTokensPrintedInThisLine = 0; // 10 out of 10 name right here

    public final String show() {
      return switch (token) {
        case INTLIT -> "int(" + strVal + ')';
        case FLOATLIT -> "float(" + strVal + ')';
        case EXPOLIT -> "expo(" + strVal + ')';
        case QUOTED -> "quoted(" + strVal + ')';
        case UNQUOTED -> "unquoted(" + strVal + ')';
        default -> showToken(token);
      };
    }

    public final void handleNewLine(int lastToken) {
      boolean newlineIsSeparating = false;

      if (canEndStatToken(lastToken)
      && canStartStatToken(token)) {
        insert(NEWLINE, lineOffset);
      }
    }

    /// Insert token at assumed offset in front of the current one.
    public final void insert(int token, int offset) {
      assert next.token == EMPTY : next;
      next.copyFrom(this);
      this.token = token;
      this.offset = offset;
    }

    public final void peekAhead() {
      prev.copyFrom(this);
      getNextToken(token);
    }

    public final void reset() {
      next.copyFrom(this);
      this.copyFrom(prev);
    }


    //public final void postProcessToken(int lastToken, String lastStr) {
    //}

    private boolean pastBlankLine() {
      return pastBlankLineRecur(offset, lastOffset, false);
    }

    private boolean pastBlankLineRecur(int end, int idx, boolean isBlank) {
      if (idx >= end) return false;
      char ch = buf[idx];
      if (ch == LF || ch == FF) {
        return isBlank || pastBlankLineRecur(end, idx + 1, true);
      }
      return pastBlankLineRecur(end, idx + 1, isBlank && ch <= ' ');
    }


    private String toUnicode(char c) {
      var s = Integer.toHexString(c);
      return new StringBuilder("\\u")
        .repeat("0", 4 - s.length())
        .append(s)
        .toString();
    }

    private boolean isSupplementary(char high, IntPredicate test) {return isSupplementary(high, test, true);}
    private boolean isSupplementary(char high, IntPredicate test, boolean strict) {
      if (!Character.isHighSurrogate(high)) return false;

      boolean res = false;
      char low = lookaheadChar();
      if (Character.isLowSurrogate(low)) {
        var codepoint = Character.toCodePoint(high, low);
        if (Character.isValidCodePoint(codepoint)) {
          if (test.test(codepoint)) {
            putChar(high);
            putChar(low);
            nextChar();
            nextChar();
            res = true;
          }
        }
        else error(
          "illegal character '"+toUnicode(high)+toUnicode(low)+'\''
        );
      }
      else if (!strict) {
        putChar(high);
        nextChar();
        res = true;
      }
      else error(
        "illegal character '"+toUnicode(high)+"' missing low surrogate"
      );

      return res;
    }

    private boolean atSupplementary(char ch, IntPredicate test) {
      if (!Character.isHighSurrogate(ch)) return false;
      char hi = ch;
      char lo = lookaheadChar();
      if (!Character.isLowSurrogate(lo)) return false;
      var codepoint = Character.toCodePoint(hi, lo);
      return Character.isValidCodePoint(codepoint) && test.test(codepoint);
    }


    // here is where the actual fun part begins!
    protected final void fetchToken() {
      offset = charOffset - 1;
      lineOffset = (lastOffset < lineStartOffset)? lineStartOffset : -1;
      strVal = null;
      //  $ " { } [ ] : = , + # ` ^ ? ! @ * & \ whitespace
      //  "true" "false" "null" numbers
      switch (ch) {
        case ' ', '\t', CR, FF, LF -> {
          boolean newline = false;

          while (switch (ch) {
            case ' ', '\t', CR -> true;
            case LF, FF -> {
              newline = true; // skip multiple newlines
              yield true;
            }
            default -> false;
          }) nextChar();

          //if (newline) token = NEWLINE;
          //else fetchToken(); // this was probably just an indent or something
          fetchToken();
        }
        case '$' -> fetchSplice();
        case '"' -> fetchQuoted();
        case '{' -> {nextChar(); token = LBRACE;}
        case '}' -> {nextChar(); token = (currentRegion instanceof InSplice)? SPLICEEND : RBRACE;}
        case '[' -> {nextChar(); token = LBRACKET;}
        case ']' -> {nextChar(); token = RBRACKET;}
        case ':' -> {nextChar(); token = COLON;}
        case '=' -> {nextChar(); token = EQUALS;}
        case ',' -> {nextChar(); token = COMMA;}
        case '+' -> {
          nextChar();
          if (ch == '=') {
            nextChar();
            token = PLUSEQ;
          }
          else error("Expected '=' after '+', but got '" + ch + "'");
        }
        case '#' -> {
          skipHashComment();
          fetchToken();
        }
        case '`', '^', '?', '!', '@', '*', '&', '\\' -> error(
          "\nThe character "+ch+" is not allowed in unquoted strings in HOCON and is reserved for future use.\n"
        );
        case SU -> {
          if (isAtEnd()) token = EOF;
          else {
            error("Illegal character");
            nextChar();
          }
        }
        /*case '0' -> error("""
          HOCON restricts the use of leading zeros in all number cases.
          This defaults to unquoted strings. To prevent unexpected
          initialization behavior, this implementation of HOCON does not
          allow leading zeros in numbers at all. Sorry!
          If this was meant to be a string, consider adding quotes.
          """);*/
        case '1', '2', '3', '4', '5', '6', '7', '8', '9', '0', '-' -> fetchNumber();
        //case 't' -> checkTrue();
        //case 'f' -> checkFalse();
        //case 'n' -> checkNull();
        default -> fetchOther();
      }
    }

    private void skipHashComment() {
      while (!isAtEnd() && !(ch == LF || ch == CR || ch == FF || ch == SU)) nextChar();
    }

    /// Returns true if a comment was skipped
    private boolean skipComment() {
      if (ch == '#') {
        skipHashComment();
        return true;
      }
      else if (ch != '/') return false;

      nextChar();
      if (ch == '/') {
        while (!isAtEnd() && !(ch == LF || ch == CR || ch == FF || ch == SU)) nextChar();
        return true;
      }
      return false;
    }

    private void fetchSplice() {
      nextChar();
      if (ch == '{') {
        nextChar();
        if (ch == '?') {
          nextChar();
          token = OPTSPLICE;
        }
        else {
          token = SPLICE;
        }
      }
      else error("Unexpected character after '$': " + ch);
    }


// LITERALS ------------------------------------------------------------------
    private void fetchQuoted() {
      nextChar();
      if (ch == '"') {
        nextChar();
        if (ch == '"') {
          nextRawChar();
          getRawStringLit();
        }
        else {
          token = QUOTED;
          strVal = "";
        }
      } else {
        getStringLit();
      }
    }

    private void getStringLit() {
      getLitChars('"');
      if (ch == '"') {
        setStrVal();
        nextChar();
        token = QUOTED;
      }
      else error("Unclosed string literal");
    }

    private void getRawStringLit() {
      if (ch == '\"') {
        nextRawChar();
        if (isTripleQuote()) {
          setStrVal();
          token = QUOTED;
        }
        else getRawStringLit();
      }
      else if (ch == SU)
        error("Unclosed multi-line string literal");
      else {
        putChar(ch);
        nextRawChar();
        getRawStringLit();
      }
    }

    private boolean isTripleQuote() {
      if (ch == '"') {
        nextRawChar();
        if (ch == '"') {
          nextChar();
          while (ch == '"') {
            putChar(ch);
            nextChar();
          }
          return true;
        }
        else {
          putChar('"');
          putChar('"');
          return false;
        }
      }
      else {
        putChar('"');
        return false;
      }
    }

    protected void getLitChar() {
      if (ch == '\\') {
        nextChar();
        charEscape();
      }
      else if (!isSupplementary(ch, (_) -> true, false)) {
        putChar(ch);
        nextChar();
      }
    }

    private void charEscape() {
      boolean bump = true;
      switch (ch) {
        case 'b' -> putChar('\b');
        case 't' -> putChar('\t');
        case 'n' -> putChar('\n');
        case 'f' -> putChar('\f');
        case 'r' -> putChar('\r');
        case '\"' -> putChar('\"');
        case '\'' -> putChar('\'');
        case '\\' -> putChar('\\');
        case '/' -> putChar('/');
        case 'u', 'U' -> {uEscape(); bump = false;}
        default -> error("Invalid escape sequence", charOffset - 1);
      }
      if (bump) nextChar();
    }

    private void uEscape() {
      while (ch == 'u' || ch == 'U') nextChar();
      int cp = 0;
      for (int i = 0; i < 4; i++) {
        int digit = digit2int(ch, 16);
        if (digit < 0) error("invalid character in unicode escape sequence", charOffset - 1);
        int shift = (3 - i) << 2; // times 4 but faster
        cp += digit << shift;
        nextChar();
      }
      putChar((char) cp);
    }

    private void getLitChars(char delimiter) {
      while (
        ch != delimiter
        && !isAtEnd()
        && (ch != SU && ch != CR && ch != LF || isUnicodeEscape())
      ) getLitChar();
    }

    protected void getFraction() {
      token = FLOATLIT;
      while ('0' <= ch && ch <= '9') {
        putChar(ch);
        nextChar();
      }
      if (ch == 'e' || ch == 'E') {
        var la = new Lookahead();
        la.nextChar();
        if (la.ch == '+' || la.ch == '-') {
          la.nextChar();
        }
        if ('0' <= la.ch && la.ch <= '9') {
          putChar(ch);
          nextChar();
          if (ch == '+' || ch == '-') {
            putChar(ch);
            nextChar();
          }
          while ('0' <= ch && ch <= '9') {
            putChar(ch);
            nextChar();
          }
        }
        token = EXPOLIT;
      }
      // hocon spec tells us to just literally ignore if a string is after a number
      // lmao
    }

    private void fetchNumber() {
      if (ch == '-') {
        putChar('-');
        nextChar();
      }
      while (digit2int(ch, 10) >= 0) {
        putChar(ch);
        nextChar();
      }
      token = INTLIT;
      if (ch == '.') {
        char lookahead = lookaheadChar();
        if ('0' <= lookahead && lookahead <= '9') {
          putChar('.');
          nextChar();
          getFraction();
        }
      }
      else if ((ch & 0xDF) == 'E') {
        getFraction();
      }
      setStrVal();
    }


    /*private void checkTrue() {
      assert ch == 't';
      var la = new Lookahead();
      la.nextChar();
      if (la.ch == 'r') {
        la.nextChar();
        if (la.ch == 'u') {
          la.nextChar();
          if (la.ch == 'e') {
            nextChar();
            nextChar();
            nextChar();
            nextChar();
            token = TRUE;
            return;
          }
        }
      }
      fetchOther();
    }

    private void checkFalse() {
      assert ch == 'f';
      var la = new Lookahead();
      la.nextChar();
      if (la.ch == 'a') { // theres probably a better way of doing this...
        la.nextChar();
        if (la.ch == 'l') {
          la.nextChar();
          if (la.ch == 's') {
            la.nextChar();
            if (la.ch == 'e') {
              nextChar();
              nextChar();
              nextChar();
              nextChar();
              nextChar();
              token = FALSE;
              return;
            }
          }
        }
      }
      fetchOther();
    }

    private void checkNull() {
      assert ch == 'n';
      var la = new Lookahead();
      la.nextChar();
      if (la.ch == 'u') {
        la.nextChar();
        if (la.ch == 'l') {
          la.nextChar();
          if (la.ch == 'l') {
            nextChar();
            nextChar();
            nextChar();
            nextChar();
            token = NULL;
            return;
          }
        }
      }
      fetchOther();
    }*/

    private void fetchOther() {
      token = UNQUOTED;
      // invalid characters: $ " { } [ ] : = , + # ` ^ ? ! @ * & \ whitespace
      // invalid strings:    "true" "false" "null" numbers
      loop: while (true) switch (ch) {
        case '$', '"', '{', '}', '[', ']', ':', '=',
             ',', '+', '#', '`', '^', '?', '!', '@',
             '*', '&', '\\', CR, FF, LF, SU -> { // ignore space and tab as those are concatenated anyway.
          break loop;
        }
        case '/' -> {
          if (skipComment()) {
            break loop;
          }
          else {
            putChar('/');
            nextChar();
          }
        }
        case ' ' -> {
          setStrValSaved();
          if (strVal.equals("include")) {
            token = INCLUDE;
            nextChar();
            clearLitBuf();
            return;
          }
          else {
            putChar(' ');
            nextChar();
          }
        }
        default -> {
          putChar(ch);
          nextChar();
        }
      }

      setStrVal();

      switch (strVal) {
        case "true":  token = TRUE;  break;
        case "false": token = FALSE; break;
        case "null":  token = NULL;  break;
        case "include": token = INCLUDE;
        default:
      }
    }
  }
}
