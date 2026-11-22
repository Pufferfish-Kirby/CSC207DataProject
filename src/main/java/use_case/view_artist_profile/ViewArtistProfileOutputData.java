package use_case.view_artist_profile;

import java.util.List;

/**
 * Output data for the use case.
 *
 * @param artistName the artist's name
 * @param monthlyListeners current monthly listeners, or null if unknown
 * @param monthlyListenersRank current listener ranking, or null if unknown
 * @param chartStats stats for each chart the artist appeared on, in display order (may be empty)
 */
public record ViewArtistProfileOutputData(
        String artistName,
        Long monthlyListeners,
        Integer monthlyListenersRank,
        List<ChartStats> chartStats) {}
