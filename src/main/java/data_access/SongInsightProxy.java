package data_access;

import java.util.HashMap;
import java.util.Map;
import use_case.explain_song.InsightUnavailableException;
import use_case.explain_song.SongFacts;
import use_case.explain_song.SongInsightGenerator;

/**
 * Stands in front of the real explanation writer (Proxy pattern). Every request passes through here
 * first: it stops early when no API key is set, reuses an earlier answer for the same song and
 * question, and lets only one request reach the AI at a time. Failures are not saved, so trying
 * again later can still work.
 */
public class SongInsightProxy implements SongInsightGenerator {

  /** The reason shown when no API key is set. */
  static final String NO_KEY_MESSAGE =
      "no API key is set (" + ClaudeSongInsightGenerator.API_KEY_VARIABLE + ")";

  private final SongInsightGenerator realGenerator;
  private final String apiKey;
  private final Map<Request, String> savedAnswers = new HashMap<>();

  /**
   * Creates the proxy.
   *
   * @param realGenerator the writer that actually calls the AI
   * @param apiKey the API key read from the environment, or null if none is set
   */
  public SongInsightProxy(SongInsightGenerator realGenerator, String apiKey) {
    this.realGenerator = realGenerator;
    this.apiKey = apiKey;
  }

  /**
   * Checks the key and the saved answers, and only then asks the real writer. Synchronized so a
   * double click waits for the first answer and then gets it from the saved answers.
   */
  @Override
  public synchronized String explain(SongFacts facts, String question)
      throws InsightUnavailableException {
    if (!hasKey(apiKey)) {
      throw new InsightUnavailableException(NO_KEY_MESSAGE);
    }
    Request request = new Request(facts, question);
    String saved = savedAnswers.get(request);
    if (saved != null) {
      return saved;
    }
    String answer = realGenerator.explain(facts, question);
    savedAnswers.put(request, answer);
    return answer;
  }

  /**
   * Tells whether an API key is usable.
   *
   * @param key the key, possibly null
   * @return true if the key is not null and not blank
   */
  static boolean hasKey(String key) {
    return key != null && !key.isBlank();
  }

  /** One request: the same facts and question always get the same saved answer. */
  private record Request(SongFacts facts, String question) {}
}
