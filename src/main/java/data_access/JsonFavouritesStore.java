package data_access;

import entity.FavouriteSongs;
import entity.Song;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import use_case.favourites.FavouritesDataAccessInterface;

/**
 * Saves the fan's favourite songs as a UTF-8 JSON file, following the course notes' "Saving and
 * loading your data" pattern. Each save writes a temporary file first and then renames it over the
 * old one, so a failed save never leaves a half-written file behind.
 */
public final class JsonFavouritesStore implements FavouritesDataAccessInterface {
  private static final int FORMAT_VERSION = 1;
  private static final int INDENT = 2;
  private static final String VERSION_KEY = "version";
  private static final String FAVOURITES_KEY = "favourites";
  private static final String URI_KEY = "uri";
  private static final String TITLE_KEY = "title";
  private static final String ARTISTS_KEY = "artists";
  private static final String RELEASE_DATE_KEY = "releaseDate";
  private static final String INVALID_FILE = "Invalid favourites file.";

  private final Path file;

  /**
   * Uses the given file, creating its parent folders on the first save.
   *
   * @param file where the favourites are kept
   */
  public JsonFavouritesStore(Path file) {
    this.file = file.toAbsolutePath();
  }

  @Override
  public FavouriteSongs load() throws IOException {
    final String json;
    try {
      json = Files.readString(file, StandardCharsets.UTF_8);
    } catch (NoSuchFileException missing) {
      return new FavouriteSongs();
    }
    try {
      return parse(new JSONObject(json));
    } catch (JSONException | DateTimeParseException malformed) {
      throw new IOException(INVALID_FILE, malformed);
    }
  }

  @Override
  public void save(FavouriteSongs favourites) throws IOException {
    final JSONArray entries = new JSONArray();
    for (Song song : favourites.songs()) {
      final JSONObject entry = new JSONObject();
      entry.put(URI_KEY, song.uri());
      entry.put(TITLE_KEY, song.title());
      entry.put(ARTISTS_KEY, song.artistNames());
      entry.put(
          RELEASE_DATE_KEY,
          song.releaseDate() == null ? JSONObject.NULL : song.releaseDate().toString());
      entries.put(entry);
    }
    final JSONObject root = new JSONObject();
    root.put(VERSION_KEY, FORMAT_VERSION);
    root.put(FAVOURITES_KEY, entries);

    Files.createDirectories(file.getParent());
    final Path temp = Files.createTempFile(file.getParent(), "favourites-", ".tmp");
    try {
      Files.writeString(temp, root.toString(INDENT), StandardCharsets.UTF_8);
      Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    } finally {
      Files.deleteIfExists(temp);
    }
  }

  @Override
  public String location() {
    return file.toString();
  }

  private static FavouriteSongs parse(JSONObject root) throws IOException {
    if (root.getInt(VERSION_KEY) != FORMAT_VERSION) {
      throw new IOException("Unsupported favourites file version.");
    }
    final JSONArray entries = root.getJSONArray(FAVOURITES_KEY);
    final List<Song> songs = new ArrayList<>();
    for (int i = 0; i < entries.length(); i++) {
      final JSONObject entry = entries.getJSONObject(i);
      final LocalDate releaseDate =
          entry.isNull(RELEASE_DATE_KEY)
              ? null
              : LocalDate.parse(entry.getString(RELEASE_DATE_KEY));
      songs.add(
          new Song(
              required(entry, URI_KEY),
              required(entry, TITLE_KEY),
              entry.getString(ARTISTS_KEY),
              releaseDate));
    }
    return new FavouriteSongs(songs);
  }

  private static String required(JSONObject entry, String key) throws IOException {
    final String value = entry.getString(key);
    if (value.isBlank()) {
      throw new IOException(INVALID_FILE + " Missing " + key + ".");
    }
    return value;
  }
}
