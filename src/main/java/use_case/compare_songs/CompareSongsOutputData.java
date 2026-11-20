package use_case.compare_songs;

import entity.Song;
import java.time.LocalDate;
import java.util.List;

/** Metrics for two songs and the result of comparing them. */
public record CompareSongsOutputData(
    SongStats first,
    SongStats second,
    Winner bestRankWinner,
    Winner daysChartedWinner,
    Winner averageRankWinner,
    Winner overallWinner) {

  /** The numbers and descriptive information to display for one song. */
  public record SongStats(
      Song song, int bestRank, LocalDate bestRankDate, int daysCharted, double averageRank) {}

  /** The matched songs to present for each title query. */
  public record SongChoices(List<Song> first, List<Song> second) {}

  /** Identifies which song performed better on a metric or overall. */
  public enum Winner {
    FIRST,
    SECOND,
    TIE
  }
}
