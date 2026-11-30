package use_case.view_artist_profile;

import entity.Artist;
import entity.ArtistPerformance;
import entity.Country;
import java.util.List;
import java.util.Optional;

/** What the View Artist Profile use case needs from the data layer. */
public interface ViewArtistProfileDataAccessInterface {

  /**
   * Finds artists whose name contains the given text, ignoring case.
   *
   * @param name the text to look for
   * @return the matching artists (possibly empty)
   */
  List<Artist> findArtistsByName(String name);

  /**
   * Finds one artist by their unique URI.
   *
   * @param uri the artist's URI
   * @return the artist, or empty if there is none
   */
  Optional<Artist> findArtistByUri(String uri);

  /**
   * Gets every daily chart row for an artist on one chart.
   *
   * @param artistUri the artist's URI
   * @param country the chart to look at
   * @return the rows (possibly empty)
   */
  List<ArtistPerformance> getPerformances(String artistUri, Country country);

  /**
   * Returns the largest days-on-chart value in the data, which is the number of days since the
   * chart began.
   *
   * @return the largest value, or 0 if there is no data
   */
  int longestDaysOnChart();
}
