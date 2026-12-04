package io.github.trysac.flaky_test_triage;

/** Blanks comments and string contents of a Java source while keeping the line structure. */
final class Stripper {
  private static final char NL = 10;
  private static final char TAB = 9;
  private static final char CR = 13;
  private static final char QUOTE = 34;
  private static final char APOS = 39;
  private static final char BACKSLASH = 92;
  private static final String TRIPLE = new String(new char[] {QUOTE, QUOTE, QUOTE});

  private enum State {
    CODE,
    LINE,
    BLOCK,
    STRING,
    CHAR,
    TEXT
  }

  private Stripper() {}

  /**
   * Returns two views of the source with the same number of lines: comments blanked with string
   * contents kept, and comments and string contents both blanked.
   */
  static String[] strip(String src) {
    int n = src.length();
    StringBuilder kept = new StringBuilder(n);
    StringBuilder code = new StringBuilder(n);
    State state = State.CODE;
    int i = 0;
    while (i < n) {
      char c = src.charAt(i);
      char next = i + 1 < n ? src.charAt(i + 1) : ' ';
      boolean triple = src.startsWith(TRIPLE, i);
      switch (state) {
        case CODE -> {
          if (c == '/' && next == '/') {
            both(kept, code, "  ");
            state = State.LINE;
            i += 2;
          } else if (c == '/' && next == '*') {
            both(kept, code, "  ");
            state = State.BLOCK;
            i += 2;
          } else if (triple) {
            both(kept, code, TRIPLE);
            state = State.TEXT;
            i += 3;
          } else if (c == QUOTE) {
            put(kept, code, c, c);
            state = State.STRING;
            i++;
          } else if (c == APOS) {
            put(kept, code, c, c);
            state = State.CHAR;
            i++;
          } else {
            char o = c;
            if (c == TAB || c == CR) {
              o = ' ';
            }
            put(kept, code, o, o);
            i++;
          }
        }
        case LINE -> {
          char o = blank(c);
          put(kept, code, o, o);
          if (c == NL) {
            state = State.CODE;
          }
          i++;
        }
        case BLOCK -> {
          if (c == '*' && next == '/') {
            both(kept, code, "  ");
            state = State.CODE;
            i += 2;
          } else {
            char o = blank(c);
            put(kept, code, o, o);
            i++;
          }
        }
        case STRING, CHAR -> {
          char quote = state == State.STRING ? QUOTE : APOS;
          if (c == BACKSLASH && i + 1 < n) {
            kept.append(c).append(next);
            code.append(blank(c)).append(blank(next));
            i += 2;
          } else if (c == quote || c == NL) {
            put(kept, code, c, c);
            state = State.CODE;
            i++;
          } else {
            put(kept, code, c, ' ');
            i++;
          }
        }
        case TEXT -> {
          if (triple) {
            both(kept, code, TRIPLE);
            state = State.CODE;
            i += 3;
          } else if (c == BACKSLASH && i + 1 < n) {
            kept.append(c).append(next);
            code.append(' ').append(blank(next));
            i += 2;
          } else {
            put(kept, code, c, blank(c));
            i++;
          }
        }
      }
    }
    return new String[] {kept.toString(), code.toString()};
  }

  private static char blank(char c) {
    return c == NL ? NL : ' ';
  }

  private static void put(StringBuilder a, StringBuilder b, char x, char y) {
    a.append(x);
    b.append(y);
  }

  private static void both(StringBuilder a, StringBuilder b, String text) {
    a.append(text);
    b.append(text);
  }
}
