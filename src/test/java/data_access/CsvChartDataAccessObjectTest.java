package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import entity.ChartEntry;
import entity.ChartHistory;
import entity.Song;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvChartDataAccessObjectTest {
  @TempDir Path data;

  @Test
  void canonicalVersionsShareHistoryAndUseOneRankPerDay() throws IOException {
    Files.writeString(
        data.resolve("songs.csv"),
        """
        track_uri,track_name,artist_names,release_date,all_uris
        original,"Same, ""Song""\",Artist A,2025-04-01,original|alias
        other,"Same, ""Song""\",Artist B,2024-03-01,other
        no-chart,Metadata only,Artist C,,no-chart
        apostrophe,Choosin' Texas,Artist E,2025-10-17,apostrophe
        """);
    Files.writeString(
        data.resolve("charts_songs_daily.csv"),
        """
        date,country,rank,uri,artist_names,track_name,release_date,streams,peak_rank,peak_date,days_on_chart,consecutive_days,entry_status
        2026-11-07,ca,14,original,Artist A,"Same, ""Song""\",2025-04-01,900,3,2026-10-03,44,2,NO_CHANGE
        2026-11-07,ca,6,alias,Artist A,Alternate title,2025-04-01,1100,3,2026-10-04,45,3,MOVED_UP
        2026-11-08,ca,10,original,Artist A,"Same, ""Song""\",2025-04-01,950,3,2026-10-03,46,4,MOVED_DOWN
        2026-11-08,gb,5,alias,Artist A,Alternate title,2025-04-01,1100,1,2026-09-01,87,3,MOVED_UP
        2026-11-08,ca,15,chart-only,Artist D,Chart only,2024-01-01,700,5,2026-10-01,23,1,NO_CHANGE
        """);

    final CsvChartDataAccessObject access = new CsvChartDataAccessObject(data);
    final List<Song> matches = access.findSongsByTitle("  same, \"song\"  ");
    assertEquals(List.of("original", "other"), matches.stream().map(Song::uri).toList());
    assertEquals(List.of(matches.getFirst()), access.findSongsByTitle("Alternate title"));
    assertEquals(
        List.of("apostrophe"),
        access.findSongsByTitle("  Choosin’ Texas  ").stream().map(Song::uri).toList());

    final ChartHistory canada = access.findChartHistory("original", "ca").orElseThrow();
    assertEquals(List.of(6, 10), canada.dailyEntries().stream().map(ChartEntry::rank).toList());
    assertEquals(8.0, canada.averageRank());
    assertEquals(3, canada.bestRank());
    assertEquals(LocalDate.of(2026, 10, 3), canada.bestRankDate());
    assertEquals(46, canada.daysCharted());
    assertEquals(1, access.findChartHistory("original", "gb").orElseThrow().bestRank());

    assertTrue(access.findSongsByTitle("Never released").isEmpty());
    assertEquals("no-chart", access.findSongsByTitle("Metadata only").getFirst().uri());
    assertTrue(access.findChartHistory("no-chart", "ca").isEmpty());
    assertEquals("chart-only", access.findSongsByTitle("Chart only").getFirst().uri());
  }
}
