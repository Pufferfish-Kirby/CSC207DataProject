package interface_adapter.compare_songs;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Optional;

/** Holds the comparison state and notifies the view when it changes. */
public final class CompareSongsViewModel {
  private final PropertyChangeSupport changes = new PropertyChangeSupport(this);
  private CompareSongsState state =
      new CompareSongsState(
          "Enter titles or keywords. Use Find to choose a recording, or click Compare.",
          List.of(),
          List.of(),
          Optional.empty());

  /** Gets the state currently available to render. */
  public CompareSongsState getState() {
    return state;
  }

  /** Sets the state and notifies the view. */
  public void setState(CompareSongsState newState) {
    state = newState;
    changes.firePropertyChange("state", null, newState);
  }

  /** Registers a listener for comparison state changes. */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    changes.addPropertyChangeListener("state", listener);
  }
}
