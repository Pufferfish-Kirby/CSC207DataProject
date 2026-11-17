package entity;

import java.time.LocalDate;
import java.util.List;

/**
 * A song identified by its Spotify URI.
 *
 * @param uri the Spotify track URI
 * @param title the track title
 * @param artistNames the artist names, in credit order
 * @param artistUris the Spotify artist URIs, in credit order
 * @param releaseDate the release date, or null if unknown
 */
public record Song(
    String uri,
    String title,
    List<String> artistNames,
    List<String> artistUris,
    LocalDate releaseDate) {

  /** Copies the lists so the record cannot be changed from outside. */
  public Song {
    artistNames = List.copyOf(artistNames);
    artistUris = List.copyOf(artistUris);
  }
}
