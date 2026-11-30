package entity;

import java.util.ArrayList;
import java.util.List;

/**
 * A fan's favourite songs, newest first. No two favourites share a {@link Song#uri()}, so the same
 * song can never be saved twice, whichever screen adds it.
 */
public final class FavouriteSongs {
  private final List<Song> songs = new ArrayList<>();

  /** Creates an empty list of favourites. */
  public FavouriteSongs() {}

  /**
   * Creates favourites from songs that are already in newest-first order, such as a saved file.
   * When a uri repeats, the first song with that uri is kept and later ones are dropped.
   *
   * @param newestFirst the songs, newest first
   */
  public FavouriteSongs(List<Song> newestFirst) {
    for (Song song : newestFirst) {
      if (!contains(song.uri())) {
        songs.add(song);
      }
    }
  }

  /**
   * Adds a song as the newest favourite.
   *
   * @param song the song to add
   * @return true if it was added, false if a song with the same uri is already a favourite
   */
  public boolean add(Song song) {
    if (contains(song.uri())) {
      return false;
    }
    songs.add(0, song);
    return true;
  }

  /**
   * Removes the favourite with this uri.
   *
   * @param uri the song's uri
   * @return true if a favourite was removed
   */
  public boolean remove(String uri) {
    return songs.removeIf(song -> song.uri().equals(uri));
  }

  /**
   * Checks whether a song is a favourite.
   *
   * @param uri the song's uri
   * @return true if a favourite has this uri
   */
  public boolean contains(String uri) {
    return songs.stream().anyMatch(song -> song.uri().equals(uri));
  }

  /**
   * Gets the favourites, newest first.
   *
   * @return an unmodifiable copy of the favourites
   */
  public List<Song> songs() {
    return List.copyOf(songs);
  }
}
