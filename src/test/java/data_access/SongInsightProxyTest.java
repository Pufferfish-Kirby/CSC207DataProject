package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import use_case.explain_song.InsightUnavailableException;
import use_case.explain_song.SongFacts;
import use_case.explain_song.SongInsightGenerator;

class SongInsightProxyTest {

  /** Fake writer that counts how often the "AI" is reached. */
  private static final class CountingGenerator implements SongInsightGenerator {
    private int calls;
    private boolean fail;

    @Override
    public String explain(SongFacts facts, String question) throws InsightUnavailableException {
      calls++;
      if (fail) {
        throw new InsightUnavailableException("down");
      }
      return "answer " + calls;
    }
  }

  private final CountingGenerator real = new CountingGenerator();

  @Test
  void noKey_stopsBeforeTheAi() {
    SongInsightProxy proxy = new SongInsightProxy(real, " ");
    InsightUnavailableException e =
        assertThrows(InsightUnavailableException.class, () -> proxy.explain(null, ""));
    assertEquals(SongInsightProxy.NO_KEY_MESSAGE, e.getMessage());
    assertEquals(0, real.calls);
  }

  @Test
  void sameRequest_reusesSavedAnswer() throws InsightUnavailableException {
    SongInsightProxy proxy = new SongInsightProxy(real, "key");
    assertEquals("answer 1", proxy.explain(null, "why?"));
    assertEquals("answer 1", proxy.explain(null, "why?"));
    assertEquals(1, real.calls);
  }

  @Test
  void differentQuestion_asksAgain() throws InsightUnavailableException {
    SongInsightProxy proxy = new SongInsightProxy(real, "key");
    proxy.explain(null, "why?");
    assertEquals("answer 2", proxy.explain(null, "how?"));
    assertEquals(2, real.calls);
  }

  @Test
  void failures_areNotSaved() throws InsightUnavailableException {
    SongInsightProxy proxy = new SongInsightProxy(real, "key");
    real.fail = true;
    assertThrows(InsightUnavailableException.class, () -> proxy.explain(null, ""));
    real.fail = false;
    assertEquals("answer 2", proxy.explain(null, ""));
  }
}
