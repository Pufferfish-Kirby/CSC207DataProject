package data_access;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import java.util.Properties;
import use_case.compare_songs.ComparisonBookmarkDataAccessInterface;

/** A UTF-8 properties file containing the fan's saved comparison. */
public final class FileComparisonBookmarkStore implements ComparisonBookmarkDataAccessInterface {
  private final Path file;

  /** Uses the specified file, creating its parent folder on the first save. */
  public FileComparisonBookmarkStore(Path file) {
    this.file = file.toAbsolutePath();
  }

  @Override
  public void save(SavedPair pair) throws IOException {
    Properties values = new Properties();
    values.setProperty("first.title", pair.firstTitle());
    values.setProperty("first.uri", pair.firstUri());
    values.setProperty("second.title", pair.secondTitle());
    values.setProperty("second.uri", pair.secondUri());
    values.setProperty("market", pair.market());
    Files.createDirectories(file.getParent());
    Path temp = Files.createTempFile(file.getParent(), "comparison-", ".tmp");
    try {
      try (Writer writer = Files.newBufferedWriter(temp)) {
        values.store(writer, "Spotify Charts Explorer");
      }
      Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    } finally {
      Files.deleteIfExists(temp);
    }
  }

  @Override
  public Optional<SavedPair> load() throws IOException {
    Properties values = new Properties();
    try (Reader reader = Files.newBufferedReader(file)) {
      values.load(reader);
    } catch (NoSuchFileException missing) {
      return Optional.empty();
    } catch (IllegalArgumentException malformed) {
      throw new IOException("Invalid comparison file.", malformed);
    }
    return Optional.of(
        new SavedPair(
            required(values, "first.title"),
            required(values, "first.uri"),
            required(values, "second.title"),
            required(values, "second.uri"),
            required(values, "market")));
  }

  private static String required(Properties values, String key) throws IOException {
    String value = values.getProperty(key);
    if (value == null || value.isBlank()) {
      throw new IOException("Saved comparison is missing " + key);
    }
    return value;
  }
}
