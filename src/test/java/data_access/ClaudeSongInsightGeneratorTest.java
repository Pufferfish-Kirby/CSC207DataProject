package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.anthropic.errors.AnthropicInvalidDataException;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicRetryableException;
import entity.Country;
import entity.RankMove;
import entity.Song;
import entity.Trend;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import use_case.explain_song.InsightUnavailableException;
import use_case.explain_song.SongFacts;

class ClaudeSongInsightGeneratorTest {
  private static SongFacts facts(String genre, boolean charted, Integer currentRank) {
    return facts(genre, charted, currentRank, 60, true);
  }

  private static SongFacts facts(
      String genre, boolean charted, Integer currentRank, int streak, boolean reEntry) {
    Map<Country, Integer> world = new EnumMap<>(Country.class);
    world.put(Country.CANADA, 1);
    world.put(Country.US, 4);
    world.put(Country.UK, null);
    world.put(Country.GLOBAL, 12);
    Map<Country, Integer> best = new EnumMap<>(Country.class);
    best.put(Country.CANADA, 1);
    best.put(Country.US, 2);
    best.put(Country.UK, 7);
    best.put(Country.GLOBAL, 3);
    return new SongFacts(
        new Song("spotify:track:1", "Test Song", "Artist A|Artist B", LocalDate.of(2026, 8, 1)),
        Country.CANADA,
        genre,
        LocalDate.of(2026, 9, 10),
        LocalDate.of(2026, 11, 8),
        charted,
        currentRank,
        1,
        5,
        60,
        Trend.RISING,
        7,
        new RankMove(LocalDate.of(2026, 10, 2), 9, 3),
        new RankMove(LocalDate.of(2026, 10, 20), 2, 6),
        1,
        LocalDate.of(2026, 10, 5),
        1200,
        streak,
        reEntry,
        100L,
        1234567L,
        world,
        best,
        List.of("Other One", "Other Two"));
  }

  @Test
  void prompt_containsFactsAndQuestion() {
    String p = ClaudeSongInsightGenerator.buildUserPrompt(facts("Pop", true, 1), "why so long?");
    assertTrue(p.contains("Current rank: 1"));
    assertTrue(p.contains("Fan's question: why so long?"));
    assertTrue(p.contains("Streams in period: 1,234,567"));
    assertTrue(p.contains("Period: Sep 10, 2026 to Nov 8, 2026"));
    assertTrue(p.contains("Biggest jump: #9 → #3 on Oct 2, 2026"));
    assertTrue(
        p.contains(
            "Around the world: Canada #1 · US #4 · UK best #7 (left the chart) · Global #12"));
    assertTrue(p.contains("Artists: Artist A, Artist B"));
    assertTrue(p.contains("Other songs by the artist on this chart: Other One, Other Two"));
    assertTrue(p.contains("Trend: rising"));
    assertTrue(p.contains("Trend window: last 7 days vs. the 7 before"));
    assertTrue(p.contains("Worst rank in period: 5"));
    assertTrue(p.contains("Biggest drop: #2 → #6 on Oct 20, 2026"));
    assertTrue(p.contains("Days charted in period: 60"));
    assertTrue(p.contains("Current streak: 60 days in a row"));
    assertTrue(p.contains("Re-entered the chart in the period: yes"));
    assertTrue(p.contains("Release date: Aug 1, 2026 (100 days before Nov 8, 2026)"));
  }

  @Test
  void prompt_skipsLinesForAbsentValues() {
    String p = ClaudeSongInsightGenerator.buildUserPrompt(facts("Pop", true, null, 0, false), "");
    assertFalse(p.contains("Current streak"));
    assertFalse(p.contains("Re-entered"));
  }

  @Test
  void missingOrBlankKey_failsWithoutCallingTheApi() {
    for (String key : new String[] {null, "", "   "}) {
      InsightUnavailableException error =
          assertThrows(
              InsightUnavailableException.class,
              () -> new ClaudeSongInsightGenerator(key).explain(facts("Pop", true, 1), ""));
      assertEquals(SongInsightProxy.NO_KEY_MESSAGE, error.getMessage());
    }
  }

  @Test
  void unexpectedSdkErrors_becomeInsightUnavailableMessages() {
    String generic = "the AI service returned an error";
    assertEquals(
        generic,
        ClaudeSongInsightGenerator.failureMessage(new AnthropicInvalidDataException("bad json")));
    assertEquals(
        generic,
        ClaudeSongInsightGenerator.failureMessage(new AnthropicRetryableException("retry")));
    assertEquals(
        "could not reach the AI service (check your internet)",
        ClaudeSongInsightGenerator.failureMessage(new AnthropicIoException("down")));
  }

  @Test
  void prompt_noQuestion() {
    String p = ClaudeSongInsightGenerator.buildUserPrompt(facts("Pop", true, 1), "");
    assertTrue(p.contains("The fan did not ask a question."));
  }

  @Test
  void prompt_nullsSayNotAvailable() {
    String p = ClaudeSongInsightGenerator.buildUserPrompt(facts(null, true, 1), "");
    assertTrue(p.contains("Genre: unknown"));
    assertTrue(p.contains("Biggest jump: #9"));
    SongFacts f = facts("Pop", false, null);
    String q = ClaudeSongInsightGenerator.buildUserPrompt(f, "");
    assertTrue(q.contains("Current rank: not on this chart in the period"));
  }
}
