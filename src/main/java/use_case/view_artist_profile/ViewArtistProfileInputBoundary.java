package use_case.view_artist_profile;

/** Input boundary: how the controller starts the use case. */
public interface ViewArtistProfileInputBoundary {

    /**
     * Runs the use case.
     *
     * @param inputData what the fan typed
     */
    void execute(ViewArtistProfileInputData inputData);
}