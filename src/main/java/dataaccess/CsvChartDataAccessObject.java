package dataaccess;

import entity.ChartEntry;
import entity.ChartHistory;
import entity.Country;
import entity.Song;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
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
import java.util.function.Consumer;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import usecase.explainsong.ExplainSongDataAccessInterface;

/**
 * Reads the Spotify chart CSV files once and answers chart questions from memory.
 *
 * <p>Songs that appear under several Spotify URIs are merged under one main ID taken from {@code
 * songs.csv}.
 */
public class CsvChartDataAccessObject implements ExplainSongDataAccessInterface {

  private static final String CHARTS_FILE = "charts_songs_daily.csv";
  private static final String SONGS_FILE = "songs.csv";
  private static final String ARTWORK_FILE = "artwork.csv";
  private static final String SONG_TYPE = "song";
  private static final String LIST_SEPARATOR = "\\|";
  private static final String NAME_JOINER = ", ";

  private final Map<String, String> aliasToMain = new HashMap<>();
  private final Map<String, List<String>> mainToAliases = new HashMap<>();
  private final Map<String, Song> songs = new LinkedHashMap<>();
  private final Map<String, Map<Country, Map<LocalDate, ChartEntry>>> entries = new HashMap<>();
  private final Map<String, String> artwork = new HashMap<>();

  /**
   * Loads the chart, song-ID and artwork files from a directory.
   *
   * @param dataDirectory the directory holding the CSV files
   * @throws IOException if a file cannot be read
   */
  public CsvChartDataAccessObject(Path dataDirectory) throws IOException {
    readAliases(dataDirectory.resolve(SONGS_FILE));
    readCharts(dataDirectory.resolve(CHARTS_FILE));
    readArtwork(dataDirectory.resolve(ARTWORK_FILE));
  }

  @Override
  public List<Song> findSongs(String title, String artist) {
    String wantedTitle = normalize(title);
    String wantedArtist = normalize(artist);
    List<Song> exact = new ArrayList<>();
    List<Song> partial = new ArrayList<>();
    for (Song song : songs.values()) {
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
          || normalize(String.join(NAME_JOINER, song.artistNames())).contains(wantedArtist)) {
        result.add(song);
      }
    }
    result.sort(
        Comparator.comparing((Song song) -> normalize(song.title()))
            .thenComparing(song -> normalize(firstArtist(song))));
    return result;
  }

  /**
   * {@inheritDoc}
   *
   * @throws IllegalArgumentException if the URI is not a charted song
   */
  @Override
  public ChartHistory getChartHistory(String songUri, Country country) {
    String main = normalizeUri(songUri);
    Song song = songs.get(main);
    if (song == null) {
      throw new IllegalArgumentException("Unknown song: " + songUri);
    }
    return new ChartHistory(song, country, new ArrayList<>(entriesFor(main, country).values()));
  }

  @Override
  public List<Song> getOtherChartingSongsByArtists(String songUri, Country country) {
    String main = normalizeUri(songUri);
    Song self = songs.get(main);
    if (self == null) {
      return List.of();
    }
    Set<String> artistUris = new HashSet<>(self.artistUris());
    Map<Song, Integer> bestRanks = new HashMap<>();
    for (Song song : songs.values()) {
      if (song.uri().equals(main) || Collections.disjoint(artistUris, song.artistUris())) {
        continue;
      }
      entriesFor(song.uri(), country).values().stream()
          .mapToInt(ChartEntry::rank)
          .min()
          .ifPresent(best -> bestRanks.put(song, best));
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
    LocalDate latest = null;
    for (Map<Country, Map<LocalDate, ChartEntry>> byCountry : entries.values()) {
      for (LocalDate date : byCountry.getOrDefault(country, Map.of()).keySet()) {
        if (latest == null || date.isAfter(latest)) {
          latest = date;
        }
      }
    }
    return latest;
  }

  @Override
  public Optional<String> getCoverArtUrl(String songUri) {
    String main = normalizeUri(songUri);
    String url = artwork.get(main);
    if (url == null) {
      for (String alias : mainToAliases.getOrDefault(main, List.of())) {
        url = artwork.get(alias);
        if (url != null) {
          break;
        }
      }
    }
    return Optional.ofNullable(url);
  }

  private Map<LocalDate, ChartEntry> entriesFor(String main, Country country) {
    return entries.getOrDefault(main, Map.of()).getOrDefault(country, Map.of());
  }

  private String normalizeUri(String uri) {
    return aliasToMain.getOrDefault(uri, uri);
  }

  private void readAliases(Path file) throws IOException {
    readCsv(
        file,
        record -> {
          String main = record.get("track_uri");
          for (String uri : record.get("all_uris").split(LIST_SEPARATOR)) {
            if (!uri.isBlank() && !uri.equals(main)) {
              aliasToMain.put(uri, main);
              mainToAliases.computeIfAbsent(main, key -> new ArrayList<>()).add(uri);
            }
          }
        });
  }

  private void readCharts(Path file) throws IOException {
    readCsv(file, this::addChartRow);
  }

  private void addChartRow(CSVRecord record) {
    String main = normalizeUri(record.get("uri"));
    Country country = Country.fromCode(record.get("country"));
    LocalDate date = LocalDate.parse(record.get("date"));
    songs.computeIfAbsent(main, key -> buildSong(key, record));
    ChartEntry entry =
        new ChartEntry(
            date,
            country,
            Integer.parseInt(record.get("rank")),
            parseLong(record.get("streams")),
            parseInt(record.get("peak_rank")),
            parseDate(record.get("peak_date")),
            parseInt(record.get("days_on_chart")),
            parseInt(record.get("consecutive_days")),
            record.get("entry_status"));
    entries
        .computeIfAbsent(main, key -> new HashMap<>())
        .computeIfAbsent(country, key -> new HashMap<>())
        .merge(date, entry, (old, added) -> added.rank() < old.rank() ? added : old);
  }

  private Song buildSong(String main, CSVRecord record) {
    return new Song(
        main,
        record.get("track_name"),
        splitList(record.get("artist_names")),
        splitList(record.get("artist_uris")),
        parseDate(record.get("release_date")));
  }

  private void readArtwork(Path file) throws IOException {
    Set<String> wanted = new HashSet<>(songs.keySet());
    mainToAliases.forEach(
        (main, aliases) -> {
          if (songs.containsKey(main)) {
            wanted.addAll(aliases);
          }
        });
    readCsv(
        file,
        record -> {
          String uri = record.get("uri");
          if (SONG_TYPE.equals(record.get("type")) && wanted.contains(uri)) {
            artwork.put(uri, record.get("image_url"));
          }
        });
  }

  private static void readCsv(Path file, Consumer<CSVRecord> handler) throws IOException {
    CSVFormat format = CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).build();
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8);
        CSVParser parser = format.parse(reader)) {
      for (CSVRecord record : parser) {
        handler.accept(record);
      }
    }
  }

  private static List<String> splitList(String value) {
    List<String> parts = new ArrayList<>();
    for (String part : value.split(LIST_SEPARATOR)) {
      if (!part.isBlank()) {
        parts.add(part);
      }
    }
    return parts;
  }

  private static Long parseLong(String value) {
    return value.isBlank() ? null : Long.valueOf(value.trim());
  }

  private static int parseInt(String value) {
    return value.isBlank() ? 0 : Integer.parseInt(value.trim());
  }

  private static LocalDate parseDate(String value) {
    return value.isBlank() ? null : LocalDate.parse(value.trim());
  }

  private static String firstArtist(Song song) {
    return song.artistNames().isEmpty() ? "" : song.artistNames().get(0);
  }

  private static String normalize(String text) {
    return text.trim().toLowerCase(Locale.ROOT).replace('’', '\'').replace('‘', '\'');
  }
}
