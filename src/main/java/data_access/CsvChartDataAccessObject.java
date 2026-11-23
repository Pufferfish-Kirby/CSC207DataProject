package data_access;

import entity.ChartEntry;
import entity.ChartHistory;
import entity.Song;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import use_case.compare_songs.CompareSongsDataAccessInterface;
import use_case.song_history.SongHistoryDataAccessInterface;

/** Loads Spotify song metadata and daily chart histories from the bundled CSV files. */
public final class CsvChartDataAccessObject
    implements CompareSongsDataAccessInterface, SongHistoryDataAccessInterface {
  private static final CSVFormat HEADER_FORMAT =
      CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();

  private final Map<String, List<Song>> songsByTitle = new HashMap<>();
  private final Map<ChartKey, ChartHistory> histories;

  /**
   * Loads the daily song charts and uses song metadata when it is available.
   *
   * @param dataDirectory directory containing the project's Spotify CSV files
   * @throws IOException if the charts or available metadata cannot be read
   */
  public CsvChartDataAccessObject(Path dataDirectory) throws IOException {
    final Map<String, Song> songsByUri = new HashMap<>();
    final Path songsFile = dataDirectory.resolve("songs.csv");
    try {
      if (!Files.notExists(songsFile)) {
        loadSongs(songsFile, songsByUri);
      }
      histories = loadHistories(dataDirectory.resolve("charts_songs_daily.csv"), songsByUri);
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
  public Optional<ChartHistory> findChartHistory(String songUri, String country) {
    return Optional.ofNullable(histories.get(new ChartKey(songUri, country)));
  }

  private void loadSongs(Path file, Map<String, Song> songsByUri) throws IOException {
    try (Reader reader = Files.newBufferedReader(file);
        CSVParser rows = HEADER_FORMAT.parse(reader)) {
      for (CSVRecord row : rows) {
        final Song song = readSong(row, row.get("track_uri"));
        indexTitle(song.title(), song);
        songsByUri.put(song.uri(), song);
        for (String alias : row.get("all_uris").split("\\|")) {
          songsByUri.put(alias, song);
        }
      }
    }
  }

  private Map<ChartKey, ChartHistory> loadHistories(Path file, Map<String, Song> songsByUri)
      throws IOException {
    final Map<ChartKey, List<ChartEntry>> bySongAndCountry = new HashMap<>();
    try (Reader reader = Files.newBufferedReader(file);
        CSVParser rows = HEADER_FORMAT.parse(reader)) {
      for (CSVRecord row : rows) {
        final Song song = songsByUri.computeIfAbsent(row.get("uri"), uri -> readSong(row, uri));
        indexTitle(row.get("track_name"), song);

        final ChartEntry entry = readChartEntry(row);
        final ChartKey key = new ChartKey(song.uri(), entry.country());
        bySongAndCountry.computeIfAbsent(key, unused -> new ArrayList<>()).add(entry);
      }
    }
    final Map<ChartKey, ChartHistory> result = new HashMap<>();
    bySongAndCountry.forEach((key, entries) -> result.put(key, new ChartHistory(entries)));
    return result;
  }

  private void indexTitle(String title, Song song) {
    final List<Song> matches =
        songsByTitle.computeIfAbsent(normalizeTitle(title), unused -> new ArrayList<>(1));
    if (!matches.contains(song)) {
      matches.add(song);
    }
  }

  private static Song readSong(CSVRecord row, String uri) {
    final String releaseDate = row.get("release_date");
    return new Song(
        uri,
        row.get("track_name"),
        row.get("artist_names"),
        releaseDate.isEmpty() ? null : LocalDate.parse(releaseDate));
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

  private static String normalizeTitle(String title) {
    return title.strip().toLowerCase(Locale.ROOT);
  }

  private record ChartKey(String songUri, String country) {}
}
