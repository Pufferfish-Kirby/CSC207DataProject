package interface_adapter.compare_songs;

import java.util.List;
import java.util.Optional;

/** Text, title choices, and any comparison result that the view should display. */
public record CompareSongsState(
    String message,
    List<SongOption> firstChoices,
    List<SongOption> secondChoices,
    Optional<Comparison> comparison) {

  /** An option in a list of songs whose titles matched the same search. */
  public record SongOption(String uri, String label) {
    @Override
    public String toString() {
      return label;
    }
  }

  /** The selected songs and displayed market to restore in the form. */
  public record RestoredPair(SongOption first, SongOption second, String market) {}

  /** The headings, rank values, and formatted rows for a successful comparison. */
  public record Comparison(DisplaySong first, DisplaySong second, List<Metric> metrics) {}

  /** A song label and its two rank values for the chart. */
  public record DisplaySong(
      String uri, String title, String label, int bestRank, double averageRank) {}

  /** One row in the comparison table. */
  public record Metric(String label, String firstValue, String secondValue) {}
}
