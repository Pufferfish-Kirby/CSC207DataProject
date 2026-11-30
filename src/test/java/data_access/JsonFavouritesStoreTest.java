package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.FavouriteSongs;
import entity.Song;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonFavouritesStoreTest {
  private static final Song TYLER =
      new Song(
          "spotify:track:t",
          "See You Again (feat. Kali Uchis)",
          "Tyler, The Creator|Kali Uchis",
          LocalDate.of(2017, 7, 21));
  private static final Song QUOTED =
      new Song("spotify:track:q", "\"Quoted\" Song", "Beyoncé", LocalDate.of(2024, 3, 29));

  @TempDir Path dir;

  @Test
  void load_missingFile_returnsEmpty() throws IOException {
    JsonFavouritesStore store = new JsonFavouritesStore(dir.resolve("favourites.json"));

    assertEquals(List.of(), store.load().songs());
  }

  @Test
  void roundTrip_keepsOrderAndFields() throws IOException {
    JsonFavouritesStore store = new JsonFavouritesStore(dir.resolve("favourites.json"));

    store.save(new FavouriteSongs(List.of(QUOTED, TYLER)));

    assertEquals(List.of(QUOTED, TYLER), store.load().songs());
  }

  @Test
  void roundTrip_keepsNullReleaseDate() throws IOException {
    JsonFavouritesStore store = new JsonFavouritesStore(dir.resolve("favourites.json"));
    Song undated = new Song("spotify:track:u", "Undated", "Someone", null);

    store.save(new FavouriteSongs(List.of(undated)));

    assertEquals(List.of(undated), store.load().songs());
  }

  @Test
  void save_createsMissingFolder() throws IOException {
    Path file = dir.resolve("new/sub/favourites.json");
    JsonFavouritesStore store = new JsonFavouritesStore(file);

    store.save(new FavouriteSongs(List.of(TYLER)));

    assertTrue(Files.isRegularFile(file));
  }

  @Test
  void load_badJson_throwsIOException() throws IOException {
    Path file = write("{not json");

    assertThrows(IOException.class, () -> new JsonFavouritesStore(file).load());
  }

  @Test
  void load_missingField_throwsIOException() throws IOException {
    Path file =
        write(
            "{\"version\": 1, \"favourites\": [{\"title\": \"No uri\", \"artists\": \"A\","
                + " \"releaseDate\": null}]}");

    assertThrows(IOException.class, () -> new JsonFavouritesStore(file).load());
  }

  @Test
  void load_unsupportedVersion_throwsIOException() throws IOException {
    Path file = write("{\"version\": 2, \"favourites\": []}");

    assertThrows(IOException.class, () -> new JsonFavouritesStore(file).load());
  }

  @Test
  void load_handEditedFile_dropsDuplicatesIgnoresExtras() throws IOException {
    String entry =
        "{\"uri\": \"spotify:track:t\", \"title\": \"Song\", \"artists\": \"A\","
            + " \"releaseDate\": \"2020-01-02\", \"extra\": 1}";
    Path file = write("{\"version\": 1, \"favourites\": [" + entry + ", " + entry + "]}");

    List<Song> songs = new JsonFavouritesStore(file).load().songs();

    assertEquals(
        List.of(new Song("spotify:track:t", "Song", "A", LocalDate.of(2020, 1, 2))), songs);
  }

  @Test
  void save_failure_throwsAndLeavesNoTempFile() throws IOException {
    Path target = dir.resolve("favourites.json");
    Files.createDirectories(target);
    Files.writeString(target.resolve("blocker.txt"), "keeps the folder non-empty");
    JsonFavouritesStore store = new JsonFavouritesStore(target);

    assertThrows(IOException.class, () -> store.save(new FavouriteSongs(List.of(TYLER))));
    try (Stream<Path> files = Files.list(dir)) {
      assertEquals(List.of(target), files.toList());
    }
  }

  @Test
  void location_isFilePath() {
    Path file = dir.resolve("favourites.json");

    assertEquals(file.toAbsolutePath().toString(), new JsonFavouritesStore(file).location());
  }

  private Path write(String json) throws IOException {
    Path file = dir.resolve("favourites.json");
    Files.writeString(file, json, StandardCharsets.UTF_8);
    return file;
  }
}
