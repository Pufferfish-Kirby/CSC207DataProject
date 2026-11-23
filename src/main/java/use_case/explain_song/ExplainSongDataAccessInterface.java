package use_case.explain_song;

import entity.ChartHistory;
import entity.Country;
import entity.Song;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Chart data needed to explain a song. */
public interface ExplainSongDataAccessInterface {

  /**
   * Finds distinct songs matching a title and artist.
   *
   * @param title the song title
   * @param artist the artist name, possibly empty
   * @return the matching songs, one per main song ID
   */
  List<Song> findSongs(String title, String artist);

  /**
   * Returns a song's chart history in one country.
   *
   * @param songUri the song's Spotify URI
   * @param country the country
   * @return the history, or empty if the song never charted there
   */
  Optional<ChartHistory> findChartHistory(String songUri, Country country);

  /**
   * Finds other charting songs that share any artist with the given song.
   *
   * @param songUri the song's Spotify URI, excluded from the result
   * @param country the country whose chart to use
   * @return the songs sorted by best rank in that country, best first
   */
  List<Song> getOtherChartingSongsByArtists(String songUri, Country country);

  /**
   * Returns the latest date with chart data for a country.
   *
   * @param country the country
   * @return the latest chart date
   */
  LocalDate getLatestChartDate(Country country);

  /**
   * Returns the cover art URL for a song.
   *
   * @param songUri the song's Spotify URI
   * @return the image URL, or empty if none is known
   */
  Optional<String> getCoverArtUrl(String songUri);
}
