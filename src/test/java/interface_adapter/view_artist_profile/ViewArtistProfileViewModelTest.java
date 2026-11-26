package interface_adapter.view_artist_profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import interface_adapter.view_artist_profile.ViewArtistProfileState.ArtistOption;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class ViewArtistProfileViewModelTest {

  @Test
  void newViewModel_hasNameAndEmptyState() {
    ViewArtistProfileViewModel viewModel = new ViewArtistProfileViewModel();
    assertEquals("view artist profile", viewModel.getViewName());
    assertNotNull(viewModel.getState());
    assertEquals("", viewModel.getState().getProfileText());
  }

  @Test
  void firePropertyChanged_handsListenersTheCurrentState() {
    ViewArtistProfileViewModel viewModel = new ViewArtistProfileViewModel();
    AtomicReference<Object> seen = new AtomicReference<>();
    viewModel.addPropertyChangeListener(event -> seen.set(event.getNewValue()));
    ViewArtistProfileState state = new ViewArtistProfileState();
    viewModel.setState(state);
    viewModel.firePropertyChanged();
    assertSame(state, seen.get());
  }

  @Test
  void state_defaultsAndSettersWork() {
    ViewArtistProfileState state = new ViewArtistProfileState();
    assertEquals("", state.getProfileText());
    assertEquals("", state.getErrorMessage());
    assertTrue(state.getOptions().isEmpty());

    ArtistOption option = new ArtistOption("spotify:artist:1", "Drake · id 1");
    state.setProfileText("text");
    state.setErrorMessage("oops");
    state.setOptions(List.of(option));
    assertEquals("text", state.getProfileText());
    assertEquals("oops", state.getErrorMessage());
    assertEquals(List.of(option), state.getOptions());
    assertEquals("spotify:artist:1", option.uri());
    assertEquals("Drake · id 1", option.toString());
  }
}
