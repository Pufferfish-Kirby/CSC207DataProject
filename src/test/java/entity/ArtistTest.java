package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ArtistTest {

  @Test
  void accessors_returnWhatWasStored() {
    Artist artist = new Artist("spotify:artist:1", "Drake", 93_827_617L, 1);
    assertEquals("spotify:artist:1", artist.uri());
    assertEquals("Drake", artist.name());
    assertEquals(93_827_617L, artist.monthlyListeners());
    assertEquals(1, artist.monthlyListenersRank());
  }

  @Test
  void listenerNumbers_mayBeUnknown() {
    Artist artist = new Artist("spotify:artist:2", "Drake", null, null);
    assertNull(artist.monthlyListeners());
    assertNull(artist.monthlyListenersRank());
  }

  @Test
  void artistsWithTheSameValues_areEqual() {
    assertEquals(new Artist("u", "n", 1L, 2), new Artist("u", "n", 1L, 2));
  }
}
