package interface_adapter.view_artist_profile;

import java.util.ArrayList;
import java.util.List;

/** What the view displays: profile text, dropdown choices, or an error message. */
public class ViewArtistProfileState {
  private String profileText = "";
  private String errorMessage = "";
  private String prompt = "";
  private List<ArtistOption> options = new ArrayList<>();

  /**
   * One artist in the dropdown shown when several artists match.
   *
   * @param uri the artist's URI (empty for the "Choose..." prompt)
   * @param label the text shown in the dropdown
   */
  public record ArtistOption(String uri, String label) {
    @Override
    public String toString() {
      return label;
    }
  }

  /**
   * Returns the profile text.
   *
   * @return the text to show, or an empty string
   */
  public String getProfileText() {
    return profileText;
  }

  /**
   * Sets the profile text.
   *
   * @param profileText the text to show
   */
  public void setProfileText(String profileText) {
    this.profileText = profileText;
  }

  /**
   * Returns the error message.
   *
   * @return the message, or an empty string when there is none
   */
  public String getErrorMessage() {
    return errorMessage;
  }

  /**
   * Sets the error message.
   *
   * @param errorMessage the message to show
   */
  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage;
  }

  /**
   * Returns the prompt that asks the fan to choose from the dropdown.
   *
   * @return the prompt, or an empty string when there is none
   */
  public String getPrompt() {
    return prompt;
  }

  /**
   * Sets the prompt that asks the fan to choose from the dropdown.
   *
   * @param prompt the prompt to show
   */
  public void setPrompt(String prompt) {
    this.prompt = prompt;
  }

  /**
   * Returns the dropdown choices.
   *
   * @return the choices, empty when no dropdown should be shown
   */
  public List<ArtistOption> getOptions() {
    return options;
  }

  /**
   * Sets the dropdown choices.
   *
   * @param options the choices to show
   */
  public void setOptions(List<ArtistOption> options) {
    this.options = options;
  }
}
