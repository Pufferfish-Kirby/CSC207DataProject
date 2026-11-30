package interface_adapter.favourites;

import interface_adapter.ViewModel;

/** View model for the Favourites screen. */
public class FavouritesViewModel extends ViewModel<FavouritesState> {

  /** The name of this view. */
  public static final String VIEW_NAME = "favourites";

  /** Creates the view model with the initial state. */
  public FavouritesViewModel() {
    super(VIEW_NAME);
    setState(FavouritesState.initial());
  }
}
