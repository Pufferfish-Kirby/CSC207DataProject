package interface_adapter.view_artist_profile;

/** What the view displays: either profile text or an error message. */
public class ViewArtistProfileState {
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
