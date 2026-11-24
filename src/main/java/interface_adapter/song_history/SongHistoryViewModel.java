package interface_adapter.song_history;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Optional;

/** Holds the song history state and notifies the view when it changes. */
public final class SongHistoryViewModel {
  private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
  private SongHistoryState state =
      new SongHistoryState(
          "Enter a song title to see its chart history.", List.of(), Optional.empty());

  /** Gets the state currently available to render. */
  public SongHistoryState getState() {
    return state;
  }

  /** Sets the state and notifies the view. */
  public void setState(SongHistoryState newState) {
    state = newState;
    changes.firePropertyChange("state", null, newState);
  }

  /** Registers a listener for state changes. */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    changes.addPropertyChangeListener("state", listener);
  }
}
