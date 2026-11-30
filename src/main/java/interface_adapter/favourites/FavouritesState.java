package interface_adapter.favourites;

import entity.Country;
import java.util.List;

/**
 * What the Favourites screen shows. Labels and uris are parallel lists: the uri at an index belongs
 * to the label at the same index.
 *
 * @param message a status message for the fan
 * @param favouriteLabels one line per favourite, newest first
 * @param favouriteUris the uri of each favourite
 * @param choiceLabels one line per search choice
 * @param choiceUris the uri of each search choice
 * @param market the selected market's country code
 * @param editable whether the fan may add or remove favourites
 */
public record FavouritesState(
    String message,
    List<String> favouriteLabels,
    List<String> favouriteUris,
    List<String> choiceLabels,
    List<String> choiceUris,
    String market,
    boolean editable) {

  /**
   * The state before anything is loaded: Canada, editable, nothing listed.
   *
   * @return the initial state
   */
  public static FavouritesState initial() {
    return new FavouritesState(
        "", List.of(), List.of(), List.of(), List.of(), Country.CANADA.code(), true);
  }
}
