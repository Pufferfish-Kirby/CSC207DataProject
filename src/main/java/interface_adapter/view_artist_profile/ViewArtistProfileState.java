package interface_adapter.view_artist_profile;

import java.util.List;

/** What the view displays: either profile text or an error message. */
public class ViewArtistProfileState {
  /** The displayed label and stable Spotify URI for one artist. */
  public record ArtistOption(String uri, String label) {
    @Override
    public String toString() {
      return label;
    }
  }

  private List<ArtistOption> choices = List.of();

  public List<ArtistOption> getChoices() {
    return choices;
  }

  public void setChoices(List<ArtistOption> choices) {
    this.choices = List.copyOf(choices);
  }

  private String profileText = "";
  private String errorMessage = "";

  public String getProfileText() {
    return profileText;
  }

  public void setProfileText(String profileText) {
    this.profileText = profileText;
  }

  public String getErrorMessage() {
    return errorMessage;
  }

  public void setErrorMessage(String errorMessage) {
    this.errorMessage = errorMessage;
  }
}
