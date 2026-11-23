package interface_adapter.explain_song;

import entity.Country;
import use_case.explain_song.ExplainSongInputBoundary;
import use_case.explain_song.ExplainSongInputData;

/** Turns raw screen input into input data and calls the explain-song use case. */
public class ExplainSongController {

  private final ExplainSongInputBoundary interactor;

  /**
   * Creates a controller.
   *
   * @param interactor the use case to call
   */
  public ExplainSongController(ExplainSongInputBoundary interactor) {
    this.interactor = interactor;
  }

  /**
   * Runs the use case.
   *
   * @param title the song title as typed
   * @param artist the artist as typed (may be empty)
   * @param countryName the country display name, such as "Canada" or "UK"
   * @param question the optional question for the AI (may be empty)
   */
  public void execute(String title, String artist, String countryName, String question) {
    Country country = Country.fromDisplayName(countryName);
    interactor.execute(new ExplainSongInputData(title, artist, country, question));
  }
}
