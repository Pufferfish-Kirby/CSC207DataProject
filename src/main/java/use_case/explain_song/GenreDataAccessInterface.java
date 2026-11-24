package use_case.explain_song;

import java.util.Optional;

/** Looks up a song's genre. Implementations never throw; failure returns an empty result. */
public interface GenreDataAccessInterface {

  /**
   * Finds the genre of a song.
   *
   * @param title the song title
   * @param artistName the main artist's name
   * @return the genre, or empty if unknown or the lookup failed
   */
  Optional<String> findGenre(String title, String artistName);
}
