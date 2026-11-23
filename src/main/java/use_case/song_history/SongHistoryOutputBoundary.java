package use_case.song_history;

import entity.Song;
import java.util.List;

/** Receives the states that can result from looking up a song's chart history. */
public interface SongHistoryOutputBoundary {
  /** Presents the song's chart run. */
  void prepareSuccessView(SongHistoryOutputData output);

  /** Asks the fan which song they meant when several share the title. */
  void prepareSelectionView(List<Song> matches);

  /** Presents why the history cannot be shown. */
  void prepareFailView(String error);
}
