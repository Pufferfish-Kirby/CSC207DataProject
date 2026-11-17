package dataaccess;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import usecase.explainsong.GenreDataAccessInterface;

/**
 * Looks up a song's genre with the free iTunes Search API. Results (including misses) are cached in
 * memory. Failures are never cached, so a later retry can succeed.
 */
public class ItunesGenreDataAccessObject implements GenreDataAccessInterface {

  private static final String BASE_URL = "https://itunes.apple.com/search";
  private static final String COUNTRY = "CA";
  private static final int RESULT_LIMIT = 5;
  private static final long TIMEOUT_SECONDS = 5;
  private static final int HTTP_OK = 200;
  private static final int RIGHT_QUOTE_CODE = 0x2019;
  private static final int LEFT_QUOTE_CODE = 0x2018;
  private static final char RIGHT_QUOTE = (char) RIGHT_QUOTE_CODE;
  private static final char LEFT_QUOTE = (char) LEFT_QUOTE_CODE;
  private static final char APOSTROPHE = 0x27;

  private final HttpClient client =
      HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(TIMEOUT_SECONDS)).build();
  private final Map<String, Optional<String>> cache = new HashMap<>();

  @Override
  public Optional<String> findGenre(String title, String artistName) {
    final String key = title + "|" + artistName;
    if (cache.containsKey(key)) {
      return cache.get(key);
    }
    try {
      final String term = URLEncoder.encode(title + " " + artistName, StandardCharsets.UTF_8);
      final URI uri =
          URI.create(
              BASE_URL
                  + "?term="
                  + term
                  + "&entity=song&limit="
                  + RESULT_LIMIT
                  + "&country="
                  + COUNTRY);
      final HttpRequest request =
          HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(TIMEOUT_SECONDS)).GET().build();
      final HttpResponse<String> response =
          client.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() != HTTP_OK) {
        return Optional.empty();
      }
      final Optional<String> genre = parseGenre(response.body(), artistName);
      cache.put(key, genre);
      return genre;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      return Optional.empty();
    } catch (Exception e) {
      return Optional.empty();
    }
  }

  /**
   * Picks the genre of the first result whose artist matches the given artist.
   *
   * @param json the iTunes Search response body
   * @param artistName the artist to match
   * @return the genre, or empty if nothing matches or the JSON is unusable
   */
  static Optional<String> parseGenre(String json, String artistName) {
    final String wanted = normalize(artistName);
    if (wanted.isEmpty()) {
      return Optional.empty();
    }
    try {
      final JSONArray results = new JSONObject(json).optJSONArray("results");
      if (results == null) {
        return Optional.empty();
      }
      for (int i = 0; i < results.length(); i++) {
        final JSONObject result = results.getJSONObject(i);
        final String found = normalize(result.optString("artistName", ""));
        if (!found.isEmpty() && (found.contains(wanted) || wanted.contains(found))) {
          final String genre = result.optString("primaryGenreName", "");
          return genre.isBlank() ? Optional.empty() : Optional.of(genre);
        }
      }
      return Optional.empty();
    } catch (JSONException e) {
      return Optional.empty();
    }
  }

  private static String normalize(String name) {
    if (name == null) {
      return "";
    }
    return name.trim()
        .toLowerCase(Locale.ROOT)
        .replace(RIGHT_QUOTE, APOSTROPHE)
        .replace(LEFT_QUOTE, APOSTROPHE);
  }
}
