package data_access;

import entity.Artist;
import entity.ArtistPerformance;
import entity.Country;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import use_case.view_artist_profile.ViewArtistProfileDataAccessInterface;

/** Reads artists.csv and charts_artists_daily.csv into memory. */
public class CsvArtistDataAccessObject implements ViewArtistProfileDataAccessInterface {
  private final List<Artist> artists = new ArrayList<>();
  private final Map<String, Artist> artistsByUri = new HashMap<>();
  private final Map<String, List<ArtistPerformance>> entriesByArtistAndCountry = new HashMap<>();
  private int longestDaysOnChart;

  /**
   * Loads both files.
   *
   * @param artistsFile path to artists.csv
   * @param chartFile path to charts_artists_daily.csv
   * @throws IOException if a file cannot be read
   */
  public CsvArtistDataAccessObject(Path artistsFile, Path chartFile) throws IOException {
    loadArtists(artistsFile);
    loadCharts(chartFile);
  }

  @Override
  public List<Artist> findArtistsByName(String name) {
    String needle = name.toLowerCase(Locale.ROOT);
    List<Artist> result = new ArrayList<>();
    for (Artist artist : artists) {
      if (artist.name().toLowerCase(Locale.ROOT).contains(needle)) {
        result.add(artist);
      }
    }
    return result;
  }

  @Override
  public Optional<Artist> findArtistByUri(String uri) {
    return Optional.ofNullable(artistsByUri.get(uri));
  }

  @Override
  public List<ArtistPerformance> getPerformances(String artistUri, Country country) {
    return entriesByArtistAndCountry.getOrDefault(key(artistUri, country), List.of());
  }

  @Override
  public int longestDaysOnChart() {
    return longestDaysOnChart;
  }

  private void loadArtists(Path file) throws IOException {
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8);
        CSVParser parser = format().parse(reader)) {
      for (CSVRecord record : parser) {
        Artist artist =
            new Artist(
                record.get("artist_uri"),
                record.get("artist_name"),
                parseLong(record.get("monthly_listeners")),
                parseInt(record.get("monthly_listeners_rank")));
        artists.add(artist);
        artistsByUri.put(artist.uri(), artist);
      }
    }
  }

  private void loadCharts(Path file) throws IOException {
    try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8);
        CSVParser parser = format().parse(reader)) {
      for (CSVRecord record : parser) {
        Country country = Country.fromCode(record.get("country"));
        Integer rank = parseInt(record.get("rank"));
        if (rank == null) {
          continue;
        }
        String uri = record.get("uri");
        Integer peakRank = parseInt(record.get("peak_rank"));
        Integer daysOnChart = parseInt(record.get("days_on_chart"));
        ArtistPerformance entry =
            new ArtistPerformance(
                LocalDate.parse(record.get("date")),
                country,
                rank,
                uri,
                peakRank == null ? rank : peakRank,
                parseDate(record.get("peak_date")),
                daysOnChart == null ? 0 : daysOnChart);
        longestDaysOnChart = Math.max(longestDaysOnChart, entry.daysOnChart());
        entriesByArtistAndCountry
            .computeIfAbsent(key(uri, country), k -> new ArrayList<>())
            .add(entry);
      }
    }
  }

  private static CSVFormat format() {
    return CSVFormat.DEFAULT.builder().setHeader().setSkipHeaderRecord(true).get();
  }

  private static String key(String uri, Country country) {
    return uri + "/" + country.code();
  }

  private static Integer parseInt(String text) {
    return text == null || text.isBlank() ? null : Integer.valueOf(text.trim());
  }

  private static Long parseLong(String text) {
    return text == null || text.isBlank() ? null : Long.valueOf(text.trim());
  }

  private static LocalDate parseDate(String text) {
    return text == null || text.isBlank() ? null : LocalDate.parse(text.trim());
  }
}
