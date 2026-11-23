package use_case.song_history;

/** The action exposed by the song history use case. */
public interface SongHistoryInputBoundary {
  /** Validates the input and prepares the song's chart history or a message for the fan. */
  void execute(SongHistoryInputData input);
}
