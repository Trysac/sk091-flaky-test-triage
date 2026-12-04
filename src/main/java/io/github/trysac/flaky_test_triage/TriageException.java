package io.github.trysac.flaky_test_triage;

/** Base error of the library, carrying a stable machine-readable code. */
public final class TriageException extends RuntimeException {
  private static final long serialVersionUID = 1L;
  private static final int MAX_MESSAGE = 200;

  private final String code;

  /**
   * Creates an error.
   *
   * @param code stable machine-readable code, for example {@code usage}
   * @param message human-readable message, clipped to 200 characters
   */
  public TriageException(String code, String message) {
    super(clip(message));
    this.code = code;
  }

  /**
   * Creates an error with a cause.
   *
   * @param code stable machine-readable code, for example {@code io-error}
   * @param message human-readable message, clipped to 200 characters
   * @param cause the underlying failure
   */
  public TriageException(String code, String message, Throwable cause) {
    super(clip(message), cause);
    this.code = code;
  }

  /**
   * Returns the stable machine-readable code.
   *
   * @return the code
   */
  public String code() {
    return code;
  }

  private static String clip(String message) {
    return message.length() > MAX_MESSAGE ? message.substring(0, MAX_MESSAGE) : message;
  }
}
