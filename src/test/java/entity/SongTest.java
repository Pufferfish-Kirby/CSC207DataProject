package entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class SongTest {

  @Test
  void artists_splitOnPipe() {
    Song song = new Song("uri", "See You Again", "Tyler, The Creator|Kali Uchis", null);
    assertEquals(List.of("Tyler, The Creator", "Kali Uchis"), song.artists());
  }

  @Test
  void artists_emptyFieldIsEmptyList() {
    assertEquals(List.of(), new Song("uri", "Title", "", null).artists());
  }
}
