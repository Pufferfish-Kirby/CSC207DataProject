package interface_adapter;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/**
 * Base class for view models. Holds a state object and notifies listeners (the view) when the state
 * changes.
 *
 * @param <T> the type of state this view model holds
 */
public class ViewModel<T> {

  /** Property name fired when the state changes. */
  public static final String STATE_PROPERTY = "state";

  private final String viewName;
  private final PropertyChangeSupport support = new PropertyChangeSupport(this);
  private T state;

  /**
   * Creates a view model.
   *
   * @param viewName the unique name of the view this model belongs to
   */
  public ViewModel(String viewName) {
    this.viewName = viewName;
  }

  /**
   * Returns the view name.
   *
   * @return the view name
   */
  public String getViewName() {
    return viewName;
  }

  /**
   * Returns the current state.
   *
   * @return the state
   */
  public T getState() {
    return state;
  }

  /**
   * Replaces the current state. Does not notify listeners; call {@link #firePropertyChanged()}.
   *
   * @param state the new state
   */
  public void setState(T state) {
    this.state = state;
  }

  /** Notifies listeners that the state changed. */
  public void firePropertyChanged() {
    support.firePropertyChange(STATE_PROPERTY, null, state);
  }

  /**
   * Registers a listener for state changes.
   *
   * @param listener the listener to add
   */
  public void addPropertyChangeListener(PropertyChangeListener listener) {
    support.addPropertyChangeListener(listener);
  }
}
