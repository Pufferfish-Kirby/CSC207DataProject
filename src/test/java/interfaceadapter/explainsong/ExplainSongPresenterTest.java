package interfaceadapter.explainsong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.Country;
import entity.Song;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import usecase.explainsong.ExplainSongOutputData;
import usecase.explainsong.RankMove;
import usecase.explainsong.SongFacts;
import usecase.explainsong.Trend;

class ExplainSongPresenterTest {

  private static final LocalDate START = LocalDate.of(2026, 9, 10);
  private static final LocalDate END = LocalDate.of(2026, 11, 8);
  private static final String WORLD =
      "Around the world: Canada #1 · US #4 · UK not charting · Global #12";

  private ExplainSongViewModel viewModel;
  private ExplainSongPresenter presenter;

  @BeforeEach
  void setUp() {
    viewModel = new ExplainSongViewModel();
    presenter = new ExplainSongPresenter(viewModel);
  }

  private static Song song() {
    return new Song(
        "spotify:track:1",
        "Choosin' Texas",
        List.of("Ella Langley"),
        List.of("spotify:artist:1"),
        LocalDate.of(2026, 8, 1));
  }

  private static Map<Country, Integer> world() {
    Map<Country, Integer> ranks = new EnumMap<>(Country.class);
    ranks.put(Country.CANADA, 1);
    ranks.put(Country.US, 4);
    ranks.put(Country.UK, null);
    ranks.put(Country.GLOBAL, 12);
    return ranks;
  }

  private static Map<Country, Integer> bestWorld() {
    Map<Country, Integer> ranks = new EnumMap<>(Country.class);
    ranks.put(Country.CANADA, 1);
    ranks.put(Country.US, 2);
    ranks.put(Country.UK, null);
    ranks.put(Country.GLOBAL, 3);
    return ranks;
  }

  private static SongFacts chartedFacts(Integer currentRank, int streak, boolean reEntry) {
    return new SongFacts(
        song(),
        Country.CANADA,
        "Country",
        START,
        END,
        true,
        currentRank,
        1,
        3,
        50,
        Trend.RISING,
        7,
        new RankMove(LocalDate.of(2026, 10, 2), 9, 3),
        new RankMove(LocalDate.of(2026, 10, 20), 2, 6),
        1,
        LocalDate.of(2026, 10, 5),
        1234,
        streak,
        reEntry,
        99L,
        1234567L,
        world(),
        bestWorld(),
        List.of("Other One", "Other Two"));
  }

  private static SongFacts unchartedFacts() {
    return new SongFacts(
        song(),
        Country.CANADA,
        null,
        START,
        END,
        false,
        null,
        null,
        null,
        0,
        Trend.NOT_ENOUGH_DATA,
        0,
        null,
        null,
        null,
        null,
        null,
        0,
        false,
        null,
        null,
        world(),
        bestWorld(),
        List.of());
  }

  private ExplainSongState success(SongFacts facts, String explanation, String error) {
    presenter.prepareSuccessView(
        new ExplainSongOutputData(facts, "http://img", explanation, error));
    return viewModel.getState();
  }

  @Test
  void success_buildsHeadingWithGenre() {
    ExplainSongState state = success(chartedFacts(1, 5, false), "ok", null);
    assertEquals("Choosin' Texas · Ella Langley · Country", state.getHeading());
    assertEquals("http://img", state.getCoverArtUrl());
    assertEquals("ok", state.getExplanation());
  }

  @Test
  void success_headingWithoutGenre() {
    assertEquals(
        "Choosin' Texas · Ella Langley", success(unchartedFacts(), "ok", null).getHeading());
  }

  @Test
  void success_factsLines() {
    List<String> facts = success(chartedFacts(1, 5, true), "ok", null).getKeyFacts();
    assertEquals("Now #1 · best #1 · worst #3 (Sep 10, 2026 – Nov 8, 2026)", facts.get(0));
    assertEquals("Trend: rising (last 7 days vs. the 7 before)", facts.get(1));
    assertEquals("Biggest jump: #9 → #3 on Oct 2, 2026", facts.get(2));
    assertEquals("Biggest drop: #2 → #6 on Oct 20, 2026", facts.get(3));
    assertEquals(
        "All-time peak #1 on Oct 5, 2026 · 1,234 days on the chart · 5 in a row", facts.get(4));
    assertEquals("Re-entered the chart in this period", facts.get(5));
    assertEquals("Released Aug 1, 2026 (99 days before Nov 8, 2026)", facts.get(6));
    assertEquals("Streams in this period: 1,234,567", facts.get(7));
    assertEquals(WORLD, facts.get(8));
    assertEquals("Also by this artist on the chart: Other One, Other Two", facts.get(9));
    assertEquals(10, facts.size());
  }

  @Test
  void success_notOnLatestChart_changesFirstLine() {
    List<String> facts = success(chartedFacts(null, 0, false), "ok", null).getKeyFacts();
    assertEquals(
        "Not on the latest chart · best #1 · worst #3 (Sep 10, 2026 – Nov 8, 2026)", facts.get(0));
  }

  @Test
  void success_zeroStreakDropsInARow() {
    List<String> facts = success(chartedFacts(null, 0, false), "ok", null).getKeyFacts();
    assertTrue(facts.contains("All-time peak #1 on Oct 5, 2026 · 1,234 days on the chart"));
    assertFalse(facts.contains("Re-entered the chart in this period"));
  }

  @Test
  void success_trendTexts() {
    assertEquals("Trend: not enough days to tell", trendLine(Trend.NOT_ENOUGH_DATA));
    assertEquals("Trend: fading (last 7 days vs. the 7 before)", trendLine(Trend.FADING));
    assertEquals("Trend: steady (last 7 days vs. the 7 before)", trendLine(Trend.STEADY));
  }

  private String trendLine(Trend trend) {
    SongFacts base = chartedFacts(1, 5, false);
    SongFacts facts =
        new SongFacts(
            base.song(),
            base.country(),
            base.genre(),
            base.windowStart(),
            base.windowEnd(),
            true,
            1,
            1,
            3,
            50,
            trend,
            7,
            null,
            null,
            null,
            null,
            null,
            5,
            false,
            null,
            null,
            world(),
            bestWorld(),
            List.of());
    List<String> lines = success(facts, "ok", null).getKeyFacts();
    assertFalse(lines.stream().anyMatch(l -> l.startsWith("Biggest")));
    assertFalse(lines.stream().anyMatch(l -> l.startsWith("All-time")));
    assertFalse(lines.stream().anyMatch(l -> l.startsWith("Released")));
    assertFalse(lines.stream().anyMatch(l -> l.startsWith("Streams")));
    assertFalse(lines.stream().anyMatch(l -> l.startsWith("Also by")));
    return lines.get(1);
  }

  @Test
  void world_songThatLeftAChartShowsBestRank() {
    Map<Country, Integer> latest = world();
    latest.put(Country.US, null);
    SongFacts base = chartedFacts(1, 5, false);
    SongFacts facts =
        new SongFacts(
            base.song(),
            base.country(),
            base.genre(),
            base.windowStart(),
            base.windowEnd(),
            true,
            1,
            1,
            3,
            50,
            Trend.RISING,
            7,
            null,
            null,
            null,
            null,
            null,
            5,
            false,
            null,
            null,
            latest,
            bestWorld(),
            List.of());
    List<String> lines = success(facts, "ok", null).getKeyFacts();
    assertTrue(
        lines.contains(
            "Around the world: Canada #1 · US best #2 (left the chart)"
                + " · UK not charting · Global #12"));
  }

  @Test
  void trendLine_usesCarriedWindowDays() {
    SongFacts base = chartedFacts(1, 5, false);
    SongFacts facts =
        new SongFacts(
            base.song(),
            base.country(),
            base.genre(),
            base.windowStart(),
            base.windowEnd(),
            true,
            1,
            1,
            3,
            50,
            Trend.RISING,
            5,
            null,
            null,
            null,
            null,
            null,
            5,
            false,
            null,
            null,
            world(),
            bestWorld(),
            List.of());
    assertEquals(
        "Trend: rising (last 5 days vs. the 5 before)",
        success(facts, "ok", null).getKeyFacts().get(1));
  }

  @Test
  void notCharted_saysSoAndShowsWorld() {
    List<String> facts = success(unchartedFacts(), "ok", null).getKeyFacts();
    assertEquals("Not on the Canada chart between Sep 10, 2026 and Nov 8, 2026", facts.get(0));
    assertEquals(2, facts.size());
    assertEquals(WORLD, facts.get(facts.size() - 1));
  }

  @Test
  void aiError_shownAsUnavailable() {
    ExplainSongState state = success(chartedFacts(1, 5, false), null, "offline");
    assertEquals("AI explanation unavailable: offline", state.getExplanation());
  }

  @Test
  void success_clearsPreviousError() {
    presenter.prepareFailView("boom");
    ExplainSongState state = success(chartedFacts(1, 5, false), "ok", null);
    assertEquals("", state.getErrorMessage());
  }

  @Test
  void fail_setsErrorAndClears() {
    success(chartedFacts(1, 5, false), "ok", null);
    presenter.prepareFailView("Song not found: X");
    ExplainSongState state = viewModel.getState();
    assertEquals("Song not found: X", state.getErrorMessage());
    assertTrue(state.getKeyFacts().isEmpty());
    assertEquals("", state.getHeading());
    assertEquals("", state.getExplanation());
    assertNull(state.getCoverArtUrl());
  }

  @Test
  void presenter_firesPropertyChange() {
    AtomicInteger count = new AtomicInteger();
    viewModel.addPropertyChangeListener(evt -> count.incrementAndGet());
    success(chartedFacts(1, 5, false), "ok", null);
    assertEquals(1, count.get());
    presenter.prepareFailView("x");
    assertEquals(2, count.get());
  }
}
