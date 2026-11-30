package use_case.favourites;

import entity.Song;
import java.util.List;

/**
 * Everything the Favourites screen shows after a successful action.
 *
 * @param market the market's country code
 * @param favourites the favourites, newest first, with their ranks in the market
 * @param choices the songs from the latest search that the fan can add
 * @param message a status message for the fan
 */
public record FavouritesOutputData(
    String market, List<FavouriteRow> favourites, List<Song> choices, String message) {}
