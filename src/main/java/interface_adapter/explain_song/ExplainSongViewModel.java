package interface_adapter.explain_song;

import interface_adapter.ViewModel;

/** View model for the explain-song screen. */
public class ExplainSongViewModel extends ViewModel<ExplainSongState> {

  /** The name of this view. */
  public static final String VIEW_NAME = "explain song";

  /** Creates the view model with an empty state. */
  public ExplainSongViewModel() {
    super(VIEW_NAME);
    setState(new ExplainSongState());
  }
}
