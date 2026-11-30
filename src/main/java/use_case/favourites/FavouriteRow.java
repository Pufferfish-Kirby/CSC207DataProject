package use_case.favourites;

import entity.ChartEntry;
import entity.Song;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * One favourite with its chart numbers in the selected market.
 *
 * @param song the favourite song
 * @param latest the latest recorded chart entry, or empty if the song never charted in the market
 * @param bestRank the all-time best rank, or empty if the song never charted in the market
 */
public record FavouriteRow(Song song, Optional<ChartEntry> latest, OptionalInt bestRank) {}
