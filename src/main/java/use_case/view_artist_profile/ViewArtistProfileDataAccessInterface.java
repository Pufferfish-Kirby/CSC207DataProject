package use_case.view_artist_profile;

import entity.Artist;
import entity.Chart;
import entity.ChartEntry;
import java.util.List;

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
     * Gets every daily chart row for an artist on one chart.
     *
     * @param artistUri the artist's URI
     * @param chart the chart to look at
     * @return the rows (possibly empty)
     */
    List<ChartEntry> getChartEntries(String artistUri, Chart chart);
}
