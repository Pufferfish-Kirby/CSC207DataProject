package use_case.view_artist_profile;

/** Output boundary: how the interactor hands results to the presenter. */
public interface ViewArtistProfileOutputBoundary {

    /**
     * Shows a successful result.
     *
     * @param outputData the artist's profile
     */
    void prepareSuccessView(ViewArtistProfileOutputData outputData);

    /**
     * Shows an error message.
     *
     * @param errorMessage what went wrong
     */
    void prepareFailView(String errorMessage);
}
