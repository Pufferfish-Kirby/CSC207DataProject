package data_access;

import entity.ChartEntry;
import entity.ChartHistory;
import entity.Country;
import entity.Song;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import use_case.compare_songs.CompareSongsDataAccessInterface;
import use_case.explain_song.ExplainSongDataAccessInterface;
import use_case.favourites.FavouritesChartDataAccessInterface;
import use_case.song_history.SongHistoryDataAccessInterface;

/**
 * Loads Spotify song metadata, daily chart histories and cover art from the bundled CSV files.
 *
 * <p>Songs that appear under several Spotify URIs are merged under the main {@code track_uri} from
 * {@code songs.csv}.
 */
public final class CsvChartDataAccessObject
    implements CompareSongsDataAccessInterface,
        ExplainSongDataAccessInterface,
        FavouritesChartDataAccessInterface,
        SongHistoryDataAccessInterface {
  private static final CSVFormat HEADER_FORMAT =
      CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
  private static final String LIST_SEPARATOR = "\\|";
  private static final String NAME_JOINER = ", ";
  private static final String SONG_TYPE = "song";
  private static final String ARTIST_URIS = "artist_uris";
  private static final Pattern TITLE_WORD =
      Pattern.compile("[\\p{L}\\p{M}\\p{N}]+(?:'[\\p{L}\\p{M}\\p{N}]+)*");

  private final Map<String, List<Song>> songsByTitle = new HashMap<>();
  private final Map<String, Song> songsByUri = new HashMap<>();
  private final Map<String, List<String>> aliasesBySong = new HashMap<>();
  private final Map<String, Song> chartedSongs = new LinkedHashMap<>();
  private final Map<String, Set<String>> artistUrisBySong = new HashMap<>();
  private final Map<String, LocalDate> latestDateByCountry = new HashMap<>();
  private final Map<String, String> artwork = new HashMap<>();
  private final Map<ChartKey, ChartHistory> histories;

  /**
   * Loads the daily song charts and uses song metadata and artwork when they are available.
   *
   * @param dataDirectory directory containing the project's Spotify CSV files
   * @throws IOException if the charts or available metadata cannot be read
   */
  public CsvChartDataAccessObject(Path dataDirectory) throws IOException {
    final Path songsFile = dataDirectory.resolve("songs.csv");
    final Path artworkFile = dataDirectory.resolve("artwork.csv");
    try {
      if (!Files.notExists(songsFile)) {
        loadSongs(songsFile);
      }
      histories = loadHistories(dataDirectory.resolve("charts_songs_daily.csv"));
      if (!Files.notExists(artworkFile)) {
        loadArtwork(artworkFile);
      }
    } catch (IllegalArgumentException | DateTimeParseException | UncheckedIOException error) {
      throw new IOException("Invalid Spotify song or chart CSV data.", error);
    }
  }

  @Override
  public List<Song> findSongsByTitle(String title) {
    return songsByTitle.getOrDefault(normalizeTitle(title), List.of()).stream()
        .sorted(Comparator.comparing(Song::artistNames).thenComparing(Song::uri))
        .toList();
  }

  @Override
  public List<Song> searchSongsByTitle(String query) {
    final String normalized = normalizeTitle(query);
    if (normalized.isEmpty()) {
      return List.of();
    }
    final List<String> keywords = titleWords(normalized);
    final List<Song> exactMatches = findSongsByTitle(query);
    if (keywords.isEmpty()) {
      return exactMatches;
    }
    final Set<Song> exact = new HashSet<>(exactMatches);
    Set<Song> matches = titlesMatching(keywords, CsvChartDataAccessObject::containsKeywords);
    if (matches.isEmpty() && exact.isEmpty()) {
      // Only when whole words find nothing, so a half-typed last word still finds the song.
      matches = titlesMatching(keywords, CsvChartDataAccessObject::startsWithKeywords);
    }
    matches.addAll(exact);
    return matches.stream()
        .sorted(
            Comparator.comparing((Song song) -> !exact.contains(song))
                .thenComparing(song -> !chartedSongs.containsKey(song.uri()))
                .thenComparing(Song::title, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Song::artistNames)
                .thenComparing(Song::uri))
        .toList();
  }

  private Set<Song> titlesMatching(
      List<String> keywords, BiPredicate<String, List<String>> titleMatches) {
    final Set<Song> matches = new HashSet<>();
    songsByTitle.forEach(
        (title, songs) -> {
          if (titleMatches.test(title, keywords)) {
            matches.addAll(songs);
          }
        });
    return matches;
  }

  private static boolean containsKeywords(String title, List<String> keywords) {
    return keywords.stream().allMatch(title::contains) && titleWords(title).containsAll(keywords);
  }

  /** True when every keyword is the start of a word in the title, never the middle of one. */
  private static boolean startsWithKeywords(String title, List<String> keywords) {
    if (!keywords.stream().allMatch(title::contains)) {
      return false;
    }
    final List<String> words = titleWords(title);
    return keywords.stream()
        .allMatch(keyword -> words.stream().anyMatch(w -> w.startsWith(keyword)));
  }

  private static List<String> titleWords(String title) {
    return TITLE_WORD.matcher(title).results().map(MatchResult::group).toList();
  }

  @Override
  public Optional<ChartHistory> findChartHistory(String songUri, String country) {
    return Optional.ofNullable(histories.get(new ChartKey(songUri, country)));
  }

  @Override
  public Optional<ChartHistory> findChartHistory(String songUri, Country country) {
    return findChartHistory(normalizeUri(songUri), country.code());
  }

  @Override
  public List<Song> findSongs(String title, String artist) {
    String wantedTitle = normalize(title);
    String wantedArtist = normalize(artist);
    List<Song> exact = new ArrayList<>();
    List<Song> partial = new ArrayList<>();
    for (Song song : chartedSongs.values()) {
      String songTitle = normalize(song.title());
      if (songTitle.equals(wantedTitle)) {
        exact.add(song);
      } else if (songTitle.contains(wantedTitle)) {
        partial.add(song);
      }
    }
    List<Song> matches = exact.isEmpty() ? partial : exact;
    List<Song> result = new ArrayList<>();
    for (Song song : matches) {
      if (wantedArtist.isEmpty()
          || normalize(String.join(NAME_JOINER, song.artists())).contains(wantedArtist)) {
        result.add(song);
      }
    }
    result.sort(
        Comparator.comparing((Song song) -> normalize(song.title()))
            .thenComparing(song -> normalize(firstArtist(song))));
    return result;
  }

  @Override
  public List<Song> getOtherChartingSongsByArtists(String songUri, Country country) {
    String main = normalizeUri(songUri);
    if (!chartedSongs.containsKey(main)) {
      return List.of();
    }
    Set<String> artistUris = artistUrisBySong.getOrDefault(main, Set.of());
    Map<Song, Integer> bestRanks = new HashMap<>();
    for (Song song : chartedSongs.values()) {
      Set<String> otherArtists = artistUrisBySong.getOrDefault(song.uri(), Set.of());
      if (song.uri().equals(main) || Collections.disjoint(artistUris, otherArtists)) {
        continue;
      }
      findChartHistory(song.uri(), country.code())
          .ifPresent(history -> bestRanks.put(song, history.bestRecordedRank()));
    }
    List<Song> result = new ArrayList<>(bestRanks.keySet());
    result.sort(
        Comparator.comparing((Song song) -> bestRanks.get(song)).thenComparing(Song::title));
    return result;
  }

  /**
   * {@inheritDoc}
   *
   * @return the latest date, or {@code null} if the country has no chart rows
   */
  @Override
  public LocalDate getLatestChartDate(Country country) {
    return latestDateByCountry.get(country.code());
  }

  @Override
  public Optional<String> getCoverArtUrl(String songUri) {
    String main = normalizeUri(songUri);
    String url = artwork.get(main);
    if (url == null) {
      for (String alias : aliasesBySong.getOrDefault(main, List.of())) {
        url = artwork.get(alias);
        if (url != null) {
          break;
        }
      }
    }
    return Optional.ofNullable(url);
  }

  private void loadSongs(Path file) throws IOException {
    try (Reader reader = Files.newBufferedReader(file);
        CSVParser rows = HEADER_FORMAT.parse(reader)) {
      for (CSVRecord row : rows) {
        final Song song = readSong(row, row.get("track_uri"));
        indexTitle(song.title(), song);
        songsByUri.put(song.uri(), song);
        for (String alias : row.get("all_uris").split(LIST_SEPARATOR)) {
          songsByUri.put(alias, song);
          if (!alias.isBlank() && !alias.equals(song.uri())) {
            aliasesBySong.computeIfAbsent(song.uri(), unused -> new ArrayList<>()).add(alias);
          }
        }
      }
    }
  }

  private Map<ChartKey, ChartHistory> loadHistories(Path file) throws IOException {
    final Map<ChartKey, List<ChartEntry>> bySongAndCountry = new HashMap<>();
    try (Reader reader = Files.newBufferedReader(file);
        CSVParser rows = HEADER_FORMAT.parse(reader)) {
      for (CSVRecord row : rows) {
        final Song song = songsByUri.computeIfAbsent(row.get("uri"), uri -> readSong(row, uri));
        indexTitle(row.get("track_name"), song);
        chartedSongs.putIfAbsent(song.uri(), song);
        artistUrisBySong.computeIfAbsent(song.uri(), unused -> readArtistUris(row));

        final ChartEntry entry = readChartEntry(row);
        latestDateByCountry.merge(entry.country(), entry.date(), CsvChartDataAccessObject::later);
        final ChartKey key = new ChartKey(song.uri(), entry.country());
        bySongAndCountry.computeIfAbsent(key, unused -> new ArrayList<>()).add(entry);
      }
    }
    final Map<ChartKey, ChartHistory> result = new HashMap<>();
    bySongAndCountry.forEach((key, entries) -> result.put(key, new ChartHistory(entries)));
    return result;
  }

  private void loadArtwork(Path file) throws IOException {
    final Set<String> wanted = new HashSet<>(chartedSongs.keySet());
    for (String main : chartedSongs.keySet()) {
      wanted.addAll(aliasesBySong.getOrDefault(main, List.of()));
    }
    try (Reader reader = Files.newBufferedReader(file);
        CSVParser rows = HEADER_FORMAT.parse(reader)) {
      for (CSVRecord row : rows) {
        final String uri = row.get("uri");
        if (SONG_TYPE.equals(row.get("type")) && wanted.contains(uri)) {
          artwork.put(uri, row.get("image_url"));
        }
      }
    }
  }

  private void indexTitle(String title, Song song) {
    final List<Song> matches =
        songsByTitle.computeIfAbsent(normalizeTitle(title), unused -> new ArrayList<>(1));
    if (!matches.contains(song)) {
      matches.add(song);
    }
  }

  private String normalizeUri(String uri) {
    final Song song = songsByUri.get(uri);
    return song == null ? uri : song.uri();
  }

  private static Song readSong(CSVRecord row, String uri) {
    final String releaseDate = row.get("release_date");
    return new Song(
        uri,
        row.get("track_name"),
        row.get("artist_names"),
        releaseDate.isEmpty() ? null : LocalDate.parse(releaseDate));
  }

  private static Set<String> readArtistUris(CSVRecord row) {
    if (!row.isMapped(ARTIST_URIS)) {
      return Set.of();
    }
    final Set<String> uris = new HashSet<>();
    for (String uri : row.get(ARTIST_URIS).split(LIST_SEPARATOR)) {
      if (!uri.isBlank()) {
        uris.add(uri);
      }
    }
    return uris;
  }

  private static ChartEntry readChartEntry(CSVRecord row) {
    return new ChartEntry(
        LocalDate.parse(row.get("date")),
        row.get("country"),
        Integer.parseInt(row.get("rank")),
        Long.parseLong(row.get("streams")),
        Integer.parseInt(row.get("peak_rank")),
        LocalDate.parse(row.get("peak_date")),
        Integer.parseInt(row.get("days_on_chart")),
        Integer.parseInt(row.get("consecutive_days")),
        row.get("entry_status"));
  }

  private static LocalDate later(LocalDate first, LocalDate second) {
    return first.isAfter(second) ? first : second;
  }

  private static String firstArtist(Song song) {
    return song.artists().isEmpty() ? "" : song.artists().get(0);
  }

  private static String normalizeTitle(String title) {
    return title.strip().toLowerCase(Locale.ROOT).replace('‘', '\'').replace('’', '\'');
  }

  private static String normalize(String text) {
    return text.trim().toLowerCase(Locale.ROOT).replace('’', '\'').replace('‘', '\'');
  }

  private record ChartKey(String songUri, String country) {}
}
