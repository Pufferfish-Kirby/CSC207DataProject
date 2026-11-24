package interface_adapter.view_artist_profile;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import use_case.view_artist_profile.ViewArtistProfileInputBoundary;
import use_case.view_artist_profile.ViewArtistProfileInputData;

class ViewArtistProfileControllerTest {

  private static final class RecordingBoundary implements ViewArtistProfileInputBoundary {
    private ViewArtistProfileInputData received;

    @Override
    public void execute(ViewArtistProfileInputData inputData) {
      received = inputData;
    }
  }

  @Test
  void execute_sendsTheTypedNameAndNoUri() {
    RecordingBoundary boundary = new RecordingBoundary();
    new ViewArtistProfileController(boundary).execute("Drake");
    assertEquals(new ViewArtistProfileInputData("Drake", ""), boundary.received);
  }

  @Test
  void selectArtist_sendsTheUriAndNoName() {
    RecordingBoundary boundary = new RecordingBoundary();
    new ViewArtistProfileController(boundary).selectArtist("spotify:artist:1");
    assertEquals(new ViewArtistProfileInputData("", "spotify:artist:1"), boundary.received);
  }
}
