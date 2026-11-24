package use_case.explain_song;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.ChartEntry;
import entity.ChartHistory;
import entity.Country;
import entity.RankMove;
import entity.Song;
import entity.Trend;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SongFactsCalculatorTest {
  private static final LocalDate LATEST = LocalDate.parse("2026-11-08");
  private static final LocalDate START = LocalDate.parse("2026-10-01");
  private static final String US = Country.US.code();
  private static final Song SONG = new Song("spotify:track:1", "Title", "A", null);

  private final SongFactsCalculator calculator = new SongFactsCalculator();

  private static ChartEntry entry(LocalDate date, int rank) {
    return entry(date, rank, 0L, "NO_CHANGE");
  }

  private static ChartEntry entry(LocalDate date, int rank, long streams, String status) {
    return new ChartEntry(date, Country.CANADA.code(), rank, streams, 1, date, 10, 3, status);
  }

  /** Builds entries on consecutive days from START, one per rank. */
  private static List<ChartEntry> run(int... ranks) {
    List<ChartEntry> entries = new ArrayList<>();
    for (int i = 0; i < ranks.length; i++) {
      entries.add(entry(START.plusDays(i), ranks[i]));
    }
    return entries;
  }

  private static int[] repeat(int rank, int times) {
    int[] ranks = new int[times];
    Arrays.fill(ranks, rank);
    return ranks;
  }

  private static int[] concat(int[] first, int[] second) {
    int[] all = new int[first.length + second.length];
    System.arraycopy(first, 0, all, 0, first.length);
    System.arraycopy(second, 0, all, first.length, second.length);
    return all;
  }

  private static Map<Country, ChartHistory> histories(Country country, List<ChartEntry> entries) {
    Map<Country, ChartHistory> map = new EnumMap<>(Country.class);
    if (!entries.isEmpty()) {
      map.put(country, new ChartHistory(entries));
    }
    return map;
  }

  private static Map<Country, LocalDate> latestDates() {
    Map<Country, LocalDate> map = new EnumMap<>(Country.class);
    for (Country c : Country.values()) {
      map.put(c, LATEST);
    }
    return map;
  }

  private SongFacts facts(List<ChartEntry> entries) {
    return facts(SONG, entries);
  }

  private SongFacts facts(Song song, List<ChartEntry> entries) {
    return calculator.calculate(
        song, Country.CANADA, histories(Country.CANADA, entries), latestDates(), null, List.of());
  }

  @Test
  void rising_whenRecentWeekBetterByMoreThan3() {
    SongFacts facts = facts(run(concat(repeat(10, 7), repeat(5, 7))));
    assertEquals(Trend.RISING, facts.trend());
  }

  @Test
  void steady_whenWithin3() {
    SongFacts facts = facts(run(concat(repeat(5, 7), repeat(6, 7))));
    assertEquals(Trend.STEADY, facts.trend());
  }

  @Test
  void fading_whenRecentWeekWorse() {
    SongFacts facts = facts(run(concat(repeat(5, 7), repeat(20, 7))));
    assertEquals(Trend.FADING, facts.trend());
  }

  @Test
  void fullRun_comparesSevenDaysAgainstSevenBefore() {
    assertEquals(7, facts(run(concat(repeat(10, 7), repeat(5, 7)))).trendWindowDays());
  }

  @Test
  void shortRun_capsWindowAtHalfTheDays() {
    SongFacts facts = facts(run(concat(repeat(10, 5), repeat(5, 5))));
    assertEquals(5, facts.trendWindowDays());
    assertEquals(Trend.RISING, facts.trend());
  }

  @Test
  void bestRankByCountry_coversCountriesThatLeftTheChart() {
    Map<Country, ChartHistory> histories = new EnumMap<>(Country.class);
    histories.put(
        Country.US,
        new ChartHistory(
            List.of(
                new ChartEntry(LATEST.minusDays(14), US, 6, 0L, 4, LATEST, 5, 5, "NO_CHANGE"),
                new ChartEntry(LATEST.minusDays(13), US, 3, 0L, 4, LATEST, 5, 5, "NO_CHANGE"))));
    SongFacts facts =
        calculator.calculate(SONG, Country.CANADA, histories, latestDates(), null, List.of());
    assertEquals(3, facts.bestRankByCountry().get(Country.US));
    assertNull(facts.latestRankByCountry().get(Country.US));
    assertNull(facts.bestRankByCountry().get(Country.CANADA));
    assertEquals(List.of(Country.values()), List.copyOf(facts.bestRankByCountry().keySet()));
  }

  @Test
  void shortRun_notEnoughData_noMoves() {
    SongFacts facts = facts(run(5, 5, 5));
    assertEquals(Trend.NOT_ENOUGH_DATA, facts.trend());
    assertEquals(0, facts.trendWindowDays());
    assertNull(facts.biggestJump());
    assertNull(facts.biggestDrop());
  }

  @Test
  void jumpAndDrop_onlyConsecutiveDays() {
    List<ChartEntry> entries =
        List.of(
            entry(LocalDate.parse("2026-10-01"), 10),
            entry(LocalDate.parse("2026-10-02"), 4),
            entry(LocalDate.parse("2026-10-03"), 9),
            entry(LocalDate.parse("2026-10-05"), 1));
    SongFacts facts = facts(entries);
    assertEquals(new RankMove(LocalDate.parse("2026-10-02"), 10, 4), facts.biggestJump());
    assertEquals(new RankMove(LocalDate.parse("2026-10-03"), 4, 9), facts.biggestDrop());
  }

  @Test
  void currentRank_nullWhenNotOnLatestChart() {
    SongFacts facts = facts(List.of(entry(LocalDate.parse("2026-10-05"), 7)));
    assertNull(facts.currentRank());
    assertEquals(0, facts.currentStreak());
  }

  @Test
  void currentRank_andStreakPresentWhenOnLatestChart() {
    SongFacts facts = facts(List.of(entry(LATEST, 7)));
    assertEquals(7, facts.currentRank());
    assertEquals(3, facts.currentStreak());
    assertTrue(facts.chartedInCountry());
  }

  @Test
  void notChartedInCountry_stillReportsOtherCountries() {
    Map<Country, ChartHistory> histories = new EnumMap<>(Country.class);
    histories.put(
        Country.US,
        new ChartHistory(List.of(new ChartEntry(LATEST, US, 4, 0L, 4, LATEST, 5, 5, "NO_CHANGE"))));
    SongFacts facts =
        calculator.calculate(SONG, Country.CANADA, histories, latestDates(), null, List.of());
    assertFalse(facts.chartedInCountry());
    assertNull(facts.bestRank());
    assertEquals(Trend.NOT_ENOUGH_DATA, facts.trend());
    assertEquals(4, facts.latestRankByCountry().get(Country.US));
    assertNull(facts.latestRankByCountry().get(Country.CANADA));
    assertEquals(List.of(Country.values()), List.copyOf(facts.latestRankByCountry().keySet()));
  }

  @Test
  void streamsSummed_overRecordedDays() {
    List<ChartEntry> entries =
        List.of(
            entry(START, 5, 100L, "NO_CHANGE"),
            entry(START.plusDays(1), 5, 25L, "NO_CHANGE"),
            entry(START.plusDays(2), 5, 50L, "NO_CHANGE"));
    assertEquals(175L, facts(entries).totalStreams());
  }

  @Test
  void streamsNull_whenNotCharted() {
    assertNull(facts(List.of()).totalStreams());
  }

  @Test
  void daysSinceRelease_measuredToLatestChartDate() {
    Song released = new Song("spotify:track:1", "Title", "A", LocalDate.parse("2026-11-01"));
    assertEquals(7L, facts(released, run(5, 6)).daysSinceRelease());
  }

  @Test
  void daysSinceRelease_nullWithoutReleaseDate() {
    assertNull(facts(run(5, 6)).daysSinceRelease());
  }

  @Test
  void reEntry_trueWhenAnyEntryIsReEntry() {
    List<ChartEntry> entries =
        List.of(entry(START, 5, 0L, "NEW_ENTRY"), entry(START.plusDays(5), 5, 0L, "RE_ENTRY"));
    assertTrue(facts(entries).reEntry());
    assertFalse(facts(run(5, 6)).reEntry());
  }

  @Test
  void windowAndRankSummary() {
    SongFacts facts = facts(run(8, 3, 6));
    assertEquals(START, facts.windowStart());
    assertEquals(LATEST, facts.windowEnd());
    assertEquals(3, facts.bestRank());
    assertEquals(8, facts.worstRank());
    assertEquals(3, facts.daysCharted());
    assertEquals(10, facts.totalDaysOnChart());
  }

  @Test
  void windowStart_fallsBackToLatestWhenNothingCharted() {
    assertEquals(LATEST, facts(List.of()).windowStart());
  }
}
