package usecase.explainsong;

import entity.ChartEntry;
import entity.ChartHistory;
import entity.Country;
import entity.Song;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Computes {@link SongFacts} from chart histories. Pure logic with no outside dependencies. */
public class SongFactsCalculator {
  private static final int TREND_WINDOW_DAYS = 7;
  private static final int MIN_TREND_DAYS = 2;
  private static final double STEADY_THRESHOLD = 3.0;
  private static final String RE_ENTRY = "RE_ENTRY";

  /**
   * Computes the facts about a song in one country.
   *
   * @param song the song
   * @param country the country the facts are about
   * @param histories the song's history in every country
   * @param latestDates the latest chart date in every country
   * @param genre the genre, or null if unknown
   * @param otherSongsByArtist titles of the artist's other charting songs
   * @return the facts
   */
  public SongFacts calculate(
      Song song,
      Country country,
      Map<Country, ChartHistory> histories,
      Map<Country, LocalDate> latestDates,
      String genre,
      List<String> otherSongsByArtist) {
    ChartHistory history = histories.get(country);
    LocalDate last = latestDates.get(country);
    boolean charted = !history.isEmpty();
    boolean onLatest = charted && history.latest().date().equals(last);
    List<ChartEntry> entries = history.getEntries();

    return new SongFacts(
        song,
        country,
        genre,
        windowStart(histories, last),
        last,
        charted,
        onLatest ? history.latest().rank() : null,
        charted ? history.bestRank() : null,
        charted ? history.worstRank() : null,
        history.daysCharted(),
        trend(entries),
        trendWindowDays(entries),
        biggestMove(entries, true),
        biggestMove(entries, false),
        charted ? history.latest().peakRank() : null,
        charted ? history.latest().peakDate() : null,
        charted ? history.latest().daysOnChart() : null,
        onLatest ? history.latest().consecutiveDays() : 0,
        entries.stream().anyMatch(e -> RE_ENTRY.equals(e.entryStatus())),
        song.releaseDate() == null ? null : ChronoUnit.DAYS.between(song.releaseDate(), last),
        totalStreams(entries),
        latestRanks(histories, latestDates),
        bestRanks(histories),
        List.copyOf(otherSongsByArtist));
  }

  private static LocalDate windowStart(Map<Country, ChartHistory> histories, LocalDate last) {
    return histories.values().stream()
        .filter(h -> !h.isEmpty())
        .map(h -> h.getEntries().get(0).date())
        .min(Comparator.naturalOrder())
        .orElse(last);
  }

  /** Days in each half of the trend comparison, or 0 when there are too few charted days. */
  private static int trendWindowDays(List<ChartEntry> entries) {
    int k = Math.min(TREND_WINDOW_DAYS, entries.size() / 2);
    return k < MIN_TREND_DAYS ? 0 : k;
  }

  private static Trend trend(List<ChartEntry> entries) {
    int n = entries.size();
    int k = trendWindowDays(entries);
    if (k == 0) {
      return Trend.NOT_ENOUGH_DATA;
    }
    double previous = meanRank(entries.subList(n - 2 * k, n - k));
    double recent = meanRank(entries.subList(n - k, n));
    double diff = previous - recent;
    if (diff > STEADY_THRESHOLD) {
      return Trend.RISING;
    }
    if (diff < -STEADY_THRESHOLD) {
      return Trend.FADING;
    }
    return Trend.STEADY;
  }

  private static double meanRank(List<ChartEntry> entries) {
    return entries.stream().mapToInt(ChartEntry::rank).average().orElse(0.0);
  }

  /** Finds the largest one-day climb (jump) or fall (drop); ties keep the earliest. */
  private static RankMove biggestMove(List<ChartEntry> entries, boolean climb) {
    RankMove best = null;
    int bestSize = 0;
    for (int i = 1; i < entries.size(); i++) {
      ChartEntry prev = entries.get(i - 1);
      ChartEntry cur = entries.get(i);
      if (!cur.date().equals(prev.date().plusDays(1))) {
        continue;
      }
      int size = climb ? prev.rank() - cur.rank() : cur.rank() - prev.rank();
      if (size > bestSize) {
        bestSize = size;
        best = new RankMove(cur.date(), prev.rank(), cur.rank());
      }
    }
    return best;
  }

  private static Long totalStreams(List<ChartEntry> entries) {
    List<Long> known = entries.stream().map(ChartEntry::streams).filter(Objects::nonNull).toList();
    if (known.isEmpty()) {
      return null;
    }
    return known.stream().mapToLong(Long::longValue).sum();
  }

  private static Map<Country, Integer> latestRanks(
      Map<Country, ChartHistory> histories, Map<Country, LocalDate> latestDates) {
    Map<Country, Integer> ranks = new EnumMap<>(Country.class);
    for (Country c : Country.values()) {
      ChartHistory h = histories.get(c);
      boolean onLatest = h != null && !h.isEmpty() && h.latest().date().equals(latestDates.get(c));
      ranks.put(c, onLatest ? h.latest().rank() : null);
    }
    return Collections.unmodifiableMap(ranks);
  }

  private static Map<Country, Integer> bestRanks(Map<Country, ChartHistory> histories) {
    Map<Country, Integer> ranks = new EnumMap<>(Country.class);
    for (Country c : Country.values()) {
      ChartHistory h = histories.get(c);
      ranks.put(c, h == null || h.isEmpty() ? null : h.bestRank());
    }
    return Collections.unmodifiableMap(ranks);
  }
}
