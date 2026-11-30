package data_access;

import io.github.cdimascio.dotenv.Dotenv;
import io.github.cdimascio.dotenv.DotenvEntry;
import io.github.cdimascio.dotenv.DotenvException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Finds app settings such as the Anthropic API key. A real environment variable wins; otherwise the
 * value comes from the git-ignored {@code .env} file in the project folder, which every teammate
 * already has. The file is only read when the environment has no value. A missing file, a malformed
 * line, or a file that cannot be read at all (for example one saved as UTF-16) is skipped, not an
 * error, so the app still opens.
 */
public final class EnvFileSettings {
  private final Path directory;
  private final UnaryOperator<String> environment;
  private Map<String, String> fileValues;

  /**
   * Finds settings in a folder's {@code .env} file, checking the real environment first.
   *
   * @param directory the folder that may hold a {@code .env} file
   */
  public EnvFileSettings(Path directory) {
    this(directory, System::getenv);
  }

  /**
   * Finds settings in a folder's {@code .env} file, checking the given environment first. Tests
   * pass a fake environment here because Java cannot set real environment variables.
   *
   * @param directory the folder that may hold a {@code .env} file
   * @param environment looks up a real environment variable, returning null if it is not set
   */
  public EnvFileSettings(Path directory, UnaryOperator<String> environment) {
    this.directory = directory;
    this.environment = environment;
  }

  /**
   * Gets a setting, preferring a real environment variable over the {@code .env} file.
   *
   * @param name the setting's name, for example {@code ANTHROPIC_API_KEY}
   * @return the value without surrounding spaces, or null if neither place has a non-blank value
   */
  public String get(String name) {
    final String fromEnvironment = clean(environment.apply(name));
    return fromEnvironment != null ? fromEnvironment : clean(fileValues().get(name));
  }

  /** Reads the {@code .env} file once; an unreadable file counts as an empty one. */
  private Map<String, String> fileValues() {
    if (fileValues == null) {
      fileValues = new HashMap<>();
      try {
        final Dotenv dotenv =
            Dotenv.configure()
                .directory(directory.toString())
                .ignoreIfMissing()
                .ignoreIfMalformed()
                .load();
        for (DotenvEntry entry : dotenv.entries(Dotenv.Filter.DECLARED_IN_ENV_FILE)) {
          fileValues.put(entry.getKey(), entry.getValue());
        }
      } catch (DotenvException unreadable) {
        fileValues.clear();
      }
    }
    return fileValues;
  }

  private static String clean(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }
    return value.strip();
  }
}
