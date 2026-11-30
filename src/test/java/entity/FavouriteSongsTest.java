package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class FavouriteSongsTest {
  private static final Song GOLDEN =
      new Song("spotify:track:a", "Golden", "HUNTR/X|EJAE", LocalDate.of(2025, 6, 20));
  private static final Song APT =
      new Song("spotify:track:b", "APT.", "ROSÉ|Bruno Mars", LocalDate.of(2024, 10, 18));
  private static final Song OTHER = new Song("spotify:track:c", "Other", "Someone", null);

  @Test
  void add_putsNewestFirst() {
    FavouriteSongs favourites = new FavouriteSongs();
    favourites.add(GOLDEN);
    favourites.add(APT);

    assertEquals(List.of(APT, GOLDEN), favourites.songs());
  }

  @Test
  void add_duplicateUri_returnsFalseAndKeepsOne() {
    FavouriteSongs favourites = new FavouriteSongs();

    assertTrue(favourites.add(GOLDEN));
    assertFalse(favourites.add(GOLDEN));
    assertEquals(1, favourites.songs().size());
  }

  @Test
  void remove_existing_returnsTrue_missing_returnsFalse() {
    FavouriteSongs favourites = new FavouriteSongs(List.of(GOLDEN));

    assertTrue(favourites.remove(GOLDEN.uri()));
    assertFalse(favourites.remove(GOLDEN.uri()));
    assertEquals(List.of(), favourites.songs());
  }

  @Test
  void contains_reportsByUri() {
    FavouriteSongs favourites = new FavouriteSongs(List.of(GOLDEN));

    assertTrue(favourites.contains("spotify:track:a"));
    assertFalse(favourites.contains("spotify:track:b"));
  }

  @Test
  void constructor_dropsLaterDuplicates() {
    Song goldenAgain = new Song(GOLDEN.uri(), "Golden (copy)", "HUNTR/X", null);

    FavouriteSongs favourites = new FavouriteSongs(List.of(GOLDEN, APT, goldenAgain));

    assertEquals(List.of(GOLDEN, APT), favourites.songs());
  }

  @Test
  void songs_isUnmodifiable() {
    FavouriteSongs favourites = new FavouriteSongs(List.of(GOLDEN));

    assertThrows(UnsupportedOperationException.class, () -> favourites.songs().add(OTHER));
  }
}
