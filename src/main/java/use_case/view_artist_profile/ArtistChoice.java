package use_case.view_artist_profile;

import entity.Artist;
import java.util.List;

/**
 * One artist the fan can pick when several share a name.
 *
 * @param artist the artist
 * @param chartedOn display names of the charts the artist appears on, Global first (may be empty)
 */
public record ArtistChoice(Artist artist, List<String> chartedOn) {}
