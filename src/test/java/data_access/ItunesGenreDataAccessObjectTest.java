package data_access;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class ItunesGenreDataAccessObjectTest {

  private static final String JSON_ELLA =
      "{\"resultCount\":1,\"results\":[{\"trackName\":\"Choosin' Texas\","
          + "\"artistName\":\"Ella Langley\",\"primaryGenreName\":\"Country\"}]}";

  private static final String JSON_TWO_RESULTS_SECOND_MATCHES =
      "{\"resultCount\":2,\"results\":["
          + "{\"trackName\":\"Cover\",\"artistName\":\"Some Cover Band\","
          + "\"primaryGenreName\":\"Rock\"},"
          + "{\"trackName\":\"3 Nights\",\"artistName\":\"Dominic Fike\","
          + "\"primaryGenreName\":\"Pop\"}]}";

  private static final String JSON_NO_GENRE =
      "{\"resultCount\":1,\"results\":[{\"artistName\":\"Dominic Fike\"}]}";

  @Test
  void parseGenre_matchingArtist() {
    assertEquals(
        Optional.of("Country"), ItunesGenreDataAccessObject.parseGenre(JSON_ELLA, "Ella Langley"));
  }

  @Test
  void parseGenre_skipsOtherArtists() {
    assertEquals(
        Optional.of("Pop"),
        ItunesGenreDataAccessObject.parseGenre(JSON_TWO_RESULTS_SECOND_MATCHES, "Dominic Fike"));
  }

  @Test
  void parseGenre_noResults() {
    assertEquals(
        Optional.empty(),
        ItunesGenreDataAccessObject.parseGenre("{\"resultCount\":0,\"results\":[]}", "X"));
  }

  @Test
  void parseGenre_malformedJson_empty() {
    assertEquals(Optional.empty(), ItunesGenreDataAccessObject.parseGenre("not json", "X"));
  }

  @Test
  void parseGenre_blankArtist_empty() {
    assertEquals(Optional.empty(), ItunesGenreDataAccessObject.parseGenre(JSON_ELLA, "  "));
  }

  @Test
  void parseGenre_missingGenre_empty() {
    assertEquals(
        Optional.empty(), ItunesGenreDataAccessObject.parseGenre(JSON_NO_GENRE, "Dominic Fike"));
  }

  @Test
  void parseGenre_curlyApostropheAndCase_matches() {
    String json =
        "{\"results\":[{\"artistName\":\"Guns N\u2019 Roses\",\"primaryGenreName\":\"Rock\"}]}";
    assertEquals(
        Optional.of("Rock"), ItunesGenreDataAccessObject.parseGenre(json, "guns n' roses"));
  }
}
