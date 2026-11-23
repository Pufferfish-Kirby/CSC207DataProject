package use_case.compare_songs;

import entity.ChartHistory;
import entity.Song;
import java.util.List;
import java.util.Optional;

/** The song lookup and chart history required to compare two songs. */
public interface CompareSongsDataAccessInterface {
  /** Finds canonical songs that match a title, ignoring case and surrounding whitespace. */
  List<Song> findSongsByTitle(String title);

  /** Looks up the history for a song in one market, if it has any chart entries. */
  Optional<ChartHistory> findChartHistory(String songUri, String country);
}
