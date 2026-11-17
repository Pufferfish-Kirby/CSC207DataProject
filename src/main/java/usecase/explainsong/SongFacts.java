package usecase.explainsong;

import entity.Country;
import entity.Song;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Facts about a song's chart run in one country.
 *
 * @param song the song
 * @param country the country the facts are about
 * @param genre the genre, or null if unknown
 * @param windowStart the earliest chart date in the data
 * @param windowEnd the latest chart date for the country
 * @param chartedInCountry whether the song charted in the country at all
 * @param currentRank the rank on the latest chart date, or null if not on it
 * @param bestRank the best rank in the data window, or null if never charted
 * @param worstRank the worst rank in the data window, or null if never charted
 * @param daysCharted the number of days charted in the data window
 * @param trend the recent rank direction
 * @param biggestJump the largest one-day climb, or null if none
 * @param biggestDrop the largest one-day fall, or null if none
 * @param allTimePeakRank the best rank ever reached, or null if never charted
 * @param allTimePeakDate the date of the all-time peak, or null if never charted
 * @param totalDaysOnChart the total days ever on the chart, or null if never charted
 * @param currentStreak the unbroken run of days up to the latest chart date, or 0
 * @param reEntry whether the song re-entered the chart after leaving
 * @param daysSinceRelease the days from release to the latest chart date, or null if unknown
 * @param totalStreams the streams summed over the window, or null if unknown
 * @param latestRankByCountry the rank on each country's latest date, null where not charting
 * @param otherSongsByArtist titles of the artist's other charting songs
 */
public record SongFacts(
    Song song,
    Country country,
    String genre,
    LocalDate windowStart,
    LocalDate windowEnd,
    boolean chartedInCountry,
    Integer currentRank,
    Integer bestRank,
    Integer worstRank,
    int daysCharted,
    Trend trend,
    RankMove biggestJump,
    RankMove biggestDrop,
    Integer allTimePeakRank,
    LocalDate allTimePeakDate,
    Integer totalDaysOnChart,
    int currentStreak,
    boolean reEntry,
    Long daysSinceRelease,
    Long totalStreams,
    Map<Country, Integer> latestRankByCountry,
    List<String> otherSongsByArtist) {}
