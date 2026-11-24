package interface_adapter.view_artist_profile;

import interface_adapter.ViewModel;

/** View model for the View Artist Profile screen. */
public class ViewArtistProfileViewModel extends ViewModel<ViewArtistProfileState> {

  /** The name of this view. */
  public static final String VIEW_NAME = "view artist profile";

  /** Creates the view model with an empty state. */
  public ViewArtistProfileViewModel() {
    super(VIEW_NAME);
    setState(new ViewArtistProfileState());
  }
}
