package usecase.explainsong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import entity.ChartEntry;
import entity.ChartHistory;
import entity.Country;
import entity.Song;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ExplainSongInteractorTest {
  private static final LocalDate LATEST = LocalDate.of(2026, 11, 8);
  private static final Song SONG =
      new Song("uri:song", "Song", List.of("A"), List.of("uri:a"), LocalDate.of(2026, 1, 1));

  private static final String EM_DASH = " \u2014 "; // em dash

  private FakeDataAccess dataAccess;
  private FakeGenre genre;
  private FakeGenerator generator;
  private RecordingPresenter presenter;
  private ExplainSongInteractor interactor;

  @BeforeEach
  void setUp() {
    dataAccess = new FakeDataAccess(List.of(SONG));
    genre = new FakeGenre();
    generator = new FakeGenerator();
    presenter = new RecordingPresenter();
    interactor = new ExplainSongInteractor(dataAccess, genre, generator, presenter);
  }

  private void run(String title, String artist, String question) {
    interactor.execute(new ExplainSongInputData(title, artist, Country.CANADA, question));
  }

  @Test
  void blankTitle_fails() {
    run("  ", "", "");
    assertEquals("Please enter a song title.", presenter.error);
  }

  @Test
  void longQuestion_fails() {
    run("Song", "", "x".repeat(301));
    assertEquals("Please keep your question under 300 characters.", presenter.error);
  }

  @Test
  void notFound_fails() {
    dataAccess = new FakeDataAccess(List.of());
    interactor = new ExplainSongInteractor(dataAccess, genre, generator, presenter);
    run(" Nope ", "", "");
    assertEquals("Song not found: Nope", presenter.error);
  }

  @Test
  void severalMatches_listsThem() {
    Song a = new Song("uri:1", "Babydoll", List.of("A"), List.of("uri:a"), null);
    Song b = new Song("uri:2", "Babydoll", List.of("B"), List.of("uri:b"), null);
    dataAccess = new FakeDataAccess(List.of(a, b));
    interactor = new ExplainSongInteractor(dataAccess, genre, generator, presenter);
    run("Babydoll", "", "");
    assertEquals(
        "Which one did you mean? Add the artist to narrow it down.\n"
            + "Babydoll"
            + EM_DASH
            + "A\nBabydoll"
            + EM_DASH
            + "B",
        presenter.error);
  }

  @Test
  void success_passesFactsAndExplanation() {
    run("Song", "", "");
    assertEquals("AI text", presenter.output.explanation());
    assertNull(presenter.output.explanationError());
    assertEquals("Pop", presenter.output.facts().genre());
  }

  @Test
  void questionIsTrimmedAndPassedThrough() {
    run("Song", "", "  why?  ");
    assertEquals("why?", generator.lastQuestion);
  }

  @Test
  void whitespaceQuestion_becomesEmpty() {
    run("Song", "", "   ");
    assertEquals("", generator.lastQuestion);
  }

  @Test
  void aiFailure_stillDeliversFacts() {
    generator.failWith("no internet");
    run("Song", "", "");
    assertNotNull(presenter.output.facts());
    assertEquals("no internet", presenter.output.explanationError());
    assertNull(presenter.output.explanation());
  }

  @Test
  void genreAndAiBothFail_factsStillDelivered() {
    genre.empty();
    generator.failWith("offline");
    run("Song", "", "");
    assertNull(presenter.output.facts().genre());
    assertEquals("offline", presenter.output.explanationError());
  }

  private static final class FakeDataAccess implements ExplainSongDataAccessInterface {
    private final List<Song> songs;

    FakeDataAccess(List<Song> songs) {
      this.songs = songs;
    }

    @Override
    public List<Song> findSongs(String title, String artist) {
      return songs;
    }

    @Override
    public ChartHistory getChartHistory(String songUri, Country country) {
      List<ChartEntry> entries =
          country == Country.CANADA
              ? List.of(new ChartEntry(LATEST, country, 3, 1000L, 3, LATEST, 10, 5, "NO_CHANGE"))
              : List.of();
      return new ChartHistory(SONG, country, entries);
    }

    @Override
    public List<Song> getOtherChartingSongsByArtists(String songUri, Country country) {
      return List.of();
    }

    @Override
    public LocalDate getLatestChartDate(Country country) {
      return LATEST;
    }

    @Override
    public Optional<String> getCoverArtUrl(String songUri) {
      return Optional.of("http://cover");
    }
  }

  private static final class FakeGenre implements GenreDataAccessInterface {
    private Optional<String> result = Optional.of("Pop");

    void empty() {
      result = Optional.empty();
    }

    @Override
    public Optional<String> findGenre(String title, String artistName) {
      return result;
    }
  }

  private static final class FakeGenerator implements SongInsightGenerator {
    private String lastQuestion;
    private String failure;

    void failWith(String reason) {
      failure = reason;
    }

    @Override
    public String explain(SongFacts facts, String question) throws InsightUnavailableException {
      lastQuestion = question;
      if (failure != null) {
        throw new InsightUnavailableException(failure);
      }
      return "AI text";
    }
  }

  private static final class RecordingPresenter implements ExplainSongOutputBoundary {
    private String error;
    private ExplainSongOutputData output;

    @Override
    public void prepareSuccessView(ExplainSongOutputData outputData) {
      output = outputData;
    }

    @Override
    public void prepareFailView(String errorMessage) {
      error = errorMessage;
    }
  }
}
