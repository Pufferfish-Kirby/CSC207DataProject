package dataaccess;

import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Country;
import entity.Song;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import usecase.explainsong.RankMove;
import usecase.explainsong.SongFacts;
import usecase.explainsong.Trend;

class ClaudeSongInsightGeneratorTest {
  private static SongFacts facts(String genre, boolean charted, Integer currentRank) {
    Map<Country, Integer> world = new EnumMap<>(Country.class);
    world.put(Country.CANADA, 1);
    world.put(Country.US, 4);
    world.put(Country.UK, null);
    world.put(Country.GLOBAL, 12);
    return new SongFacts(
        new Song(
            "spotify:track:1",
            "Test Song",
            List.of("Artist A", "Artist B"),
            List.of("spotify:artist:a", "spotify:artist:b"),
            LocalDate.of(2026, 8, 1)),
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
        new RankMove(LocalDate.of(2026, 10, 2), 9, 3),
        null,
        1,
        LocalDate.of(2026, 10, 5),
        1200,
        60,
        false,
        100L,
        1234567L,
        world,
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
    assertTrue(p.contains("Around the world: Canada #1 · US #4 · UK not charting · Global #12"));
    assertTrue(p.contains("Artists: Artist A, Artist B"));
    assertTrue(p.contains("Other songs by the artist on this chart: Other One, Other Two"));
    assertTrue(p.contains("Trend: rising"));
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
