package usecase.explainsong;

import entity.ChartHistory;
import entity.Country;
import entity.Song;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Explains a song's chart run: finds the song, computes facts, and asks for a written summary. */
public class ExplainSongInteractor implements ExplainSongInputBoundary {
  /** The longest question a fan may ask, in characters. */
  public static final int MAX_QUESTION_LENGTH = 300;

  /** The most matching songs listed when the title is ambiguous. */
  public static final int MAX_MATCHES_SHOWN = 5;

  /** The most other songs by the same artist passed to the facts. */
  public static final int MAX_OTHER_SONGS = 5;

  private static final String EM_DASH = " \u2014 "; // em dash between title and artists

  private final ExplainSongDataAccessInterface dataAccess;
  private final GenreDataAccessInterface genres;
  private final SongInsightGenerator generator;
  private final ExplainSongOutputBoundary presenter;
  private final SongFactsCalculator calculator = new SongFactsCalculator();

  /**
   * Creates the interactor.
   *
   * @param dataAccess the chart data source
   * @param genres the genre lookup
   * @param generator the explanation writer
   * @param presenter where results are sent
   */
  public ExplainSongInteractor(
      ExplainSongDataAccessInterface dataAccess,
      GenreDataAccessInterface genres,
      SongInsightGenerator generator,
      ExplainSongOutputBoundary presenter) {
    this.dataAccess = dataAccess;
    this.genres = genres;
    this.generator = generator;
    this.presenter = presenter;
  }

  @Override
  public void execute(ExplainSongInputData inputData) {
    String title = inputData.title() == null ? "" : inputData.title().trim();
    String artist = inputData.artist() == null ? "" : inputData.artist().trim();
    String question = inputData.question() == null ? "" : inputData.question().trim();

    if (title.isEmpty()) {
      presenter.prepareFailView("Please enter a song title.");
      return;
    }
    if (question.length() > MAX_QUESTION_LENGTH) {
      presenter.prepareFailView(
          "Please keep your question under " + MAX_QUESTION_LENGTH + " characters.");
      return;
    }
    List<Song> matches = dataAccess.findSongs(title, artist);
    if (matches.isEmpty()) {
      presenter.prepareFailView("Song not found: " + title);
      return;
    }
    if (matches.size() > 1) {
      presenter.prepareFailView(whichOneMessage(matches));
      return;
    }
    explain(matches.get(0), inputData.country(), question);
  }

  private void explain(Song song, Country country, String question) {
    Map<Country, ChartHistory> histories = new EnumMap<>(Country.class);
    Map<Country, LocalDate> latestDates = new EnumMap<>(Country.class);
    for (Country c : Country.values()) {
      histories.put(c, dataAccess.getChartHistory(song.uri(), c));
      latestDates.put(c, dataAccess.getLatestChartDate(c));
    }
    String mainArtist = song.artistNames().isEmpty() ? "" : song.artistNames().get(0);
    String genre = genres.findGenre(song.title(), mainArtist).orElse(null);
    List<String> otherSongs =
        dataAccess.getOtherChartingSongsByArtists(song.uri(), country).stream()
            .limit(MAX_OTHER_SONGS)
            .map(Song::title)
            .toList();
    SongFacts facts =
        calculator.calculate(song, country, histories, latestDates, genre, otherSongs);
    String coverArtUrl = dataAccess.getCoverArtUrl(song.uri()).orElse(null);

    String explanation = null;
    String explanationError = null;
    try {
      explanation = generator.explain(facts, question);
    } catch (InsightUnavailableException e) {
      explanationError = e.getMessage();
    }
    presenter.prepareSuccessView(
        new ExplainSongOutputData(facts, coverArtUrl, explanation, explanationError));
  }

  private static String whichOneMessage(List<Song> matches) {
    StringBuilder message =
        new StringBuilder("Which one did you mean? Add the artist to narrow it down.");
    matches.stream()
        .limit(MAX_MATCHES_SHOWN)
        .forEach(
            song ->
                message
                    .append('\n')
                    .append(song.title())
                    .append(EM_DASH)
                    .append(String.join(", ", song.artistNames())));
    return message.toString();
  }
}
