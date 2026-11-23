package use_case.explain_song;

/** Receives the result of the explain-song use case, implemented by the presenter. */
public interface ExplainSongOutputBoundary {

  /**
   * Presents a successful result.
   *
   * @param outputData the facts and explanation to show
   */
  void prepareSuccessView(ExplainSongOutputData outputData);

  /**
   * Presents a failure.
   *
   * @param errorMessage a short message for the fan
   */
  void prepareFailView(String errorMessage);
}
