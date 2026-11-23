package use_case.explain_song;

/** Writes a plain-language explanation of a song's chart run. */
public interface SongInsightGenerator {

  /**
   * Explains the facts, optionally answering the fan's question.
   *
   * @param facts the chart facts
   * @param question the fan's question, or an empty string if none
   * @return the explanation text
   * @throws InsightUnavailableException if no explanation could be produced
   */
  String explain(SongFacts facts, String question) throws InsightUnavailableException;
}
