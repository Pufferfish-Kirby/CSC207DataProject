package interface_adapter.song_history;

import use_case.song_history.SongHistoryInputBoundary;
import use_case.song_history.SongHistoryInputData;

/** Starts a song history lookup from the title, market and optional selection in the form. */
public final class SongHistoryController {
  private final SongHistoryInputBoundary interactor;

  /** Connects the controller to the song history input boundary. */
  public SongHistoryController(SongHistoryInputBoundary interactor) {
    this.interactor = interactor;
  }

  /** Looks up the chart history for the title in the selected market. */
  public void execute(String title, String country, String selectedUri) {
    interactor.execute(new SongHistoryInputData(title, country, selectedUri));
  }
}
