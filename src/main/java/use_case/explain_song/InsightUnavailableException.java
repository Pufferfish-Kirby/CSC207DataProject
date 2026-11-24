package use_case.explain_song;

/** Signals that an explanation could not be generated. */
public class InsightUnavailableException extends Exception {
  private static final long serialVersionUID = 1L;

  /**
   * Creates the exception.
   *
   * @param reason a short reason suitable for showing to the fan
   */
  public InsightUnavailableException(String reason) {
    super(reason);
  }
}
