package interface_adapter.song_history;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Everything the song history view displays.
 *
 * @param message the status or error line
 * @param choices the songs to pick from when several share a title
 * @param result the chart history to show, if any
 */
public record SongHistoryState(
    String message, List<SongOption> choices, Optional<HistoryResult> result) {

  /** An option in the list of songs whose titles matched the same search. */
  public record SongOption(String uri, String label) {
    @Override
    public String toString() {
      return label;
    }
  }

  /** The heading, fact lines and chart points for one song. */
  public record HistoryResult(String songLabel, List<String> facts, List<RankPoint> points) {}

  /** One day's rank for the line chart. */
  public record RankPoint(LocalDate date, int rank) {}
}
