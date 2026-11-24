package use_case.compare_songs;

/** The action exposed by the song comparison use case. */
public interface CompareSongsInputBoundary {
  /** Finds candidate recordings for one title field before the other field is filled. */
  void findSongs(String query, boolean firstField);

  /** Validates the input and prepares the comparison or a message for the fan. */
  void execute(CompareSongsInputData input);
}
