package use_case.favourites;

import entity.ChartHistory;
import entity.Song;
import java.util.List;
import java.util.Optional;

/** The song search and chart history the favourites use case needs. */
public interface FavouritesChartDataAccessInterface {
  /**
   * Finds exact titles and titles containing every whole keyword, with exact titles first. If no
   * title has every keyword as a whole word, finds titles with a word starting with each keyword
   * instead, so a half-typed word such as "espres" still finds "Espresso".
   *
   * @param query a full title or keywords
   * @return the matching songs
   */
  List<Song> searchSongsByTitle(String query);

  /**
   * Looks up the history for a song in one market, if it has any chart entries.
   *
   * @param songUri the song's canonical uri
   * @param country the market's country code, such as {@code "ca"}
   * @return the chart history, or empty if the song never charted in that market
   */
  Optional<ChartHistory> findChartHistory(String songUri, String country);
}
