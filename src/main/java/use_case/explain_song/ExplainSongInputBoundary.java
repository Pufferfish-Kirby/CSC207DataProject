package use_case.explain_song;

/** Entry point of the explain-song use case, called by the controller. */
public interface ExplainSongInputBoundary {

  /**
   * Explains a song's chart run and hands the result to the output boundary.
   *
   * @param inputData the fan's request
   */
  void execute(ExplainSongInputData inputData);
}
