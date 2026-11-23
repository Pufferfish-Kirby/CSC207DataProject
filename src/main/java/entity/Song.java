package entity;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/** A Spotify track with a canonical identifier shared by its release variants. */
public record Song(String uri, String title, String artistNames, LocalDate releaseDate) {
  private static final String ARTIST_SEPARATOR = "\\|";

  /**
   * Splits the pipe-delimited {@link #artistNames()} into one name per credited artist.
   *
   * @return the artist names in credit order, empty if none are known
   */
  public List<String> artists() {
    return Arrays.stream(artistNames.split(ARTIST_SEPARATOR))
        .filter(name -> !name.isBlank())
        .toList();
  }
}
