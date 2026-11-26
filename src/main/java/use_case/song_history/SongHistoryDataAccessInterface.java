package use_case.song_history;

import entity.ChartHistory;
import entity.Song;
import java.util.List;
import java.util.Optional;

/** The song lookup and chart history needed to show one song's chart run. */
public interface SongHistoryDataAccessInterface {
  /** Finds canonical songs that match a title, ignoring case and surrounding whitespace. */
  List<Song> findSongsByTitle(String title);

  /** Looks up the history for a song in one market, if it has any chart entries. */
  Optional<ChartHistory> findChartHistory(String songUri, String country);
}
