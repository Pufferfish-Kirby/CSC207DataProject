package use_case.song_history;

import entity.ChartEntry;
import entity.Song;
import java.time.LocalDate;
import java.util.List;

/**
 * One song's chart run in one market.
 *
 * @param song the song
 * @param country the chart market code
 * @param dailyEntries the recorded daily ranks, oldest first
 * @param currentRank the rank on the most recent recorded day
 * @param currentRankDate the most recent recorded day
 * @param bestRank the all-time best rank
 * @param bestRankDate the date of the all-time best rank
 * @param daysCharted the all-time number of days on the chart
 * @param trend whether the song is rising, fading or steady
 */
public record SongHistoryOutputData(
    Song song,
    String country,
    List<ChartEntry> dailyEntries,
    int currentRank,
    LocalDate currentRankDate,
    int bestRank,
    LocalDate bestRankDate,
    int daysCharted,
    Trend trend) {

  /** The direction of a song's recent chart run. */
  public enum Trend {
    RISING,
    FADING,
    STEADY,
    NOT_ENOUGH_DATA
  }
}
