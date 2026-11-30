package use_case.compare_songs;

import entity.ChartHistory;
import entity.Song;
import java.util.List;
import java.util.Optional;

/** The song lookup and chart history required to compare two songs. */
public interface CompareSongsDataAccessInterface {
  /** Finds songs matching a title, ignoring case, surrounding whitespace, and apostrophe style. */
  List<Song> findSongsByTitle(String title);

  /** Looks up the history for a song in one market, if it has any chart entries. */
  Optional<ChartHistory> findChartHistory(String songUri, String country);

  /**
   * Finds exact titles and titles containing every whole keyword, with exact titles first. If no
   * title has every keyword as a whole word, finds titles with a word starting with each keyword
   * instead, so a half-typed word such as "espres" still finds "Espresso".
   *
   * @param query a full title or keywords
   * @return the matching songs
   */
  List<Song> searchSongsByTitle(String query);
}
