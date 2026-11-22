package interface_adapter.view_artist_profile;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

/** View model: holds the state and tells the view when it changes. */
public class ViewArtistProfileViewModel {
    public static final String STATE_PROPERTY = "state";

    private final PropertyChangeSupport support = new PropertyChangeSupport(this);
    private ViewArtistProfileState state = new ViewArtistProfileState();

    public ViewArtistProfileState getState() {
        return state;
    }

    public void setState(ViewArtistProfileState state) {
        this.state = state;
    }

    /** Notifies listeners that the state changed. */
    public void firePropertyChange() {
        support.firePropertyChange(STATE_PROPERTY, null, state);
    }

    /**
     * Registers a listener.
     *
     * @param listener the listener to notify
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }
}
